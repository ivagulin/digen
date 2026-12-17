package pdgf.util.caching.sort;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.core.dbSchema.Table;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;

public class FakeSkipListByteBuferSortingCacheImpl implements ByteBufferSortingCacheIF {
   private static final Logger log = Logger.getLogger(FakeSkipListByteBuferSortingCacheImpl.class);
   private transient volatile boolean open = false;
   private final ByteBuffer channelwritecache;
   private static final long CACHE_SIZE_PER_WORKER = 20L;
   private int cacheSize = 0;
   private final ConcurrentSkipListMap<Long, FakeSkipListByteBuferSortingCacheImpl.CacheEntry> cache = new ConcurrentSkipListMap<>();
   private final ConcurrentSkipListMap<Long, Thread> waiters = new ConcurrentSkipListMap<>();
   private final ReentrantLock lock = new ReentrantLock(false);
   private final Condition nextItemAvailable = this.lock.newCondition();
   private final AtomicLong nextKey = new AtomicLong(0L);
   private FakeSkipListByteBuferSortingCacheImpl.HouseKeeper housekeeper;
   private FileOutputStream outStream;
   private FileChannel outChannel = null;
   private int writeBufferSize;
   private long lastWrittenBytes;
   private Thread housekeeperThread;
   private Table currentTable;
   private static final boolean WRITE_TO_CHANNEL = true;
   private static final String HOUSEKEEPER_THREAD_NAME = FakeSkipListByteBuferSortingCacheImpl.class.getSimpleName() + "#Housekeeper#";

   public FakeSkipListByteBuferSortingCacheImpl(FileOutputStream newout, int writeBufferSize) {
      this.writeBufferSize = writeBufferSize;
      this.channelwritecache = ByteBuffer.allocateDirect(writeBufferSize);
      this.outStream = newout;
   }

   @Override
   public void put(ByteBuffer[] buf, long key, long lastKey) throws IOException {
      this.putObj(key, new FakeSkipListByteBuferSortingCacheImpl.CacheEntry(true, lastKey, buf));
   }

   @Override
   public void put(ByteBuffer buf, long key, long lastKey) throws IOException {
      this.putObj(key, new FakeSkipListByteBuferSortingCacheImpl.CacheEntry(false, lastKey, buf));
   }

   private void putObj(long key, FakeSkipListByteBuferSortingCacheImpl.CacheEntry entry) throws IOException {
      log.debug("DEBUG_TRACE_KEYS " + this.getClass().getName() + " putObj(key): " + key + " expectedNextKey?:" + this.nextKey.get());
      this.cache.put(key, entry);
      this.trySignalNextItemAvailable();

      while (key - this.nextKey.get() > this.cacheSize) {
         this.awaitCacheNotFull(key);
      }
   }

   private void awaitCacheNotFull(long key) {
      this.waiters.put(key, Thread.currentThread());
      LockSupport.park(this);
   }

