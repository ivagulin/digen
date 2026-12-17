package pdgf.util.caching.sort;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.channels.FileChannel.MapMode;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.Timer;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.core.dbSchema.Table;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;

public class SkipListByteBuferSortingCacheImpl_priorlock implements ByteBufferSortingCacheIF {
   private static final Logger log = Logger.getLogger(SkipListByteBuferSortingCacheImpl_priorlock.class);
   private transient volatile boolean open = false;
   private final ByteBuffer channelwritecache;
   private static final long CACHE_SIZE_PER_WORKER = 40L;
   private int cacheSize = 0;
   private final transient ConcurrentSkipListMap<Long, SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry> cache = new ConcurrentSkipListMap<>();
   private final transient ConcurrentSkipListMap<Long, Thread> waiters = new ConcurrentSkipListMap<>();
   private final ReentrantLock lock = new ReentrantLock(false);
   private final Condition nextItemAvailable = this.lock.newCondition();
   private final AtomicLong nextKey = new AtomicLong(0L);
   private SkipListByteBuferSortingCacheImpl_priorlock.HouseKeeper housekeeper;
   private FileOutputStream outStream;
   private FileChannel outChannel = null;
   private int writeBufferSize;
   private long lastWrittenBytes = 0L;
   private Thread housekeeperThread;
   private Table currentTable;
   private static final boolean WRITE_TO_CHANNEL = true;
   private static final String HOUSEKEEPER_THREAD_NAME = SkipListByteBuferSortingCacheImpl_priorlock.class.getSimpleName() + "#Housekeeper#";

   public SkipListByteBuferSortingCacheImpl_priorlock(FileOutputStream newout, int writeBufferSize) {
      this.writeBufferSize = writeBufferSize;
      this.channelwritecache = ByteBuffer.allocateDirect(writeBufferSize);
      this.outStream = newout;
      this.outChannel = this.outStream.getChannel();
   }

   @Override
   public void put(ByteBuffer[] buf, long key, long lastKey) throws IOException {
      this.putObj(key, new SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry(true, lastKey, buf));
   }

   @Override
   public void put(ByteBuffer buf, long key, long lastKey) throws IOException {
      this.putObj(key, new SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry(false, lastKey, buf));
   }

   private void putObj(long key, SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry entry) throws IOException {
      log.debug("DEBUG_TRACE_KEYS " + this.getClass().getName() + " putObj(key): " + key + " expectedNextKey?:" + this.nextKey.get());
      this.cache.put(key, entry);
      this.trySignalNextItemAvailable();
      this.awaitCacheNotFull(key);
   }

   private void awaitCacheNotFull(long key) {
      ConcurrentSkipListMap<Long, Thread> waiters = this.waiters;
      AtomicLong nextKey = this.nextKey;

      while (key - nextKey.get() > this.cacheSize) {
         waiters.put(key, Thread.currentThread());
         LockSupport.park(this);
      }
   }

   private void awaitCacheEmpty() {
      ConcurrentSkipListMap<Long, Thread> waiters = this.waiters;
      ConcurrentSkipListMap cache = this.cache;
      Timer t = new Timer(10000L, "awaitCacheEmpty_SkipListByteBufferSortingCacheImpl");
      t.start();

      while (!cache.isEmpty() && t.isRunning()) {
         waiters.put(9223372036854775806L, Thread.currentThread());
         LockSupport.park(this);
      }

      if (!t.isRunning()) {
         System.out.println("Cache is empty: " + cache.isEmpty());
         System.out.println("next: " + this.nextKey.get());

         try {
            this.flushByForce();
         } catch (IOException var5) {
            var5.printStackTrace();
         }
      }
   }

   @Override
   public void open(long firstKey) {
      if (!this.open) {
         Scheduler s = Controller.getInstance().getDataGenerator().getMetaScheduler().getActiveScheduler();
         long workunitsize = s.getWorkunitSize();
         int workers = s.getWorkerCount();
         long cache = workers * 40L * workunitsize;
         if (!this.checkCacheSize(cache)) {
            cache = workers * workunitsize;
            if (!this.checkCacheSize(cache)) {
               throw new IllegalArgumentException(
                  "Cannot create cache. To many elments are expected to be cached: "
                     + cache
                     + " max: "
                     + Integer.MAX_VALUE
                     + " Formula is:   workers * CACHE_SIZE_PER_WORKER * Scheduler.workunitsize = "
                     + workers
                     + " + "
                     + 40L
                     + " + "
                     + workunitsize
               );
            }
         }

         this.cacheSize = (int)cache;
         this.nextKey.set(firstKey);
         this.startHouseKeeper();
      }
   }

   @Override
   public void reSetFirstKey(long firstKey) throws IOException {
      this.close(false);
      this.nextKey.set(firstKey);
      this.startHouseKeeper();
   }

