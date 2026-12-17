package pdgf.util.caching;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.Charset;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.util.StaticHelper;

public final class LockingEncodingAppendableCacheImpl extends CustomEncodingAppendableCache implements Comparable<LockingEncodingAppendableCacheImpl> {
   private static final Logger log = Logger.getLogger(LockingEncodingAppendableCacheImpl.class);
   private volatile boolean isFull = false;
   private ReentrantLock lock = new ReentrantLock();
   private Condition notEmpty = this.lock.newCondition();
   private Condition notFull = this.lock.newCondition();
   private int bufferID;
   private volatile long nextExpectedID;
   private long ID_incr_step;
   private volatile long currentID;

   public LockingEncodingAppendableCacheImpl(Charset charset, MemoryManager mm, int bufferID) {
      super(charset, mm);
      this.bufferID = bufferID;
   }

   public void configure(long startID, long ID_incr_step) {
      if (this.isFull) {
         throw new IllegalAccessError("Buffer was full! reconfigure not allowed. " + StaticHelper.toString_(this));
      } else {
         ReentrantLock lock = this.lock;
         lock.lock();

         try {
            this.open = true;
            this.currentID = -1L;
            this.nextExpectedID = startID;
            this.ID_incr_step = ID_incr_step;
         } finally {
            lock.unlock();
         }
      }
   }

   public void acquire(long providedID) {
      ReentrantLock lock = this.lock;
      lock.lock();

      try {
         while (this.isFull || providedID != this.nextExpectedID) {
            this.notFull.await(1000L, TimeUnit.MILLISECONDS);
            if (!this.open) {
               throw new IllegalAccessError("Buffer closed! Acquire not allowed. " + StaticHelper.toString_(this));
            }
         }
      } catch (InterruptedException var8) {
         var8.printStackTrace();
      } finally {
         lock.unlock();
      }
   }

   @Override
   public void close() {
      ReentrantLock lock = this.lock;
      lock.lock();

      try {
         this.open = false;
         this.notEmpty.signalAll();
      } finally {
         lock.unlock();
      }
   }

   public void release() {
      this.lock.lock();

      try {
         this.encodeToByteBuffer();
         if (!super.open) {
            throw new IllegalAccessError("Buffer closed! Acquire not allowed. " + StaticHelper.toString_(this));
         }

         this.currentID = this.nextExpectedID;
         this.nextExpectedID = this.nextExpectedID + this.ID_incr_step;
         this.isFull = true;
         this.notEmpty.signalAll();
      } finally {
         this.lock.unlock();
      }
   }

   @Override
   public int flushToStream(FileOutputStream out) throws IOException {
      ReentrantLock lock = this.lock;
      lock.lock();

      byte e;
      try {
         while (!this.isFull) {
            this.notEmpty.await(1000L, TimeUnit.MILLISECONDS);
         }

         if (this.open || this.isFull) {
            int size = this.flushToStream(out, this.bb);
            this.isFull = false;
            this.notFull.signalAll();
            return size;
         }

         e = -1;
      } catch (InterruptedException var9) {
         var9.printStackTrace();
         return 0;
      } finally {
         lock.unlock();
      }

      return e;
   }

   public int flushToChannelCached(ByteBuffer channelwritecache, WritableByteChannel out) throws IOException {
      ReentrantLock lock = this.lock;
      lock.lock();

      int bytes;
      try {
         while (!this.isFull && this.open) {
            this.notEmpty.await(1000L, TimeUnit.MILLISECONDS);
         }

         if (this.open || this.isFull) {
            bytes = this.writeByteBufferCached(channelwritecache, out);
            this.clear();
            this.notFull.signalAll();
            return bytes;
         }

         bytes = -1;
      } catch (InterruptedException var9) {
         return -1;
      } finally {
         lock.unlock();
      }

      return bytes;
   }

   private int writeByteBufferCached(ByteBuffer channelwritecache, WritableByteChannel outChannel) throws IOException {
      int writtenBytes = 0;
      if (this.bb != null) {
         int rem = this.bb.remaining();
         if (rem > channelwritecache.remaining()) {
            writtenBytes += flipAndWriteBufferToChannel(channelwritecache, outChannel);
         }

         if (rem >= channelwritecache.capacity()) {
            do {
               writtenBytes += outChannel.write(this.bb);
            } while (this.bb.hasRemaining());
         } else {
            channelwritecache.put(this.bb);
         }
      }

      return writtenBytes;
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

   @Override
   public int flushToChannel(WritableByteChannel out) throws IOException {
      ReentrantLock lock = this.lock;
      lock.lock();

      int size;
      try {
         while (!this.isFull && this.open) {
            this.notEmpty.await(1000L, TimeUnit.MILLISECONDS);
         }

         if (this.open || this.isFull) {
            size = this.flushToChannel(out, this.bb);
            this.isFull = false;
            this.notFull.signalAll();
            return size;
         }

         size = -1;
      } catch (InterruptedException var8) {
         var8.printStackTrace();
         return -1;
      } finally {
         lock.unlock();
      }

      return size;
   }

   public int flushToByteBuffer(ByteBuffer b) throws IOException {
      int writtenBytes = 0;
      ReentrantLock lock = this.lock;
      lock.lock();

      byte e;
      try {
         while (!this.isFull && this.open) {
            this.notEmpty.await(1000L, TimeUnit.MILLISECONDS);
         }

         if (this.open || this.isFull) {
            if (this.length() > 0) {
               ByteBuffer buf = this.encodeToByteBuffer();
               writtenBytes = buf.remaining();
               b.put(buf);
            }

            this.isFull = false;
            this.notFull.signalAll();
            return writtenBytes;
         }

         e = -1;
      } catch (InterruptedException var8) {
         var8.printStackTrace();
         return writtenBytes;
      } finally {
         lock.unlock();
      }

      return e;
   }

   public int getBufferID() {
      return this.bufferID;
   }

   public boolean isFull() {
      return this.isFull;
   }

   public long getCurrentID() {
      return this.currentID;
   }

   @Override
   public void debug() {
      System.out.println(this.toStringDebug());
   }

   public String toStringDebug() {
      return this.bufferID
         + " curID(full): "
         + this.currentID
         + " nextExpected(empty): "
         + this.nextExpectedID
         + " full:"
         + this.isFull
         + " open: "
         + this.open;
   }

   public int compareTo(LockingEncodingAppendableCacheImpl o) {
      return this.currentID < o.currentID ? -1 : (this.currentID == o.currentID ? 0 : 1);
   }
}
