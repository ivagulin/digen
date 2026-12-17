package pdgf.util.bitset;

import java.io.IOException;
import pdgf.util.StaticHelper;

public class BitSetFactory {
   private BitSetFactory() {
   }

   public static MyBitSet getBitSet() {
      return getBitSet(BitSetFactory.MODE.HIGH_THROUGHPUT);
   }

   public static MyBitSet getBitSet(BitSetFactory.MODE highThroughput) {
      switch (highThroughput) {
         case LOW_MEM_PROFILE:
         case HIGH_THROUGHPUT:
         default:
            return new MyBitSetJavaUtilIMPL();
      }
   }

   public static void main(String[] args) throws IOException {
      int sparseFactor = 0;
      System.out.println("population will be: 1/" + (1 << sparseFactor) + " == " + 1.0 / (1 << sparseFactor) + "\n");
      long maxBenchtime = 3000L;
      MyBitSet bitset = null;
      MyBitSet var5 = new MyBitSetJavaUtilIMPL();
      testBitset(var5, maxBenchtime, sparseFactor);
   }

   private static void testBitset(MyBitSet bitset, long benchtime, int sparseFactor) throws IOException {
      System.out.println("Testing Bitset: " + bitset.getClass().getName());
      long startsize = StaticHelper.getMemoryUse();
      int iterations = timeBitsetSET(bitset, benchtime, sparseFactor);
      long endtime = testBitsetSET(bitset, iterations, sparseFactor);
      System.out.println(Double.valueOf(iterations * 1000.0 / endtime).longValue() + " set operations per second. Tested: " + iterations + " values");
      iterations = timeBitsetGET(bitset, benchtime, sparseFactor);
      endtime = testBitsetGET(bitset, iterations, sparseFactor);
      System.out.println(Double.valueOf(iterations * 1000.0 / endtime).longValue() + " get operations per second. Tested: " + iterations + " values");
      System.out
         .println("Memorysize per 1000 values: " + Double.valueOf((StaticHelper.getMemoryUse() - startsize) * 1000.0 / iterations).longValue() + " bytes");
      System.out.println("====================================");
   }

   private static long testBitsetGET(MyBitSet bitset, int iterations, int sparseFactor) {
      long starttime = System.currentTimeMillis();

      for (int i = iterations - 1; i >= 0; i--) {
         bitset.get(i << sparseFactor);
      }

      return System.currentTimeMillis() - starttime;
   }

   private static long testBitsetSET(MyBitSet bitsetWAH, int iterations, int sparseFactor) {
      long starttime = System.currentTimeMillis();

      for (int i = iterations - 1; i > 0; i--) {
         bitsetWAH.set(i << sparseFactor);
      }

      return System.currentTimeMillis() - starttime;
   }

   private static int timeBitsetSET(MyBitSet bitsetWAH, long benchtime, int sparseFactor) {
      long endtime = System.currentTimeMillis() + benchtime;
      int iterations = 0;
      int number = 1;

      do {
         iterations++;
         bitsetWAH.set(number);
         number = iterations << sparseFactor;
      } while (System.currentTimeMillis() < endtime && number > 0);

      return iterations;
   }

   private static int timeBitsetGET(MyBitSet bitsetWAH, long benchtime, int sparseFactor) {
      long endtime = System.currentTimeMillis() + benchtime;
      int iterations = 0;
      int number = 1;

      do {
         iterations++;
         bitsetWAH.get(number);
         number = iterations << sparseFactor;
      } while (System.currentTimeMillis() < endtime && number > 0);

      return iterations;
   }

   public static enum MODE {
      LOW_MEM_PROFILE,
      HIGH_THROUGHPUT;
   }
}