   @Override
   public synchronized void open(long firstKey) {
      if (!this.open) {
         this.nextKey.set(firstKey);
         Scheduler s = Controller.getInstance().getDataGenerator().getMetaScheduler().getActiveScheduler();
         this.currentTable = s.getProject().getTable(s.getCurrentSchedulerWU().tableID);
         long workunitsize = s.getWorkunitSize();
         int workers = s.getWorkerCount();
         long cache = workers * 20L * workunitsize;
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
                     + 20L
                     + " + "
                     + workunitsize
               );
            }
         }

         this.cacheSize = (int)cache;
         if (this.outChannel == null) {
            this.outChannel = this.outStream.getChannel();
         }

         this.startHouseKeeper();
      }
   }

   @Override
   public synchronized void close(boolean closeChannel) throws IOException {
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

   @Override
   public boolean isOpen() {
      return this.open;
   }

   @Override
   public void flush() {
      this.signalNextItemAvailable();
   }

   private synchronized void flushByForce(boolean close) throws IOException {
      this.lock.lock();

      try {
         int count = 0;

         StringBuilder flushedKeys;
         for (flushedKeys = new StringBuilder(); !this.cache.isEmpty(); count++) {
            Entry<Long, FakeSkipListByteBuferSortingCacheImpl.CacheEntry> entry = this.cache.pollFirstEntry();
            FakeSkipListByteBuferSortingCacheImpl.CacheEntry val = entry.getValue();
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
      this.housekeeper = new FakeSkipListByteBuferSortingCacheImpl.HouseKeeper();
      this.housekeeperThread = new Thread(this.housekeeper, HOUSEKEEPER_THREAD_NAME);
      this.housekeeperThread.start();
   }

   private boolean checkCacheSize(long cacheSize) {
      return cacheSize < 2147483647L && cacheSize > 0L;
   }

   @Override
   public long getWrittenBytes() {
      return this.housekeeper != null ? this.lastWrittenBytes + this.housekeeper.getWrittenBytes() : this.lastWrittenBytes;
   }

   public void stopHousekeeper() {
      this.open = false;
      if (this.housekeeperThread != null) {
         this.signalNextItemAvailable();

         try {
            this.housekeeperThread.join();
            this.flushByForce(false);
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

   @Override
   public void reSetFirstKey(long firstRowID) {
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

   private class HouseKeeper implements Runnable {
      final ByteBuffer writecache = FakeSkipListByteBuferSortingCacheImpl.this.channelwritecache;
      final int writecacheCapacity = FakeSkipListByteBuferSortingCacheImpl.this.channelwritecache.capacity();
      final ConcurrentSkipListMap<Long, Thread> waitingThreads = FakeSkipListByteBuferSortingCacheImpl.this.waiters;
      private long writtenBytes = 0L;
      private byte[] writecacheArray;
      private int writecacheArrayOffset;
      private int timeoutCounter;

      private HouseKeeper() {
      }

      @Override
      public void run() {
         this.timeoutCounter = 0;
         ((Buffer)this.writecache).clear();
         ConcurrentSkipListMap<Long, FakeSkipListByteBuferSortingCacheImpl.CacheEntry> prioritycache = FakeSkipListByteBuferSortingCacheImpl.this.cache;
         ReentrantLock localLock = FakeSkipListByteBuferSortingCacheImpl.this.lock;

         try {
            while (true) {
               while (prioritycache.isEmpty() || prioritycache.firstKey() != FakeSkipListByteBuferSortingCacheImpl.this.nextKey.get()) {
                  if (!FakeSkipListByteBuferSortingCacheImpl.this.open) {
                     this.flushWriteCache();
                     if (Constants.SELF_MONITORING_ENABLED) {
                        String key = this.getClass().getName();
                        SelfMonitoring.instance().storeThreadInfo(key + '#' + FakeSkipListByteBuferSortingCacheImpl.this.currentTable);
                        SelfMonitoring.instance().storeThreadInfo(key);
                     }

                     FakeSkipListByteBuferSortingCacheImpl.log.debug("Timeoutcounter: " + this.timeoutCounter);
                     return;
                  }

                  this.signalFirstWaiter();
                  localLock.lock();

                  try {
                     if (FakeSkipListByteBuferSortingCacheImpl.this.nextItemAvailable.awaitNanos(100000L) < 1L) {
                        this.timeoutCounter++;
                     }
                  } finally {
                     localLock.unlock();
                  }
               }

               FakeSkipListByteBuferSortingCacheImpl.CacheEntry cacheEntry = prioritycache.pollFirstEntry().getValue();
               if (cacheEntry.isArray) {
                  ByteBuffer[] bufarray = (ByteBuffer[])cacheEntry.element;

                  for (ByteBuffer byteBuffer : bufarray) {
                     this.write(byteBuffer);
                  }
               } else {
                  this.write((ByteBuffer)cacheEntry.element);
               }

               FakeSkipListByteBuferSortingCacheImpl.this.nextKey.set(cacheEntry.lastKey + 1L);
               this.signalFirstWaiter();
            }
         } catch (IOException var14) {
            FakeSkipListByteBuferSortingCacheImpl.log.fatal(var14);
         } catch (InterruptedException var15) {
            FakeSkipListByteBuferSortingCacheImpl.log.fatal(var15);
         }
      }

      private void write(ByteBuffer src) throws IOException {
         if (src != null) {
            int rem = src.remaining();
            if (rem > this.writecache.remaining()) {
               this.flushWriteCache();
            }

            if (rem >= this.writecacheCapacity) {
               this.writtenBytes = this.writtenBytes + src.remaining();
            } else {
               this.writecache.put(src);
            }
         }
      }

      private void flushWriteCache2() throws IOException {
         ((Buffer)this.writecache).flip();
         this.writtenBytes = this.writtenBytes + this.writecache.remaining();
         ((Buffer)this.writecache).clear();
      }

      private void flushWriteCache() throws IOException {
         ((Buffer)this.writecache).flip();
         int lim = this.writecache.limit();
         int pos = this.writecache.position();

         assert pos <= lim;

         int rem = pos <= lim ? lim - pos : 0;
         if (rem > 0) {
            this.writtenBytes = this.writtenBytes + this.writecache.remaining();
         }

         ((Buffer)this.writecache).clear();
      }

      public long getWrittenBytes() {
         return this.writtenBytes;
      }

      private void signalFirstWaiter() {
         Entry<Long, Thread> e = this.waitingThreads.pollFirstEntry();
         if (e != null) {
            LockSupport.unpark(e.getValue());
         }
      }
   }
}
