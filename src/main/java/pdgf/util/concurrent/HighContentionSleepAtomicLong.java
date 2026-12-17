package pdgf.util.concurrent;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

public class HighContentionSleepAtomicLong {
   private final AtomicLong value = new PaddedAtomicLong(0L);

   public HighContentionSleepAtomicLong(long initialValue) {
      this.value.set(initialValue);
   }

   public HighContentionSleepAtomicLong() {
   }

   public final long get() {
      return this.value.get();
   }

   public final void set(long newValue) {
      this.value.set(newValue);
   }

   public final void lazySet(long newValue) {
      this.value.lazySet(newValue);
   }

   public final long getAndSet(long newValue) {
      long current;
      do {
         current = this.get();
      } while (!this.compareAndSet(current, newValue));

      return current;
   }

   public boolean compareAndSet(long current, long next) {
      if (this.value.compareAndSet(current, next)) {
         return true;
      } else {
         LockSupport.parkNanos(1L);
         return false;
      }
   }

   public final boolean weakCompareAndSet(long expect, long update) {
      return this.value.weakCompareAndSet(expect, update);
   }

   public final long getAndIncrement() {
      long current;
      long next;
      do {
         current = this.get();
         next = current + 1L;
      } while (!this.compareAndSet(current, next));

      return current;
   }

   public final long getAndDecrement() {
      long current;
      long next;
      do {
         current = this.get();
         next = current - 1L;
      } while (!this.compareAndSet(current, next));

      return current;
   }

   public final long getAndAdd(long delta) {
      long current;
      long next;
      do {
         current = this.get();
         next = current + delta;
      } while (!this.compareAndSet(current, next));

      return current;
   }

   public final long incrementAndGet() {
      long current;
      long next;
      do {
         current = this.get();
         next = current + 1L;
      } while (!this.compareAndSet(current, next));

      return next;
   }

   public final long decrementAndGet() {
      long current;
      long next;
      do {
         current = this.get();
         next = current - 1L;
      } while (!this.compareAndSet(current, next));

      return next;
   }

   public final long addAndGet(long delta) {
      long current;
      long next;
      do {
         current = this.get();
         next = current + delta;
      } while (!this.compareAndSet(current, next));

      return next;
   }

   @Override
   public String toString() {
      return this.value.toString();
   }

   public int intValue() {
      return this.value.intValue();
   }

   public long longValue() {
      return this.value.longValue();
   }

   public float floatValue() {
      return this.value.floatValue();
   }

   public double doubleValue() {
      return this.value.doubleValue();
   }
}
