package pdgf.util.concurrent;

import java.util.Collection;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

public class BoundedSleepConcurrentLinkedQueue<E> extends ConcurrentLinkedQueue<E> implements BlockingQueue<E> {
   private static final int RETRIES = 200;
   private final int capacity;
   private PaddedAtomicLong size = new PaddedAtomicLong(0L);

   public BoundedSleepConcurrentLinkedQueue(int capacity) {
      this.capacity = capacity;
   }

   @Override
   public void put(E event) throws InterruptedException {
      int counter = 200;

      while (this.size.get() >= this.capacity || !this.offer(event)) {
         if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
         }

         counter = this.applyWaitMethod(counter);
      }

      this.size.incrementAndGet();
   }

   private int applyWaitMethod(int counter) {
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
   public E take() throws InterruptedException {
      int counter = 200;

      while (true) {
         E result = this.poll();
         if (result != null) {
            this.size.decrementAndGet();
            return result;
         }

         if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
         }

         counter = this.applyWaitMethod(counter);
      }
   }

   @Override
   public int drainTo(Collection<? super E> arg0) {
      throw new UnsupportedOperationException();
   }

   @Override
   public int drainTo(Collection<? super E> arg0, int arg1) {
      throw new UnsupportedOperationException();
   }

   @Override
   public boolean offer(E arg0, long arg1, TimeUnit arg2) throws InterruptedException {
      throw new UnsupportedOperationException();
   }

   @Override
   public E poll(long arg0, TimeUnit arg1) throws InterruptedException {
      throw new UnsupportedOperationException();
   }

   @Override
   public int remainingCapacity() {
      throw new UnsupportedOperationException();
   }
}
