package pdgf.util.math;

import java.util.ArrayList;
import java.util.HashMap;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.Constants;

public abstract class GrowingCrossProduct {
   final long start_left;
   final long start_right;
   final long growth_left;
   final long growth_right;
   final long generations;

   GrowingCrossProduct(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      this.start_left = start_left;
      this.start_right = start_right;
      this.growth_left = growth_left;
      this.growth_right = growth_right;
      this.generations = generations;
   }

   public static GrowingCrossProduct newInstance(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      GrowingCrossProduct result;
      if (GrowingCrossProductLong.checkOverflow(start_left, start_right, growth_left, growth_right, generations)) {
         if (GrowingCrossProductBigInt.checkOverflow(start_left, start_right, growth_left, growth_right, generations)) {
            throw new ArithmeticException(
               GrowingCrossProduct.class.getName()
                  + " number of ID's in cross Product exceeds Long.maxValue\nLongMax:\t "
                  + Long.MAX_VALUE
                  + "\nmaxID:\t "
                  + GrowingCrossProductBigInt.getTotalSize_B(start_left, start_right, growth_left, growth_right, generations)
                  + "\nNo alternative implementation available.\nParameters:\nstartLeft: "
                  + start_left
                  + "\nstartRight: "
                  + start_right
                  + "\ngrowthLeft: "
                  + growth_left
                  + "\ngrowthRight: "
                  + growth_right
                  + "\ngenerations: "
                  + generations
            );
         }

         result = new GrowingCrossProductBigInt(start_left, start_right, growth_left, growth_right, generations);
      } else {
         result = new GrowingCrossProductLong(start_left, start_right, growth_left, growth_right, generations);
      }

      if (Constants.VALIDATE_MODE) {
         GrowingCrossProduct validate = new GrowingCrossProductBigInt(start_left, start_right, growth_left, growth_right, generations);
         result = new GrowingCrossProductValidateWraper(result, validate);
      }

      return result;
   }

   public static void main(String[] args) {
      GrowingCrossProduct gcp2 = newInstance(200L, 300L, 2000L, 2000L, 100L);
      long generations = 2L;
      GrowingCrossProduct gcp = newInstance(2L, 3L, 2L, 2L, generations);
      System.out.println("Test1: Sizes in generations");

      for (int i = 0; i < generations; i++) {
         System.out.println(i + ":" + gcp.getTotalSize(i));
      }

      System.out.println("Test2: Generation for ID's");

      for (long i = 0L; i < gcp.getTotalSize(generations); i++) {
         System.out.println(i + ":" + gcp.getGeneration(i));
      }

      System.out.println("Test3: Pairs for for ID's");

      for (long i = 0L; i < gcp.getTotalSize(generations); i++) {
         System.out.println(i + ":" + gcp.getPair(i));
      }

      generations = 13L;
      gcp = newInstance(3L, 4L, 5L, 10L, generations);
      HashMap<GrowingCrossProduct.Pair, GrowingCrossProduct.Pair> pairStore = new HashMap<>();
      GrowingCrossProduct.Pair tmp = null;
      long size = gcp.getTotalSize(generations);
      System.out.println("Test4: correctness. Checking " + size + " pairs.");
      long errCounter = 0L;

      for (long i = 0L; i < size; i++) {
         tmp = gcp.getPair(i);
         tmp = pairStore.put(tmp, tmp);
         if (tmp != null) {
            System.out.println("dupplicate pair! id=" + i + " " + tmp);
            errCounter++;
         }
      }

      if (errCounter > 0L) {
         System.out.println("detected " + errCounter + " dupplicates");
      }

      errCounter = 0L;
      long leftGenSize = gcp.getLeftSize(generations);
      long rightGenSize = gcp.getRightSize(generations);

      for (long ix = 0L; ix < leftGenSize; ix++) {
         for (long j = 0L; j < rightGenSize; j++) {
            tmp = pairStore.get(gcp.new Pair(ix, j));
            if (tmp == null) {
               System.out.println("missing pair (" + ix + ":" + j + ")");
               errCounter++;
            }
         }
      }

      if (errCounter > 0L) {
         System.out.println("detected " + errCounter + " missing pairs");
      } else {
         System.out.println("All ok");
      }

      long start_left = 200L;
      long start_right = 300L;
      long growth_left = 2000L;
      long growth_right = 2000L;
      long gen = 100L;
      GrowingCrossProduct[] gcps = new GrowingCrossProduct[]{
         new GrowingCrossProductInt128(200L, 300L, 2000L, 2000L, 100L),
         new GrowingCrossProductBigInt(200L, 300L, 2000L, 2000L, 100L),
         new GrowingCrossProductLong(200L, 300L, 2000L, 2000L, 100L)
      };
      ArrayList<Benchmarker<Long>> batch = Benchmarker.createBatch(Long.class);

      for (int ix = 0; ix < gcps.length; ix++) {
         final GrowingCrossProduct p = gcps[ix];
         batch.add(new Benchmarker<Long>(p.getClass().getSimpleName() + ".getGeneration()", "") {
            final GrowingCrossProduct gp = p;
            final long maxID = this.gp.getTotalSize(100L);

            public Long calc(long i) {
               return this.gp.getGeneration(i % this.maxID);
            }
         });
         batch.add(new Benchmarker<Long>(p.getClass().getSimpleName() + ".getPair()", "") {
            final GrowingCrossProduct gp = p;
            final long maxID = this.gp.getTotalSize(100L);

            public Long calc(long i) {
               return this.gp.getPair(i % this.maxID).left;
            }
         });
      }

      BenchmarkExecutor.setSink(new Benchmarker.LongSink(), batch);
      BenchmarkExecutor.start(batch, 3000L, 4);
   }

   public abstract GrowingCrossProduct.Pair getPair(long var1);

   public abstract long getGeneration(long var1);

   public abstract long getLeftSize(long var1);

   public abstract long getRightSize(long var1);

   public abstract long getTotalSize(long var1);

   @Override
   public String toString() {
      return "\nParameters:\nstartLeft: "
         + this.start_left
         + "\nstartRight: "
         + this.start_right
         + "\ngrowthLeft: "
         + this.growth_left
         + "\ngrowthRight: "
         + this.growth_right
         + "\ngenerations: "
         + this.generations;
   }

   public class Pair {
      public long left;
      public long right;

      public Pair(long left, long right) {
         this.left = left;
         this.right = right;
      }

      @Override
      public String toString() {
         return "Pair(" + this.left + "," + this.right + ")";
      }

      @Override
      public int hashCode() {
         return (int)(this.left ^ this.right);
      }

      @Override
      public boolean equals(Object obj) {
         if (obj == this) {
            return true;
         } else if (!(obj instanceof GrowingCrossProduct.Pair)) {
            return false;
         } else {
            GrowingCrossProduct.Pair p = (GrowingCrossProduct.Pair)obj;
            return p.left == this.left && p.right == this.right;
         }
      }
   }
}
