package pdgf.util.caching.experimental;

import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.GatheringByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.LockingEncodingAppendableCacheImpl;
import pdgf.util.caching.MemoryManager;
import pdgf.util.caching.fileWriter.OutputFileWriter;

public class BucketSortOutputFileWriterIMPL extends OutputFileWriter {
   private static final boolean DEBUG = false;
   private static final Logger log = Logger.getLogger(BucketSortOutputFileWriterIMPL.class);
   private static final boolean CACHED_WRITE_MODE = Constants.OUTPUT_CACHEWRITES;
   private static final boolean CACHED_MODE_USE_NATIVE_BUFFER = Constants.OUTPUT_CACHEWRITES_NATIVEBUFFER;
   private BucketSortOutputFileWriterIMPL.HouseKeeper hk;
   private int cacheSize;
   private LockingEncodingAppendableCacheImpl[] buckets;
   private long sumHKWrittenBytes = 0L;
   private int bucketModulo;
   private static final String HOUSEKEEPER_THREAD_NAME = BucketSortOutputFileWriterIMPL.class.getSimpleName() + "#HouseKeeper#";

   public BucketSortOutputFileWriterIMPL(FileOutputSkeleton parent, String fileName, boolean append, Charset charset, int bufferSize, int workerCount) throws IOException {
      super(parent, fileName, append, initSortingBuckets(charset, workerCount, Controller.getInstance().getDataGenerator()), charset, bufferSize, workerCount);
      this.buckets = (LockingEncodingAppendableCacheImpl[])this.perThreadOutputBuilderCache;
      this.cacheSize = this.buckets.length;
      if (!NumberUtils.isPowOf2(this.cacheSize)) {
         throw new IllegalArgumentException("bucket size " + this.cacheSize + " not a power of two");
      } else {
         this.bucketModulo = this.cacheSize - 1;
      }
   }

   protected static AppendableCache[] initSortingBuckets(Charset charset, int workers, MemoryManager mm) {
      int finalSize = ceilingNextPowerOfTwo(Constants.CONCURRENT_BUCKETSORT_BUCKETS_PER_WORKER * workers);
      LockingEncodingAppendableCacheImpl[] threadLineBuffers = new LockingEncodingAppendableCacheImpl[finalSize];

      for (int i = 0; i < threadLineBuffers.length; i++) {
         threadLineBuffers[i] = new LockingEncodingAppendableCacheImpl(charset, mm, i);
      }

      return threadLineBuffers;
   }

   private static int ceilingNextPowerOfTwo(int x) {
      return 1 << 32 - Integer.numberOfLeadingZeros(x - 1);
   }

   @Override
   public OutputFileWriter setFirstRow(long firstRowID) throws IOException {
      if (this.hk != null) {
         this.hk.doPause();
      }

      if (firstRowID >= 0L) {
         long tmpSortID = firstRowID;

         for (int i = 0; i < this.buckets.length; i++) {
            this.buckets[this.getBucketIDX(tmpSortID)].configure(tmpSortID, this.buckets.length);
            tmpSortID++;
         }

         this.startOrContinueHouseKeeper(firstRowID);
      }

      return this;
   }

   @Override
   public void close(Object footer) throws IOException {
      if (this.open) {
         this.stopHouseKeeper();
      }

      this.perThreadOutputBuilderCache = null;
      this.buckets = null;
      this.hk = null;
      super.close(footer);
   }

   @Override
   public void notifyEntryFinished(int threadID, long sortID) throws IOException {
      this.returnCache(this.buckets[this.getBucketIDX(sortID)]);
   }

   @Override
   public void flush() {
   }

   @Override
   public AppendableCache getOutputBuilderCache(long rowID, int threadID) {
      int idx = this.getBucketIDX(rowID);
      LockingEncodingAppendableCacheImpl tmp = this.buckets[idx];
      tmp.acquire(rowID);
      return tmp;
   }

