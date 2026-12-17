package pdgf.util.caching.sort;

import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.GatheringByteChannel;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;

public class SkipListByteBuferSortingCacheImpl_n implements ByteBufferSortingCacheIF {
   private static final Logger log = Logger.getLogger(SkipListByteBuferSortingCacheImpl_n.class);
   private static final long CACHE_SIZE_PER_WORKER = Constants.CONCURRENT_ORDERING_CACHE_SIZE_PER_WORKER;
   private static final boolean CACHED_MODE_USE_NATIVE_BUFFER = Constants.OUTPUT_CACHEWRITES_NATIVEBUFFER;
   private static final boolean CACHED_WRITE_MODE = Constants.OUTPUT_CACHEWRITES;
   private final transient ConcurrentSkipListMap<Long, SkipListByteBuferSortingCacheImpl_n.CacheEntry> cache = new ConcurrentSkipListMap<>();
   private final ReentrantLock lock = new ReentrantLock(false);
   private final Condition isNotFull = this.lock.newCondition();
   private final Condition isNotEmpty = this.lock.newCondition();
   private transient volatile boolean open = false;
   private long cacheSize = 0L;
   private final AtomicLong nextKey = new AtomicLong(0L);
   private GatheringByteChannel outChannel;
   private final ByteBuffer channelwritecache;
   private int writeBufferSize;
   private long lastWrittenBytes = 0L;
   private SkipListByteBuferSortingCacheImpl_n.HouseKeeper housekeeper;
   private String fileName;
   private final String HOUSEKEEPER_THREAD_NAME;

   public SkipListByteBuferSortingCacheImpl_n(String fileName, int buffersize, GatheringByteChannel newout) {
      this.fileName = fileName;
      this.HOUSEKEEPER_THREAD_NAME = SkipListByteBuferSortingCacheImpl_n.class.getSimpleName() + "#Housekeeper#" + fileName;
      this.writeBufferSize = buffersize;
      if (CACHED_MODE_USE_NATIVE_BUFFER) {
         this.channelwritecache = ByteBuffer.allocateDirect(this.writeBufferSize);
      } else {
         this.channelwritecache = ByteBuffer.allocate(this.writeBufferSize);
      }

      this.outChannel = newout;
   }

   @Override
   public void put(ByteBuffer[] buf, long key, long lastKey) throws IOException {
      this.putObj(key, new SkipListByteBuferSortingCacheImpl_n.CacheEntry(true, lastKey, buf));
   }

   @Override
   public void put(ByteBuffer buf, long key, long lastKey) throws IOException {
      this.putObj(key, new SkipListByteBuferSortingCacheImpl_n.CacheEntry(false, lastKey, buf));
   }

   private void putObj(long key, SkipListByteBuferSortingCacheImpl_n.CacheEntry entry) throws IOException {
      if (!this.open) {
         throw new IOException("is closed");
      } else {
         ReentrantLock lock = this.lock;
         AtomicLong nextKey = this.nextKey;
         lock.lock();

         try {
            while (key > nextKey.get() + this.cacheSize) {
               this.isNotFull.await();
            }

            this.cache.put(key, entry);
            this.isNotEmpty.signal();
         } catch (InterruptedException var10) {
            var10.printStackTrace();
         } finally {
            lock.unlock();
         }
      }
   }

