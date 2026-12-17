package pdgf.util.random;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Random;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.plugin.AbstractPDGFRandom;

public final class PdgfDefaultRandom extends AbstractPDGFRandom {
   private long seed;
   private long currentValue;

   public static void main(String[] args) throws FileNotFoundException, IOException {
      long seed = 663561839530946689L;
      System.out.println(25214903917L);
      System.out.println("start entropy and chi square test");
      new PdgfDefaultRandom(663561839530946689L);
      ArrayList<Benchmarker<Object>> batch = new ArrayList<>();
      addToBatch(new PdgfDefaultRandom(663561839530946689L), batch);
      addToBatch(new Random(663561839530946689L), batch);
      BenchmarkExecutor.start(batch, 3000L, 3);
   }

   private static void addToBatch(final Random r, ArrayList<Benchmarker<Object>> batch) {
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextLong()", "", 0.3) {
         @Override
         public Object calc(long i) {
            return r.nextLong();
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextLong() 1k internal loop ", "", 0.3) {
         @Override
         public Object calc(long i) {
            long res = 0L;

            for (int j = 0; j < 1000; j++) {
               res += r.nextLong();
            }

            return res;
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextint(1000)", "", 0.3) {
         @Override
         public Object calc(long i) {
            return r.nextInt(1000);
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextInt(1000) 1k internal loop ", "", 0.3) {
         @Override
         public Object calc(long i) {
            int res = 0;

            for (int j = 0; j < 1000; j++) {
               res += r.nextInt(1000);
            }

            return res;
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextInt()", "", 0.3) {
         @Override
         public Object calc(long i) {
            return r.nextInt();
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextInt() 1k internal loop ", "", 0.3) {
         @Override
         public Object calc(long i) {
            long res = 0L;

            for (int j = 0; j < 1000; j++) {
               res += r.nextInt();
            }

            return res;
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextDouble()", "", 0.3) {
         @Override
         public Object calc(long i) {
            return r.nextDouble();
         }
      });
      batch.add(new Benchmarker<Object>(r.getClass().getSimpleName() + ".nextDouble() 1k internal loop ", "", 0.3) {
         @Override
         public Object calc(long i) {
            long res = 0L;

            for (int j = 0; j < 1000; j++) {
               res = (long)(res + r.nextDouble());
            }

            return res;
         }
      });
   }

   public PdgfDefaultRandom() {
      this.setSeed(System.currentTimeMillis());
      this.setSeed(this.next());
   }

   public PdgfDefaultRandom(long seed) {
      this.setSeed(seed);
   }

   @Override
   public void reSeed(long seedskip) {
      this.currentValue = seedskip;
   }

   @Override
   public void reSeed(long seed, long skip) {
      this.seed = seed;
      this.currentValue = seed + skip;
   }

   @Override
   public long resetAndNextLong(long skip) {
      long v = this.seed + skip;
      this.currentValue = v;
      return hash(v);
   }

   @Override
   public long seedAndNextLong(long skip, long seed) {
      long v = seed + skip;
      this.seed = seed;
      this.currentValue = v;
      return hash(v);
   }

   @Override
   public void skip() {
      this.currentValue++;
   }

   @Override
   public void skip(long skip) {
      this.currentValue += skip;
   }

   @Override
   public void autoSkip(boolean doAutoSkip) {
      throw new IllegalArgumentException(" auto skip not supported");
   }

   @Override
   public void setAutoSkipStep(long skip) {
      throw new IllegalArgumentException(" auto skip not supported");
   }

   @Override
   public void setSeed(long seed) {
      this.seed = seed;
      this.currentValue = seed;
   }

   @Override
   public long getSeed() {
      return this.seed;
   }

   @Override
   public long nextLongForSeed(long skip, long seed) {
      return hash(seed + skip);
   }

   public static long nextLongForSeed_(long skip, long seed) {
      return hash(seed + skip);
   }

   @Override
   protected long next() {
      long v = this.currentValue + 1L;
      this.currentValue = v;
      return hash(v);
   }

   @Override
   protected long next(long skip) {
      long v = this.currentValue + skip;
      this.currentValue = v;
      return hash(v);
   }

   public static final long hash(long v) {
      v ^= v >>> 15;
      v ^= v << 35;
      v ^= v >>> 4;
      v *= 4768777513237032739L;
      v ^= v << 17;
      v ^= v >>> 31;
      return v ^ v << 8;
   }

   public static void nextBytes(byte[] result, long seed) {
      int numGot = 0;
      int iter = result.length / 8;
      int rest = result.length & 7;

      for (int i = 0; i < iter; i++) {
         long rnd = hash(seed++);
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
         long rnd = hash(seed++);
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
}