   @Override
   public long getWrittenBytes() {
      return this.hk != null ? this.sumHKWrittenBytes + this.hk.getWrittenBytes() + this.writtenBytes : this.sumHKWrittenBytes + this.writtenBytes;
   }

   private void startOrContinueHouseKeeper(long firstSortingID) throws IOException {
      if (this.hk == null) {
         this.hk = new BucketSortOutputFileWriterIMPL.HouseKeeper(
            this.channel, this.buckets, this.bufferSize, HOUSEKEEPER_THREAD_NAME + this.fileName, firstSortingID
         );
         this.hk.start();
      } else {
         this.hk.doContinue(firstSortingID);
      }
   }

   private void stopHouseKeeper() {
      if (this.hk != null) {
         this.hk.doStop();
         this.sumHKWrittenBytes = this.sumHKWrittenBytes + this.hk.getWrittenBytes();
         this.hk = null;
      }
   }

   private void returnCache(AppendableCache c) {
      ((LockingEncodingAppendableCacheImpl)c).release();
   }

   private int getBucketIDX(long idx) {
      return (int)(idx & this.bucketModulo);
   }

   private static class HouseKeeper extends Thread {
      private LockingEncodingAppendableCacheImpl[] cache;
      private ByteBuffer channelwritecache;
      private int writeBufferSize;
      private GatheringByteChannel outChannel;
      private volatile boolean paused = false;
      private volatile boolean open = true;
      private long writtenBytes;
      private final ReentrantLock pauseLock = new ReentrantLock();
      private final Condition continueFromPause = this.pauseLock.newCondition();
      private final Condition isPaused = this.pauseLock.newCondition();
      private long firstSortingID;

      public HouseKeeper(
         GatheringByteChannel newout, LockingEncodingAppendableCacheImpl[] cache, int writeBufferSize, String hk_THREAD_NAME, long firstSortingID
      ) {
         super(hk_THREAD_NAME);
         this.setPriority(pdgf.util.Constants.CONCURRENT_OUTPUT_PRIORITY);
         this.setDaemon(false);
         this.cache = cache;
         this.writeBufferSize = writeBufferSize;
         this.firstSortingID = firstSortingID;
         if (BucketSortOutputFileWriterIMPL.CACHED_WRITE_MODE) {
            if (BucketSortOutputFileWriterIMPL.CACHED_MODE_USE_NATIVE_BUFFER) {
               this.channelwritecache = ByteBuffer.allocateDirect(writeBufferSize);
            } else {
               this.channelwritecache = ByteBuffer.allocate(writeBufferSize);
            }
         }

         this.outChannel = newout;
      }

      @Override
      public void run() {
         ReentrantLock pauseLock = this.pauseLock;

         while (this.open) {
            this.drainLoop();
            this.cleanUp();
            pauseLock.lock();

            try {
               this.paused = true;
               this.isPaused.signalAll();

               while (this.open && this.paused) {
                  this.continueFromPause.await(3000L, TimeUnit.MILLISECONDS);
               }
            } catch (InterruptedException var6) {
               var6.printStackTrace();
            } finally {
               pauseLock.unlock();
            }
         }

         this.cache = null;
         this.channelwritecache = null;
         if (pdgf.util.Constants.SELF_MONITORING_ENABLED) {
            this.doSelfMonitoring();
         }
      }

      private void cleanUp() {
         if (BucketSortOutputFileWriterIMPL.CACHED_WRITE_MODE) {
            try {
               flipAndWriteBufferToChannel(this.channelwritecache, this.outChannel);
            } catch (IOException var7) {
               var7.printStackTrace();
            }
         }

         ArrayList<LockingEncodingAppendableCacheImpl> drain = null;

         for (LockingEncodingAppendableCacheImpl currentBucket : this.cache) {
            if (currentBucket.isFull()) {
               if (drain == null) {
                  drain = new ArrayList<>();
               }

               drain.add(currentBucket);
            }
         }

         if (drain != null) {
            Collections.sort(drain);

            for (LockingEncodingAppendableCacheImpl cur : drain) {
               try {
                  cur.flushToChannel(this.outChannel);
               } catch (IOException var6) {
                  var6.printStackTrace();
               }
            }
         }
      }

