package pdgf.plugin;

import java.util.Random;
import pdgf.util.random.SkipRandom;

public abstract class AbstractPDGFRandom extends Random implements SkipRandom, PDGFPlugin {
   private static final float LONG_TO_FLOAT_2_POW_64_INV;
   private static final double LONG_TO_DOUBLE_2_POW_64_INV;
   private static final int BITS_PER_BYTE = 8;
   private static final int BYTES_PER_INT = 4;
   private static final int BYTES_PER_LONG = 4;

   @Override
   public boolean nextBoolean(long skip) {
      return this.next(skip) >= 0L;
   }

   @Override
   public int nextInt(int n, long skip) {
      return (int)Math.floor(this.nextDouble() * n);
   }

   @Override
   public int nextIntSkip(long skip) {
      return (int)Math.floor(this.nextDouble(skip) * 2.147483647E9);
   }

   @Override
   public float nextFloat(long skip) {
      return (float)this.next(skip) * LONG_TO_FLOAT_2_POW_64_INV + 0.5F;
   }

   @Override
   public double nextDouble(long skip) {
      return this.next(skip) * LONG_TO_DOUBLE_2_POW_64_INV + 0.5;
   }

   public static double asDouble(long value) {
      return value * LONG_TO_DOUBLE_2_POW_64_INV + 0.5;
   }

   @Override
   public long nextLong(long skip) {
      return this.next(skip);
   }

   public void reSeed(long seed, long skip) {
      this.setSeed(seed);
      this.skip(skip);
   }

   public void reSeed(long seedSkip) {
      this.setSeed(seedSkip);
   }

   public long resetAndNextLong(long skip) {
      this.setSeed(this.getSeed());
      return this.nextLong(skip);
   }

   public long seedAndNextLong(long skip, long seed) {
      this.setSeed(seed);
      return this.nextLong(skip);
   }

   public void nextInts(int[] ints, int range) {
      int bits = 32 - Integer.numberOfLeadingZeros(range);
      range++;
      int i = 0;
      int len = ints.length;

      while (i < len) {
         long rnd = this.nextLong() >>> 1;

         for (long n = Math.min(len - i, 64 / bits); n-- > 0L; rnd >>>= bits) {
            ints[i++] = (int)(rnd % range);
         }
      }
   }

   public long nextLongLimited(long max) {
      long bits;
      long val;
      do {
         bits = this.next();
         val = bits % max;
      } while (bits - val + (max - 1L) < 0L);

      return val;
   }

   @Override
   public long nextLong() {
      return this.next();
   }

   @Override
   public double nextDouble() {
      return this.next() * LONG_TO_DOUBLE_2_POW_64_INV + 0.5;
   }

   @Override
   public float nextFloat() {
      return (float)this.next() * LONG_TO_FLOAT_2_POW_64_INV + 0.5F;
   }

   @Override
   public int nextInt(int n) {
      return (int)Math.floor((this.next() * LONG_TO_DOUBLE_2_POW_64_INV + 0.5) * n);
   }

   @Override
   public int nextInt() {
      return (int)Math.floor(this.next() * LONG_TO_DOUBLE_2_POW_64_INV * 2.147483647E9);
   }

   @Override
   protected int next(int bits) {
      return (int)this.next() >>> 48 - bits;
   }

   @Override
   public boolean nextBoolean() {
      return this.next() >= 0L;
   }

   @Override
   public void nextBytes(byte[] result) {
      int numGot = 0;
      int iter = result.length / 8;
      int rest = result.length & 7;

      for (int i = 0; i < iter; i++) {
         long rnd = this.nextLong();
         int rnd_part = (int)(rnd & -1L);
         result[numGot] = (byte)rnd_part;
         result[numGot + 1] = (byte)(rnd_part >> 8);
         result[numGot + 2] = (byte)(rnd_part >> 16);
         result[numGot + 3] = (byte)(rnd_part >> 24);
         rnd_part = (int)(rnd >>> 32);
         result[numGot + 4] = (byte)rnd_part;
         result[numGot + 5] = (byte)(rnd_part >> 8);
         result[numGot + 6] = (byte)(rnd_part >> 16);
         result[numGot + 7] = (byte)(rnd_part >> 24);
         numGot += 8;
      }

      if (rest > 0) {
         long rnd = this.nextLong();
         int rnd_lo = (int)(rnd & -1L);
         int rnd_hi = (int)(rnd >>> 32);
         switch (rest) {
            case 7:
               result[numGot++] = (byte)(rnd_lo >> 8);
            case 6:
               result[numGot++] = (byte)(rnd_lo >> 16);
            case 5:
               result[numGot++] = (byte)(rnd_lo >> 24);
            case 4:
               result[numGot++] = (byte)rnd_hi;
            case 3:
               result[numGot++] = (byte)(rnd_hi >> 8);
            case 2:
               result[numGot++] = (byte)(rnd_hi >> 16);
            case 1:
               result[numGot++] = (byte)(rnd_hi >> 24);
         }
      }
   }

   public abstract long getSeed();

   @Override
   public abstract void setSeed(long var1);

   public abstract long nextLongForSeed(long var1, long var3);

   protected abstract long next();

   protected abstract long next(long var1);

   static {
      double y = Math.pow(2.0, 64.0);
      LONG_TO_DOUBLE_2_POW_64_INV = 1.0 / y;
      LONG_TO_FLOAT_2_POW_64_INV = (float)LONG_TO_DOUBLE_2_POW_64_INV;
   }
}