   @Override
   public void open(long firstKey) {
      if (!this.open) {
         Scheduler s = Controller.getInstance().getDataGenerator().getMetaScheduler().getActiveScheduler();
         long workunitsize = s.getWorkunitSize();
         int workers = s.getWorkerCount();
         long cache = workers * CACHE_SIZE_PER_WORKER * workunitsize;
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
                     + CACHE_SIZE_PER_WORKER
                     + " + "
                     + workunitsize
               );
            }
         }

         this.cacheSize = (int)cache;
         this.nextKey.set(firstKey);
         this.open = true;
         this.startHouseKeeper();
      }
   }

   @Override
   public void reSetFirstKey(long firstKey) throws IOException {
      if (this.nextKey.get() != firstKey) {
         this.housekeeper.pause();
         this.flushByForce();
         this.nextKey.set(firstKey);
         this.housekeeper.continueHK();
      }
   }

   @Override
   public void close(boolean closeChannel) throws IOException {
      if (this.open) {
         this.open = false;
         this.stopHousekeeper(false);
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
   }

   @Override
   public long getWrittenBytes() {
      return this.housekeeper != null ? this.lastWrittenBytes + this.housekeeper.getWrittenBytes() : this.lastWrittenBytes;
   }

   private void flushByForce() throws IOException {
      this.lock.lock();

      try {
         int count = 0;

         for (StringBuilder flushedKeys = new StringBuilder(); !this.cache.isEmpty(); count++) {
            Entry<Long, SkipListByteBuferSortingCacheImpl_n.CacheEntry> entry = this.cache.pollFirstEntry();
            SkipListByteBuferSortingCacheImpl_n.CacheEntry val = entry.getValue();
            flushedKeys.append(entry.getKey());
            flushedKeys.append(',');
            if (val.isArray) {
               this.outChannel.write((ByteBuffer[])val.element);
            } else if (val.element != null) {
               this.outChannel.write((ByteBuffer)val.element);
            }
         }

         this.cache.clear();
         this.nextKey.set(0L);
         if (count > 0) {
         }
      } finally {
         this.lock.unlock();
      }
   }

   private void startHouseKeeper() {
      this.housekeeper = new SkipListByteBuferSortingCacheImpl_n.HouseKeeper(this.HOUSEKEEPER_THREAD_NAME);
      this.housekeeper.start();
   }

   private void stopHousekeeper(boolean waitToDie) throws IOException {
      if (this.housekeeper != null) {
         this.housekeeper.close();

         try {
            if (waitToDie) {
               this.housekeeper.join();
            }

            this.flushByForce();
            this.lastWrittenBytes = this.lastWrittenBytes + this.housekeeper.getWrittenBytes();
            this.housekeeper = null;
         } catch (InterruptedException var3) {
            log.fatal(var3);
         } catch (IOException var4) {
            log.fatal(var4);
         }
      }
   }

   private boolean checkCacheSize(long cacheSize) {
      return cacheSize < 2147483647L && cacheSize > 0L;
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

   public class HouseKeeper extends Thread {
      final ByteBuffer writecache = SkipListByteBuferSortingCacheImpl_n.this.channelwritecache;
      final int writecacheCapacity = SkipListByteBuferSortingCacheImpl_n.this.channelwritecache.capacity();
      private long writtenBytes = 0L;
      private final GatheringByteChannel fileChannel = SkipListByteBuferSortingCacheImpl_n.this.outChannel;
      private boolean hkOpen = true;
      private boolean hkRunning = true;
      private Object openWaiter = new Object();
      private boolean sortingLoopRunning = false;

      public HouseKeeper(String HOUSEKEEPER_THREAD_NAME) {
         super(HOUSEKEEPER_THREAD_NAME);
         this.setPriority(pdgf.util.Constants.CONCURRENT_OUTPUT_PRIORITY);
         this.setDaemon(false);
      }

      @Override
      public void run() {
         while (this.hkRunning) {
            synchronized (this.openWaiter) {
               while (this.hkRunning && !this.hkOpen) {
                  try {
                     this.openWaiter.wait();
                  } catch (InterruptedException var4) {
                     var4.printStackTrace();
                  }
               }
            }

            if (this.hkRunning && this.hkOpen) {
               this.sortingLoop();
            }
         }
      }

      private void sortingLoop() {
         this.sortingLoopRunning = true;
         ((Buffer)this.writecache).clear();
         ConcurrentSkipListMap<Long, SkipListByteBuferSortingCacheImpl_n.CacheEntry> prioritycache = SkipListByteBuferSortingCacheImpl_n.this.cache;
         ReentrantLock localLock = SkipListByteBuferSortingCacheImpl_n.this.lock;
         Condition NotFull = SkipListByteBuferSortingCacheImpl_n.this.isNotFull;
         Condition NotEmpty = SkipListByteBuferSortingCacheImpl_n.this.isNotEmpty;

         try {
            while (true) {
               while (!prioritycache.isEmpty() && prioritycache.firstKey() == SkipListByteBuferSortingCacheImpl_n.this.nextKey.get()) {
                  SkipListByteBuferSortingCacheImpl_n.CacheEntry cacheEntry = prioritycache.pollFirstEntry().getValue();
                  SkipListByteBuferSortingCacheImpl_n.this.nextKey.set(cacheEntry.lastKey + 1L);
                  localLock.lock();

                  try {
                     NotFull.signal();
                  } finally {
                     localLock.unlock();
                  }

                  this.writeEntry(cacheEntry);
               }

               if (!this.hkOpen) {
                  this.cleanUp();
                  return;
               }

               localLock.lock();

               try {
                  while (prioritycache.isEmpty() || prioritycache.firstKey() != SkipListByteBuferSortingCacheImpl_n.this.nextKey.get()) {
                     if (!this.hkOpen) {
                        this.cleanUp();
                        return;
                     }

                     NotEmpty.await();
                  }
               } catch (InterruptedException var17) {
                  var17.printStackTrace();
               } finally {
                  localLock.unlock();
               }
            }
         } catch (IOException var19) {
            SkipListByteBuferSortingCacheImpl_n.log.fatal(var19);
         }
      }

      protected void writeEntry(SkipListByteBuferSortingCacheImpl_n.CacheEntry cacheEntry) throws IOException {
         if (cacheEntry.isArray) {
            ByteBuffer[] bufarray = (ByteBuffer[])cacheEntry.element;

            for (ByteBuffer src : bufarray) {
               if (SkipListByteBuferSortingCacheImpl_n.CACHED_WRITE_MODE) {
                  this.writeByteBufferCached(src);
               } else {
                  while (true) {
                     this.writtenBytes = this.writtenBytes + this.fileChannel.write(src);
                     if (!src.hasRemaining()) {
                        break;
                     }
                  }
               }
            }
         } else if (SkipListByteBuferSortingCacheImpl_n.CACHED_WRITE_MODE) {
            this.writeByteBufferCached((ByteBuffer)cacheEntry.element);
         } else {
            ByteBuffer srcx = (ByteBuffer)cacheEntry.element;

            do {
               this.writtenBytes = this.writtenBytes + this.fileChannel.write(srcx);
            } while (srcx.hasRemaining());
         }
      }

      private void writeByteBufferCached(ByteBuffer src) throws IOException {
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

      public void continueHK() {
         this.hkOpen = true;
         synchronized (this.openWaiter) {
            this.openWaiter.notify();
         }
      }

      public void close() throws IOException {
         this.hkRunning = false;
         this.pause();
         if (pdgf.util.Constants.SELF_MONITORING_ENABLED) {
            this.doSelfMonitoring();
         }
      }

      public void pause() throws IOException {
         this.hkOpen = false;

         while (this.sortingLoopRunning) {
            this.signalHK_NextItemAvailable();
         }

         this.cleanUp();
      }

      private void cleanUp() throws IOException {
         this.flushWriteCache();
         this.sortingLoopRunning = false;
      }

      private void doSelfMonitoring() {
         String key = this.getClass().getName();
         SelfMonitoring.instance().storeThreadInfo("ALL#" + key);
      }

      private void signalHK_NextItemAvailable() {
         SkipListByteBuferSortingCacheImpl_n.this.lock.lock();

         try {
            SkipListByteBuferSortingCacheImpl_n.this.isNotEmpty.signalAll();
         } finally {
            SkipListByteBuferSortingCacheImpl_n.this.lock.unlock();
         }
      }
   }
}
