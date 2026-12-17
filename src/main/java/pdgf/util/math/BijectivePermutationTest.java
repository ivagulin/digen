package pdgf.util.math;

import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.random.PdgfDefaultRandom;

public class BijectivePermutationTest {
   private static final double WARMUPTIME_PERCENTAGE = 0.3;
   private long singleRunningTime = 3000L;
   private int bechmarkIterations = 3;

   public static void main(String[] args) {
      new BijectivePermutationTest();
   }

   private BijectivePermutationTest() {
      BenchmarkExecutor.start(this.configureBatch(), this.singleRunningTime, this.bechmarkIterations);
   }

   private Benchmarker[] configureBatch() {
      int max = 954634;
      PdgfDefaultRandom r = new PdgfDefaultRandom(1001261L);
      BijectivePermutationParameter permParams = BijectivePermutation.getPermutationParameters(max, r);
      BijectivePermutation[] permsToTest = new BijectivePermutation[]{
         new BijectivePermutationModLong(permParams), new BijectivePermutationLong(permParams), new BijectivePermutationBigInt(permParams)
      };
      Benchmarker[] benches = new Benchmarker[permsToTest.length * 2];
      int curBench = 0;

      for (int i = 0; i < permsToTest.length; i++) {
         final BijectivePermutation curPerm = permsToTest[i];
         benches[curBench++] = new Benchmarker(curPerm.getClass().getSimpleName() + ".getPermutation", "", 0.3) {
            private BijectivePermutation p = curPerm;
            private long max = curPerm.getMax();

            @Override
            public Object calc(long i) {
               curPerm.getPermutation(i % this.max);
               return null;
            }
         };
         benches[curBench++] = new Benchmarker(curPerm.getClass().getSimpleName() + ".getInversePermutation()", "", 0.3) {
            private BijectivePermutation p = curPerm;
            private long max = curPerm.getMax();

            @Override
            public Object calc(long i) {
               curPerm.getInversePermutation(i % this.max);
               return null;
            }
         };
      }

      return benches;
   }
}