      private void drainLoop() {
         WritableByteChannel out = this.outChannel;
         LockingEncodingAppendableCacheImpl[] cache = this.cache;
         int len = cache.length - 1;
         int currentBucketID = (int)(this.firstSortingID & len);

         try {
            while (true) {
               LockingEncodingAppendableCacheImpl currentBucket = cache[currentBucketID];
               int bytes;
               if (BucketSortOutputFileWriterIMPL.CACHED_WRITE_MODE) {
                  bytes = currentBucket.flushToChannelCached(this.channelwritecache, out);
               } else {
                  bytes = currentBucket.flushToChannel(out);
               }

               if (bytes == -1) {
                  return;
               }

               this.writtenBytes += bytes;
               currentBucketID = currentBucketID + 1 & len;
            }
         } catch (IOException var8) {
            var8.printStackTrace();
         }
      }

      private void writeByteBufferCached(ByteBuffer src) throws IOException {
         if (src != null) {
            int rem = src.remaining();
            if (rem > this.channelwritecache.remaining()) {
               this.flushWriteCache();
            }

            if (rem >= this.writeBufferSize) {
               do {
                  this.writtenBytes = this.writtenBytes + this.outChannel.write(src);
               } while (src.hasRemaining());
            } else {
               this.channelwritecache.put(src);
            }
         }
      }

      private void flushWriteCache() throws IOException {
         ByteBuffer writecache = this.channelwritecache;
         ((Buffer)writecache).flip();
         int lim = writecache.limit();
         int pos = writecache.position();

         assert pos <= lim;

         int rem = pos <= lim ? lim - pos : 0;
         if (rem > 0) {
            this.outChannel.write(writecache);
            this.writtenBytes += rem;
         }

         ((Buffer)writecache).clear();
      }

      private static int flipAndWriteBufferToChannel(ByteBuffer channelwritecache, WritableByteChannel outChannel) throws IOException {
         ((Buffer)channelwritecache).flip();
         int lim = channelwritecache.limit();
         int pos = channelwritecache.position();

         assert pos <= lim;

         int rem = pos <= lim ? lim - pos : 0;
         if (rem > 0) {
            outChannel.write(channelwritecache);
         }

         ((Buffer)channelwritecache).clear();
         return rem;
      }

      public void doStop() {
         ReentrantLock pauseLock = this.pauseLock;
         pauseLock.lock();

         try {
            this.initCleanup();

            while (!this.paused) {
               this.isPaused.await();
            }

            this.open = false;
            this.paused = false;
            this.continueFromPause.signalAll();
         } catch (InterruptedException var6) {
            var6.printStackTrace();
         } finally {
            pauseLock.unlock();
         }
      }

      public void doPause() {
         ReentrantLock pauseLock = this.pauseLock;
         pauseLock.lock();

         try {
            this.initCleanup();

            while (!this.paused) {
               this.isPaused.await();
            }
         } catch (InterruptedException var6) {
            var6.printStackTrace();
         } finally {
            pauseLock.unlock();
         }
      }

      private void initCleanup() {
         for (LockingEncodingAppendableCacheImpl bucket : this.cache) {
            bucket.close();
         }
      }

      public void doContinue(long newFirstSortingId) throws IOException {
         ReentrantLock pauseLock = this.pauseLock;
         if (!this.open) {
            throw new IOException("cannot continue. Housekeeper thread closed");
         } else {
            pauseLock.lock();

            try {
               this.firstSortingID = newFirstSortingId;
               this.paused = false;
               this.continueFromPause.signalAll();
            } finally {
               pauseLock.unlock();
            }
         }
      }

      private void doSelfMonitoring() {
         String key = this.getClass().getName();
         SelfMonitoring.instance().storeThreadInfo("ALL#" + key);
      }

      public long getWrittenBytes() {
         return this.writtenBytes;
      }
   }
}
