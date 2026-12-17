package pdgf.util.concurrent;

import java.lang.reflect.Field;
import java.security.AccessController;
import java.security.PrivilegedExceptionAction;
import java.util.concurrent.atomic.AtomicLong;
import sun.misc.Unsafe;

public interface Sequence {
   void set(long var1);

   long get();

   long addAndGet(long var1);

   long getAndIncrement();

   public static class AtomicLongSequence extends AtomicLong implements Sequence {
      private long p1;
      private long p2;
      private long p3;
      private long p4;
      private long p5;
      private long p6 = 7L;

      public long sumPaddingToPreventOptimisation() {
         return this.p1 + this.p2 + this.p3 + this.p4 + this.p5 + this.p6;
      }
   }

   public static class LongSequence implements Sequence {
      private static final Unsafe THE_UNSAFE;
      private static final long valueOffset;
      private final long[] paddedValue = new long[15];

      public LongSequence() {
         this.setOrdered(0L);
      }

      public LongSequence(long initialValue) {
         this.setOrdered(initialValue);
      }

      @Override
      public long get() {
         return THE_UNSAFE.getLongVolatile(this.paddedValue, valueOffset);
      }

      @Override
      public void set(long value) {
         THE_UNSAFE.putOrderedLong(this.paddedValue, valueOffset, value);
      }

      private void setOrdered(long value) {
         THE_UNSAFE.putOrderedLong(this.paddedValue, valueOffset, value);
      }

      public boolean compareAndSet(long expectedValue, long newValue) {
         return THE_UNSAFE.compareAndSwapLong(this.paddedValue, valueOffset, expectedValue, newValue);
      }

      @Override
      public String toString() {
         return Long.toString(this.get());
      }

      public long incrementAndGet() {
         return this.addAndGet(1L);
      }

      @Override
      public long addAndGet(long increment) {
         long currentValue;
         long newValue;
         do {
            currentValue = this.get();
            newValue = currentValue + increment;
         } while (!this.compareAndSet(currentValue, newValue));

         return newValue;
      }

      @Override
      public long getAndIncrement() {
         long current;
         long next;
         do {
            current = this.get();
            next = current + 1L;
         } while (!this.compareAndSet(current, next));

         return current;
      }

      static {
         try {
            PrivilegedExceptionAction<Unsafe> action = new PrivilegedExceptionAction<Unsafe>() {
               public Unsafe run() throws Exception {
                  Field theUnsafe = Unsafe.class.getDeclaredField("theUnsafe");
                  theUnsafe.setAccessible(true);
                  return (Unsafe)theUnsafe.get(null);
               }
            };
            THE_UNSAFE = AccessController.doPrivileged(action);
         } catch (Exception var2) {
            throw new RuntimeException("Unable to load unsafe", var2);
         }

         int base = THE_UNSAFE.arrayBaseOffset(long[].class);
         int scale = THE_UNSAFE.arrayIndexScale(long[].class);
         valueOffset = base + scale * 7;
      }
   }
}
