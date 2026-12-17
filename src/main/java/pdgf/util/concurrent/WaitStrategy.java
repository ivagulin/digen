package pdgf.util.concurrent;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.LockSupport;
import java.util.concurrent.locks.ReentrantLock;

public interface WaitStrategy {
   int DEFAULT_SPIN_TRIES = 100;

   void initialize(Sequence var1, long var2);

   void waitForPut(long var1) throws InterruptedException;

   void waitForTake(long var1) throws InterruptedException;

   void notifyTakeWaiters();

   void notifyPutWaiters();

   int doWait(int var1);

   public static class LockingWaitStrategy implements WaitStrategy {
      private ReentrantLock lock = new ReentrantLock();
      private Condition isEmpty = this.lock.newCondition();
      private Condition isFull = this.lock.newCondition();
      private boolean full = false;
      private long addDeletaOnNotifyPutWaiters;
      private Sequence bucketIndex;

      @Override
      public void initialize(Sequence s, long addDeletaOnNotifyPutWaiters) {
         this.bucketIndex = s;
         this.addDeletaOnNotifyPutWaiters = addDeletaOnNotifyPutWaiters;
      }

      @Override
      public void waitForPut(long seq) throws InterruptedException {
         Lock lock = this.lock;
         lock.lock();

         try {
            while (seq != this.bucketIndex.get() || this.full) {
               this.isEmpty.await();
            }
         } finally {
            lock.unlock();
         }
      }

      @Override
      public void waitForTake(long seq) throws InterruptedException {
         Lock lock = this.lock;
         lock.lock();

         try {
            while (seq != this.bucketIndex.get() || !this.full) {
               this.isFull.await();
            }
         } finally {
            lock.unlock();
         }
      }

      @Override
      public void notifyTakeWaiters() {
         this.lock.lock();

         try {
            this.full = true;
            this.isFull.signalAll();
         } finally {
            this.lock.unlock();
         }
      }

      @Override
      public void notifyPutWaiters() {
         this.lock.lock();

         try {
            this.bucketIndex.addAndGet(this.addDeletaOnNotifyPutWaiters);
            this.full = false;
            this.isEmpty.signalAll();
         } finally {
            this.lock.unlock();
         }
      }

      @Override
      public int doWait(int counter) {
         throw new UnsupportedOperationException();
      }
   }

   public static class ParkWaitStrategy implements WaitStrategy {
      private static final int SPIN_TRIES = 200;
      private AtomicBoolean full = new AtomicBoolean(false);
      private Sequence bucketIndex;
      private long addDeletaOnNotifyPutWaiters;

      @Override
      public void initialize(Sequence s, long addDeletaOnNotifyPutWaiters) {
         this.bucketIndex = s;
         this.addDeletaOnNotifyPutWaiters = addDeletaOnNotifyPutWaiters;
      }

      @Override
      public void waitForPut(long seq) throws InterruptedException {
         int counter = 200;

         while (seq != this.bucketIndex.get() || this.full.get()) {
            counter = this.doWait(counter);
         }
      }

      @Override
      public int doWait(int counter) {
         if (counter > 100) {
            counter--;
         } else if (counter > 0) {
            counter--;
            Thread.yield();
         } else {
            LockSupport.parkNanos(1L);
         }

         return counter;
      }

      @Override
      public void waitForTake(long seq) throws InterruptedException {
         int counter = 200;

         while (seq != this.bucketIndex.get() || !this.full.get()) {
            counter = this.doWait(counter);
         }
      }

      @Override
      public void notifyTakeWaiters() {
         this.full.set(true);
      }

      @Override
      public void notifyPutWaiters() {
         this.full.set(false);
         this.bucketIndex.addAndGet(this.addDeletaOnNotifyPutWaiters);
      }
   }

   public static class SleepingWaitStrategy implements WaitStrategy {
      private static final int SPIN_TRIES = 200;
      private AtomicBoolean full = new AtomicBoolean(false);
      private Sequence bucketIndex;
      private long addDeletaOnNotifyPutWaiters;

      @Override
      public void initialize(Sequence s, long addDeletaOnNotifyPutWaiters) {
         this.bucketIndex = s;
         this.addDeletaOnNotifyPutWaiters = addDeletaOnNotifyPutWaiters;
      }

      @Override
      public void waitForPut(long seq) throws InterruptedException {
         int counter = 200;

         while (seq != this.bucketIndex.get() || this.full.get()) {
            counter = this.doWait(counter);
         }
      }

      @Override
      public int doWait(int counter) {
         if (counter > 100) {
            counter--;
         } else if (counter > 0) {
            counter--;
            Thread.yield();
         } else {
            try {
               Thread.sleep(1L);
            } catch (InterruptedException var3) {
               var3.printStackTrace();
            }
         }

         return counter;
      }

      @Override
      public void waitForTake(long seq) throws InterruptedException {
         int counter = 200;

         while (seq != this.bucketIndex.get() || !this.full.get()) {
            counter = this.doWait(counter);
         }
      }

      @Override
      public void notifyTakeWaiters() {
         this.full.set(true);
      }

      @Override
      public void notifyPutWaiters() {
         this.full.set(false);
         this.bucketIndex.addAndGet(this.addDeletaOnNotifyPutWaiters);
      }
   }

   public static class YieldingWaitStrategy implements WaitStrategy {
      private static final int SPIN_TRIES = 100;
      private AtomicBoolean full = new AtomicBoolean(false);
      private Sequence bucketIndex;
      private long addDeletaOnNotifyPutWaiters;

      @Override
      public void initialize(Sequence s, long addDeletaOnNotifyPutWaiters) {
         this.bucketIndex = s;
         this.addDeletaOnNotifyPutWaiters = addDeletaOnNotifyPutWaiters;
      }

      @Override
      public void waitForPut(long seq) throws InterruptedException {
         int counter = 100;

         while (seq != this.bucketIndex.get() || this.full.get()) {
            counter = this.doWait(counter);
         }
      }

      @Override
      public int doWait(int counter) {
         if (0 == counter) {
            Thread.yield();
         } else {
            counter--;
         }

         return counter;
      }

      @Override
      public void waitForTake(long seq) throws InterruptedException {
         int counter = 100;

         while (seq != this.bucketIndex.get() || !this.full.get()) {
            counter = this.doWait(counter);
         }
      }

      @Override
      public void notifyTakeWaiters() {
         this.full.set(true);
      }

      @Override
      public void notifyPutWaiters() {
         this.full.set(false);
         this.bucketIndex.addAndGet(this.addDeletaOnNotifyPutWaiters);
      }
   }
}
