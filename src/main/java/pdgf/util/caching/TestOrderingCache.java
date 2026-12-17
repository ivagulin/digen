package pdgf.util.caching;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.plugin.Scheduler;
import pdgf.util.caching.sort.ByteBufferSortingCacheIF;

public class TestOrderingCache implements ByteBufferSortingCacheIF {
   private static final Logger log = Logger.getLogger(TestOrderingCache.class);
   private transient volatile boolean open = false;
   private final ByteBuffer channelwritecache;
   private static final long CACHE_SIZE_PER_WORKER = 20L;
   private int cacheSize = 0;
   private BlockingQueue<TestOrderingCache.CacheEntry> cache = null;
   private final ReentrantLock lock = new ReentrantLock(false);
   private final Condition nextItemAvailable = this.lock.newCondition();
   private final AtomicLong nextKey = new AtomicLong(0L);
   private TestOrderingCache.HouseKeeper housekeeper;
   private FileOutputStream out;
   private FileChannel channel = null;
   private int writeBufferSize;
   private long lastWrittenBytes;
   private Thread housekeeperThread;
   private static final String HOUSEKEEPER_THREAD_NAME = TestOrderingCache.class.getSimpleName() + "#Housekeeper#";

   public TestOrderingCache(FileOutputStream newout, int writeBufferSize) {
      this.writeBufferSize = writeBufferSize;
      this.channelwritecache = ByteBuffer.allocateDirect(writeBufferSize);
      this.out = newout;
   }

   @Override
   public void put(ByteBuffer[] buf, long key, long lastKey) throws IOException {
      this.putObj(key, new TestOrderingCache.CacheEntry(true, key, lastKey, buf));
   }

   @Override
   public void put(ByteBuffer buf, long key, long lastKey) throws IOException {
      this.putObj(key, new TestOrderingCache.CacheEntry(false, key, lastKey, buf));
   }

   private void putObj(long key, TestOrderingCache.CacheEntry entry) throws IOException {
      try {
         this.cache.put(entry);
      } catch (InterruptedException var5) {
         log.fatal(var5);
      }
   }

   @Override
   public synchronized void open(long firstKey) {
      if (!this.open) {
         Scheduler s = Controller.getInstance().getDataGenerator().getMetaScheduler().getActiveScheduler();
         long workunitsize = s.getWorkunitSize();
         int workers = s.getWorkerCount();
         long cache1 = workers * 20L * workunitsize;
         if (!this.checkCacheSize(cache1)) {
            cache1 = workers * workunitsize;
            if (!this.checkCacheSize(cache1)) {
               throw new IllegalArgumentException(
                  "Cannot create cache. To many elments are expected to be cached: "
                     + this.cache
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

         this.cacheSize = (int)cache1;
         this.cache = new LinkedBlockingQueue<>(this.cacheSize);
         if (this.channel == null) {
            this.channel = this.out.getChannel();
         }

         this.nextKey.set(firstKey);
         this.startHouseKeeper();
      }
   }

   @Override
   public synchronized void close(boolean closeChannel) throws IOException {
      this.stopHousekeeper();
      if (closeChannel) {
         try {
            if (this.channel != null && this.channel.isOpen()) {
               this.channel.close();
            }
         } catch (IOException var6) {
            log.fatal(var6);
         } finally {
            this.channel = null;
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
            TestOrderingCache.CacheEntry val = this.cache.poll();
            if (val != null) {
               if (val.key == -1L) {
                  return;
               }

               flushedKeys.append(val.key);
               flushedKeys.append(',');
               if (val.isArray) {
                  this.channel.write((ByteBuffer[])val.element);
               } else {
                  this.channel.write((ByteBuffer)val.element);
               }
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
      this.housekeeper = new TestOrderingCache.HouseKeeper();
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
         this.cache.offer(new TestOrderingCache.CacheEntry(false, -1L, -1L, null));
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
   public void reSetFirstKey(long firstRowID) throws IOException {
   }

   private class CacheEntry {
      boolean isArray;
      long lastKey;
      long key;
      Object element;

      public CacheEntry(boolean isArray, long key, long lastKey, Object element) {
         this.key = key;
         this.isArray = isArray;
         this.lastKey = lastKey;
         this.element = element;
      }
   }

   private class HouseKeeper implements Runnable {
      final ByteBuffer writecache = TestOrderingCache.this.channelwritecache;
      final int writecacheCapacity = TestOrderingCache.this.channelwritecache.capacity();
      private long writtenBytes = 0L;
      private final FileChannel fileChannel = TestOrderingCache.this.channel;

      private HouseKeeper() {
      }

      @Override
      public void run() {
         try {
            while (TestOrderingCache.this.open) {
               TestOrderingCache.CacheEntry entry = TestOrderingCache.this.cache.take();
               if (entry.key == -1L) {
                  return;
               }

               if (entry.isArray) {
                  ByteBuffer[] array = (ByteBuffer[])entry.element;

                  for (int i = 0; i < array.length; i++) {
                     this.write(array[i]);
                  }
               } else {
                  this.write((ByteBuffer)entry.element);
               }
            }
         } catch (InterruptedException var5) {
            TestOrderingCache.log.fatal(var5);
         } catch (IOException var6) {
            TestOrderingCache.log.fatal(var6);
         }
      }

      private void write(ByteBuffer src) throws IOException {
         int rem = src.remaining();
         if (rem > this.writecache.remaining()) {
            this.flush();
         }

         if (rem >= this.writecacheCapacity) {
            do {
               this.writtenBytes = this.writtenBytes + this.fileChannel.write(src);
            } while (src.hasRemaining());
         } else {
            this.writecache.put(src);
         }
      }

      private void flush() throws IOException {
         ((Buffer)this.writecache).flip();

         do {
            this.writtenBytes = this.writtenBytes + this.fileChannel.write(this.writecache);
         } while (this.writecache.hasRemaining());

         ((Buffer)this.writecache).clear();
      }

      public long getWrittenBytes() {
         return this.writtenBytes;
      }
   }
}
