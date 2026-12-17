package pdgf.util.concurrent;

import java.util.Collection;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class BoundedConcurrentLinkedQueue<E> extends ConcurrentLinkedQueue<E> implements BlockingQueue<E> {
   private final int capacity;
   private AtomicInteger size = new AtomicInteger(0);
   private WaitStrategy w;

   public BoundedConcurrentLinkedQueue(int capacity, WaitStrategy w) {
      this.capacity = capacity;
      this.w = w;
   }

   @Override
   public String toString() {
      return "capacity: " + this.capacity + " WaitStrat: " + this.w.getClass().getName();
   }

   @Override
   public void put(E event) throws InterruptedException {
      int couter = 100;

      while (this.size.get() >= this.capacity || !this.offer(event)) {
         if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
         }

         couter = this.w.doWait(couter);
      }

      this.size.incrementAndGet();
   }

   @Override
   public E take() throws InterruptedException {
      int couter = 100;

      while (true) {
         E result = this.poll();
         if (result != null) {
            this.size.decrementAndGet();
            return result;
         }

         if (Thread.currentThread().isInterrupted()) {
            throw new InterruptedException();
         }

         couter = this.w.doWait(couter);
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