   @Override
   public void close(boolean closeChannel) throws IOException {
      if (this.open) {
         this.open = false;
         this.stopHousekeeper();
         if (closeChannel) {
            try {
               if (this.outChannel != null && this.outChannel.isOpen()) {
                  this.outChannel.close();
               }
            } catch (IOException var6) {
               log.fatal(var6);
            } finally {
               this.outChannel = null;
            }
         }
      }
   }

   @Override
   public boolean isOpen() {
      return this.open;
   }

   @Override
   public void flush() {
      this.signalNextItemAvailable();
   }

   @Override
   public long getWrittenBytes() {
      return this.housekeeper != null ? this.lastWrittenBytes + this.housekeeper.getWrittenBytes() : this.lastWrittenBytes;
   }

   private synchronized void flushByForce() throws IOException {
      this.lock.lock();

      try {
         int count = 0;

         StringBuilder flushedKeys;
         for (flushedKeys = new StringBuilder(); !this.cache.isEmpty(); count++) {
            Entry<Long, SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry> entry = this.cache.pollFirstEntry();
            SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry val = entry.getValue();
            flushedKeys.append(entry.getKey());
            flushedKeys.append(',');
            if (val.isArray) {
               this.outChannel.write((ByteBuffer[])val.element);
            } else {
               this.outChannel.write((ByteBuffer)val.element);
            }
         }

         this.cache.clear();
         this.nextKey.set(0L);
         if (count > 0) {
            log.warn("Ordering cache flushed " + count + " elements by force. Flushed keys: " + flushedKeys.toString());
         }
      } finally {
         this.lock.unlock();
      }
   }

   private void startHouseKeeper() {
      this.open = true;
      this.housekeeper = new SkipListByteBuferSortingCacheImpl_priorlock.HouseKeeper();
      this.housekeeperThread = new Thread(this.housekeeper, HOUSEKEEPER_THREAD_NAME);
      this.housekeeperThread.setPriority(Constants.CONCURRENT_OUTPUT_PRIORITY);
      this.housekeeperThread.setDaemon(false);
      this.housekeeperThread.start();
   }

   private void stopHousekeeper() {
      if (this.housekeeperThread != null) {
         this.signalNextItemAvailable();

         try {
            this.housekeeperThread.join();
            this.flushByForce();
            this.lastWrittenBytes = this.lastWrittenBytes + this.housekeeper.getWrittenBytes();
            this.housekeeper = null;
            this.housekeeperThread = null;
         } catch (InterruptedException var2) {
            log.fatal(var2);
         } catch (IOException var3) {
            log.fatal(var3);
         }
      }
   }

   private boolean checkCacheSize(long cacheSize) {
      return cacheSize < 2147483647L && cacheSize > 0L;
   }

   private void signalNextItemAvailable() {
      ReentrantLock lock = this.lock;
      lock.lock();

      try {
         this.nextItemAvailable.signalAll();
      } finally {
         lock.unlock();
      }
   }

   private void trySignalNextItemAvailable() {
      ReentrantLock lock = this.lock;
      if (lock.tryLock()) {
         try {
            this.nextItemAvailable.signalAll();
         } finally {
            lock.unlock();
         }
      }
   }

   private class CacheEntry {
      boolean isArray;
      long lastKey;
      Object element;

      public CacheEntry(boolean isArray, long lastKey, Object element) {
         this.isArray = isArray;
         this.lastKey = lastKey;
         this.element = element;
      }
   }

   public class FakeWriteFileChannel extends FileChannel {
      @Override
      public int read(ByteBuffer dst) throws IOException {
         return 0;
      }

      @Override
      public long read(ByteBuffer[] dsts, int offset, int length) throws IOException {
         return 0L;
      }

      @Override
      public int write(ByteBuffer src) throws IOException {
         int bytes = src.remaining();
         ((Buffer)src).position(src.limit());
         return bytes;
      }

      @Override
      public long write(ByteBuffer[] srcs, int offset, int length) throws IOException {
         long size = 0L;

         for (ByteBuffer byteBuffer : srcs) {
            size += byteBuffer.remaining();
            ((Buffer)byteBuffer).position(byteBuffer.limit());
         }

         return size;
      }

      @Override
      public long position() throws IOException {
         return 0L;
      }

      @Override
      public FileChannel position(long newPosition) throws IOException {
         return null;
      }

      @Override
      public long size() throws IOException {
         return 0L;
      }

      @Override
      public FileChannel truncate(long size) throws IOException {
         return null;
      }

      @Override
      public void force(boolean metaData) throws IOException {
      }

      @Override
      public long transferTo(long position, long count, WritableByteChannel target) throws IOException {
         return 0L;
      }

      @Override
      public long transferFrom(ReadableByteChannel src, long position, long count) throws IOException {
         return 0L;
      }

      @Override
      public int read(ByteBuffer dst, long position) throws IOException {
         return 0;
      }

      @Override
      public int write(ByteBuffer src, long position) throws IOException {
         return 0;
      }

      @Override
      public MappedByteBuffer map(MapMode mode, long position, long size) throws IOException {
         return null;
      }

      @Override
      public FileLock lock(long position, long size, boolean shared) throws IOException {
         return null;
      }

      @Override
      public FileLock tryLock(long position, long size, boolean shared) throws IOException {
         return null;
      }

      @Override
      protected void implCloseChannel() throws IOException {
      }
   }

   public class HouseKeeper implements Runnable {
      final ByteBuffer writecache = SkipListByteBuferSortingCacheImpl_priorlock.this.channelwritecache;
      final int writecacheCapacity = SkipListByteBuferSortingCacheImpl_priorlock.this.channelwritecache.capacity();
      final ConcurrentSkipListMap<Long, Thread> waitingThreads = SkipListByteBuferSortingCacheImpl_priorlock.this.waiters;
      private long writtenBytes = 0L;
      private final FileChannel fileChannel = SkipListByteBuferSortingCacheImpl_priorlock.this.outChannel;
      private final FileOutputStream fileStream = SkipListByteBuferSortingCacheImpl_priorlock.this.outStream;
      private byte[] writecacheArray;
      private int writecacheArrayOffset;

      @Override
      public void run() {
         ((Buffer)this.writecache).clear();
         ConcurrentSkipListMap<Long, SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry> prioritycache = SkipListByteBuferSortingCacheImpl_priorlock.this.cache;
         ReentrantLock localLock = SkipListByteBuferSortingCacheImpl_priorlock.this.lock;

         try {
            while (true) {
               while (prioritycache.isEmpty() || prioritycache.firstKey() != SkipListByteBuferSortingCacheImpl_priorlock.this.nextKey.get()) {
                  if (!SkipListByteBuferSortingCacheImpl_priorlock.this.open) {
                     this.flushWriteCache();
                     if (Constants.SELF_MONITORING_ENABLED) {
                        this.doSelfMonitoring();
                     }

                     return;
                  }

                  this.signalFirstWaiter();
                  localLock.lock();

                  try {
                     SkipListByteBuferSortingCacheImpl_priorlock.this.nextItemAvailable.awaitNanos(100000L);
                  } finally {
                     localLock.unlock();
                  }
               }

               SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry cacheEntry = prioritycache.pollFirstEntry().getValue();
               this.writeEntry(cacheEntry);
               SkipListByteBuferSortingCacheImpl_priorlock.this.nextKey.set(cacheEntry.lastKey + 1L);
               this.signalFirstWaiter();
            }
         } catch (IOException var10) {
            SkipListByteBuferSortingCacheImpl_priorlock.log.fatal(var10);
         } catch (InterruptedException var11) {
            SkipListByteBuferSortingCacheImpl_priorlock.log.fatal(var11);
         }
      }

      protected void writeEntry(SkipListByteBuferSortingCacheImpl_priorlock.CacheEntry cacheEntry) throws IOException {
         if (cacheEntry.isArray) {
            ByteBuffer[] bufarray = (ByteBuffer[])cacheEntry.element;

            for (ByteBuffer byteBuffer : bufarray) {
               this.writeByteBuffer(byteBuffer);
            }
         } else {
            this.writeByteBuffer((ByteBuffer)cacheEntry.element);
         }
      }

      private void writeByteBuffer(ByteBuffer src) throws IOException {
         if (src != null) {
            int rem = src.remaining();
            if (rem > this.writecache.remaining()) {
               this.flushWriteCache();
            }

            if (rem >= this.writecacheCapacity) {
               do {
                  this.writtenBytes = this.writtenBytes + this.fileChannel.write(src);
               } while (src.hasRemaining());
            } else {
               this.writecache.put(src);
            }
         }
      }

      protected void flushWriteCache() throws IOException {
         ((Buffer)this.writecache).flip();
         int lim = this.writecache.limit();
         int pos = this.writecache.position();

         assert pos <= lim;

         int rem = pos <= lim ? lim - pos : 0;
         if (rem > 0) {
            this.fileChannel.write(this.writecache);
            this.writtenBytes += rem;
         }

         ((Buffer)this.writecache).clear();
      }

      public long getWrittenBytes() {
         return this.writtenBytes;
      }

      private void doSelfMonitoring() {
         String key = this.getClass().getName();
         SelfMonitoring.instance().storeThreadInfo("ALL#" + key);
      }

      private void signalFirstWaiter() {
         Entry<Long, Thread> e = this.waitingThreads.pollFirstEntry();
         if (e != null) {
            LockSupport.unpark(e.getValue());
         }
      }
   }
}
