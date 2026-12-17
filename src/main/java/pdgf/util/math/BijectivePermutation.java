package pdgf.util.math;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Logger;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.BenchmarkResult;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.random.PdgfDefaultRandom;

public abstract class BijectivePermutation {
   protected static final boolean DO_CHECKS = false;
   private static final Logger log = Logger.getLogger(BijectivePermutation.class);
   public static final long MAX_VALUE = Long.MAX_VALUE;
   public static final long ONE_L = 1L;
   public static final BigInteger BIG_LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);
   private final long max;
   protected final BijectivePermutationParameter parameters;
   private static AtomicLong big = new AtomicLong();
   private static AtomicLong longmod = new AtomicLong();
   private static AtomicLong llong = new AtomicLong();
   private static AtomicLong longPow = new AtomicLong();
   private static long count = 0L;
   private static boolean traceInstance;

   BijectivePermutation(BijectivePermutationParameter parameterObject, long max2) {
      this.parameters = parameterObject;
      this.max = max2;
   }

   public static String debug_GetInstanceCount() {
      return BijectivePermutationLongPow2.class.getName()
         + ": "
         + longPow.get()
         + "\n"
         + BijectivePermutationLong.class.getName()
         + ": "
         + llong.get()
         + "\n"
         + BijectivePermutationModLong.class.getName()
         + ": "
         + longmod.get()
         + "\n"
         + BijectivePermutationBigInt.class.getName()
         + ": "
         + big.get();
   }

   public static BijectivePermutation newInstance(long max, Random r) {
      BijectivePermutationParameter permParams = getPermutationParameters(max, r);
      return newInstance(permParams);
   }

   public static BijectivePermutation newInstance(BijectivePermutationParameter permParams) {
      if (traceInstance) {
         log.info("Caller:\n" + StaticHelper.getCallerTree(5));
      }

      if (permParams.max <= 2L) {
         return new DummyBijectivePermutation(permParams.max);
      } else {
         BijectivePermutation perm;
         if (hasNoLongOverflow(permParams)) {
            if (NumberUtils.isPowOf2(permParams.max)) {
               perm = new BijectivePermutationLongPow2(permParams);
               longPow.incrementAndGet();
            } else {
               perm = new BijectivePermutationLong(permParams);
               llong.incrementAndGet();
            }
         } else {
            perm = new BijectivePermutationModLong(permParams);
            longmod.incrementAndGet();
         }

         if (Constants.VALIDATE_MODE) {
            perm = new BijectivePermuationValidationWrapper(perm, new BijectivePermutationBigInt(permParams));
            big.incrementAndGet();
         }

         return perm;
      }
   }

   private static boolean hasNoLongOverflow(BijectivePermutationParameter param) {
      BigInteger permMAXResult = param.p.multiply(param.b).add(param.c);
      BigInteger invpermResult = param.p.subtract(param.c).multiply(param.b_inv);
      BigInteger invpermResult2 = invpermResult.mod(param.p).add(param.p);
      return permMAXResult.compareTo(BIG_LONG_MAX) <= 0 && invpermResult.compareTo(BIG_LONG_MAX) <= 0 && invpermResult2.compareTo(BIG_LONG_MAX) <= 0;
   }

   public static BijectivePermutationParameter getPermutationParameters(long max, Random r) {
      if (max < 3L) {
         return new BijectivePermutationParameter(max, BigInteger.valueOf(max), BigInteger.valueOf(1L), BigInteger.valueOf(1L), BigInteger.valueOf(1L));
      } else if (r == null) {
         throw new IllegalArgumentException("random was NULL");
      } else {
         BigInteger p = BigInteger.valueOf(max);
         long limit_b = Math.min(max, 2147483647L);
         BigIntTupel result = getElementAndInverseElementModP(r, limit_b, p);
         BigInteger b = result.b;
         BigInteger b_inv = result.b_inv;
         long limit_c = Math.min(Long.MAX_VALUE - max, Math.min(max, 2147483647L));
         long tmp_c = (long)(r.nextDouble() * limit_c);
         if (tmp_c < 0L) {
            throw new ArithmeticException("Parameter candidate c out of bounds: " + tmp_c);
         } else {
            BigInteger c = BigInteger.valueOf(tmp_c);
            return new BijectivePermutationParameter(max, p, b, b_inv, c);
         }
      }
   }

   static BigIntTupel getElementAndInverseElementModP(Random r, long limit_b, BigInteger p) throws ArithmeticException {
      long p_long = p.longValue();
      boolean p_IsEven = (p_long & 1L) == 0L;
      int trys = 0;

      do {
         long tmp_b = (long)(r.nextDouble() * limit_b);
         if (p_IsEven && (tmp_b & 1L) == 0L) {
            tmp_b++;
         }

         if (gcd(tmp_b, p_long) == 1L) {
            try {
               BigInteger b = BigInteger.valueOf(tmp_b);
               BigInteger b_inv = b.modInverse(p);
               if (b_inv.signum() == 1 && b.multiply(b_inv).mod(p).compareTo(BigInteger.ONE) == 0) {
                  return new BigIntTupel(b, b_inv);
               }
            } catch (ArithmeticException var13) {
            }
         }
      } while (trys++ < 1000);

      throw new ArithmeticException("Inversion of Permutation is not possible because there is no multiplicative inverse element in Ring Z" + p);
   }

   protected static boolean checkForAddOverflow(long b, long a, long max) {
      return b >= max - a;
   }

   private static long gcd(long p, long q) {
      long u = p;
      long v = q;
      if (p != 0L && q != 0L) {
         if (p > 0L) {
            u = -p;
         }

         if (q > 0L) {
            v = -q;
         }

         int k;
         for (k = 0; (u & 1L) == 0L && (v & 1L) == 0L && k < 63; k++) {
            u /= 2L;
            v /= 2L;
         }

         if (k == 63) {
            throw new ArithmeticException("GCD_OVERFLOW_64_BITS p: " + p + " q:" + q);
         } else {
            long t = (u & 1L) == 1L ? v : -(u / 2L);

            while (true) {
               while ((t & 1L) != 0L) {
                  if (t > 0L) {
                     u = -t;
                  } else {
                     v = t;
                  }

                  t = (v - u) / 2L;
                  if (t == 0L) {
                     return -u * (1L << k);
                  }
               }

               t /= 2L;
            }
         }
      } else if (p != Long.MIN_VALUE && q != Long.MIN_VALUE) {
         return Math.abs(p) + Math.abs(q);
      } else {
         throw new ArithmeticException("GCD_OVERFLOW_64_BITS p: " + p + " q:" + q);
      }
   }

   public abstract long getPermutation(BigInteger var1);

   public abstract long getPermutation(long var1);

   public abstract long getInversePermutation(BigInteger var1);

   public abstract long getInversePermutation(long var1);

   static long mathematicalMod(long x, long modulus) {
      return (x % modulus + modulus) % modulus;
   }

   static int mathematicalMod(int x, int modulus) {
      return (x % modulus + modulus) % modulus;
   }

   public final long getMax() {
      return this.max;
   }

   @Override
   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append(this.getClass().getSimpleName())
         .append(this.parameters)
         .append(" Permutation size (max): ")
         .append(this.getMax())
         .append("\tcount:")
         .append(BijectivePermutation.count)
         .append("\nx \t=>y=perm(x) \tinvperm(y)\n");
      long count = Math.min(20L, this.getMax());

      for (int i = 0; i < count; i++) {
         long result = this.getPermutation(i);
         sb.append(i);
         sb.append(" \t=> ");
         sb.append(result);
         sb.append(" \t");
         sb.append(this.getInversePermutation(result));
         sb.append("\n");
      }

      return sb.toString();
   }

   public static void main(String[] args) throws InterruptedException {
      runAllTest();
   }

   private static void runAllTest() {
      PdgfDefaultRandom r = new PdgfDefaultRandom(1001261L);
      System.out
         .println(
            "start Test batch. \n\tFirst: speed comparison test of different implementations. \n\tSecond: individual correctness tests. \n\tThird: validate all implementations agains "
               + BijectivePermutationBigInt.class.getName()
               + " If no 'error' Message pops up, the tests are successful\n"
         );
      System.out
         .println(
            "###############################################\n Test 1:  speed comparison test of different implementations\n###############################################"
         );
      long max = NumberUtils.pow(2L, 30);
      BijectivePermutationParameter permParams = getTestParameters(max, r);
      BijectivePermutation[] permsToTest = new BijectivePermutation[]{
         new BijectivePermutationLongInvariantMult(permParams),
         new BijectivePermutationLongPow2(permParams),
         new BijectivePermutationLong(permParams),
         new BijectivePermutationModLong(permParams),
         new BijectivePermutationBigInt(permParams)
      };
      runBenchmarks(permsToTest, 6000L, 3, 0.3);
      System.out
         .println(
            "###############################################\nTest 2:   individual correctness tests of implementations\n###############################################"
         );

      for (int i = 0; i < permsToTest.length; i++) {
         runCorectnessTests(permsToTest[i]);
      }

      System.out
         .println(
            "###############################################\nTest 3:  validate all implementations agains BijectivePermutationBigInt\n###############################################"
         );
      max = NumberUtils.pow(2L, 28);
      BijectivePermutationParameter validationPermParams = getTestParameters(max, r);
      BijectivePermutation[] permsToValidate = new BijectivePermutation[]{
         new BijectivePermutationLongInvariantMult(validationPermParams),
         new BijectivePermutationLongPow2(validationPermParams),
         new BijectivePermutationLong(validationPermParams),
         new BijectivePermutationModLong(validationPermParams)
      };
      validateImplementationsAgainstBigInteger(permsToValidate, validationPermParams);
   }

   public static BijectivePermutationParameter getTestParameters(long max, PdgfDefaultRandom r) {
      BijectivePermutationParameter permParams = getPermutationParameters(max, r);
      if (!hasNoLongOverflow(permParams)) {
         System.out.println("Parameters produce long overflow. Parameters not valid to test all implementations.");
      }

      if (!NumberUtils.isPowOf2(permParams.max)) {
         System.out.println("Parameter max is not a power of two. Parameters not valid to test all implementations.");
      }

      return permParams;
   }

   public static void runBenchmarks(BijectivePermutation[] permsToTest, long runningTime, int iter, double warmup) {
      ArrayList<BenchmarkResult> all = new ArrayList<>();

      for (int i = 0; i < permsToTest.length; i++) {
         all.addAll(Arrays.asList(runBenchmark(permsToTest[i], runningTime, iter, warmup)));
      }

      System.out.println("\nTOTAL:\n====================");
      BenchmarkExecutor.printResults(all);
   }

   public static BenchmarkResult[] runBenchmark(final BijectivePermutation p, long runningTime, int iter, double warmup) {
      System.out.println("\ncurrently benchmarking: " + p.getClass().getName());
      ArrayList<Benchmarker<Long>> batch = new ArrayList<>();
      batch.add(new Benchmarker<Long>(p.getClass().getSimpleName() + ".getPermutation()", "", warmup) {
         BijectivePermutation perm = p;
         long max_Pow = p.max - 1L;

         public Long calc(long i) {
            return this.perm.getPermutation(i & this.max_Pow);
         }
      });
      batch.add(new Benchmarker<Long>(p.getClass().getSimpleName() + ".getInversePermutation()", "", warmup) {
         BijectivePermutation perm = p;
         long max_Pow = p.max - 1L;

         public Long calc(long i) {
            return this.perm.getInversePermutation(i & this.max_Pow);
         }
      });
      return BenchmarkExecutor.start(batch, runningTime, iter, false);
   }

   private static void runCorectnessTests(final BijectivePermutation perm) {
      long start = System.currentTimeMillis();
      System.out.println("\nSTART correctness tests for: " + perm.getClass().getName() + "\n#####################################");
      if (perm.max > 2147483647L) {
         throw new IllegalArgumentException("Permutation range only valid from 2 to Integer.maxValue");
      } else {
         System.out.println("test getPermuation()");
         corectnessTest((int)perm.getMax(), new BijectivePermutation.ValueAccessor() {
            private BijectivePermutation p = perm;

            @Override
            public long get(long x) {
               return this.p.getPermutation(x);
            }
         });
         System.out.println("test getInversePermuation()");
         corectnessTest((int)perm.getMax(), new BijectivePermutation.ValueAccessor() {
            private BijectivePermutation p = perm;

            @Override
            public long get(long x) {
               return this.p.getInversePermutation(x);
            }
         });
         System.out.println("test getInversePermutation(getPermutation(x))");
         corectnessTest((int)perm.getMax(), new BijectivePermutation.ValueAccessor() {
            private BijectivePermutation p = perm;

            @Override
            public long get(long x) {
               long y = this.p.getPermutation(x);
               long tmp = this.p.getInversePermutation(y);
               if (tmp != x) {
                  System.out.println(x + ":\t getInversePermutation(getPermutation(x=" + x + ")=" + y + ")=" + tmp + " != x");
               }

               return y;
            }
         });
         System.out.println("finished. Time: " + NumberUtils.formatTime(System.currentTimeMillis() - start));
      }
   }

   public static void corectnessTest(final int max, final BijectivePermutation.ValueAccessor value) {
      final BitSet checkPerm = new BitSet(max);
      int nThreads = Runtime.getRuntime().availableProcessors();
      ExecutorService executor = Executors.newFixedThreadPool(nThreads);
      List<FutureTask> taskList = new ArrayList<>();

      for (int threadID = 0; threadID < nThreads; threadID++) {
         final int start = (int)(StaticHelper.getPartitionStart(max, nThreads, threadID + 1) - 1L);
         final int stop = (int)StaticHelper.getPartitionStop(max, nThreads, threadID + 1);
         taskList.add((FutureTask)executor.submit(new Runnable() {
            @Override
            public void run() {
               for (int i = start; i < stop; i++) {
                  long permVal = value.get(i);
                  if (permVal > max) {
                     System.out.println(i + ":\t Permutation value exceeds max: " + value + "\t permVal: " + permVal);
                  } else if (checkPerm.get(i)) {
                     System.out.println(i + ": Duplicate permutation value: " + permVal);
                  } else {
                     checkPerm.set(i);
                  }
               }
            }
         }));
      }

      awaitCompletion(taskList);
      executor.shutdown();
      int idx = -1;

      while ((idx = checkPerm.nextClearBit(idx + 1)) < max) {
         System.out.println(idx + ": missing permutation value for : " + idx + "\n");
      }
   }

   public static void validateImplementationsAgainstBigInteger(BijectivePermutation[] toValidate, BijectivePermutationParameter params) {
      long max = params.max;
      if (max > 2147483647L) {
         throw new IllegalArgumentException("Permutation range only valid from 2 to Integer.maxValue");
      } else {
         System.out
            .println(
               "max is: "
                  + max
                  + " required size:"
                  + NumberUtils.formatBytes(max * 32L / 8L)
                  + ". This value plus a few hundreds of MB more is the HeapSpace -Xmx required to run this test"
            );
         System.out
            .println(
               "Computing valid reference values using "
                  + BijectivePermutationBigInt.class.getName()
                  + ". Other implementations will be tested against this reference"
            );
         final int[] compareValues = new int[(int)max];

         try {
            Thread.sleep(10000L);
         } catch (InterruptedException var16) {
            var16.printStackTrace();
         }

         int nThreads = Runtime.getRuntime().availableProcessors();
         ExecutorService executor = Executors.newFixedThreadPool(nThreads);
         List<FutureTask> fillTasks = new ArrayList<>();
         final BijectivePermutationBigInt validValuesSource = new BijectivePermutationBigInt(params);

         for (int threadID = 0; threadID < nThreads; threadID++) {
            final int start = (int)(StaticHelper.getPartitionStart(max, nThreads, threadID + 1) - 1L);
            final int stop = (int)StaticHelper.getPartitionStop(max, nThreads, threadID + 1);
            fillTasks.add((FutureTask)executor.submit(new Runnable() {
               @Override
               public void run() {
                  for (int i = start; i < stop; i++) {
                     compareValues[i] = (int)validValuesSource.getPermutation(i);
                  }
               }
            }));
         }

         awaitCompletion(fillTasks);

         for (final BijectivePermutation permToValidate : toValidate) {
            System.out.println("Validating: " + permToValidate.getClass().getName());

            for (int threadID = 0; threadID < nThreads; threadID++) {
               final int start = (int)(StaticHelper.getPartitionStart(max, nThreads, threadID + 1) - 1L);
               final int stop = (int)StaticHelper.getPartitionStop(max, nThreads, threadID + 1);
               fillTasks.add(
                  (FutureTask)executor.submit(
                     new Runnable() {
                        @Override
                        public void run() {
                           for (int i = start; i < stop; i++) {
                              long val = permToValidate.getPermutation(i);
                              if (compareValues[i] != val) {
                                 System.out.println("error in getPermutation(" + i + "). value was: " + val + " should be: " + compareValues[i]);
                              } else if (permToValidate.getInversePermutation(val) != i) {
                                 System.out
                                    .println(
                                       "error in getInversePermutation("
                                          + val
                                          + "). value was: "
                                          + permToValidate.getInversePermutation(val)
                                          + " should be: "
                                          + i
                                    );
                              }
                           }
                        }
                     }
                  )
               );
            }

            awaitCompletion(fillTasks);
         }

         executor.shutdown();
      }
   }

   public static void awaitCompletion(List<FutureTask> fillTasks) {
      for (FutureTask t : fillTasks) {
         try {
            t.get();
         } catch (InterruptedException var4) {
            var4.printStackTrace();
         } catch (ExecutionException var5) {
            var5.printStackTrace();
         }
      }
   }

   @Override
   public abstract boolean equals(Object var1);

   @Override
   public abstract int hashCode();

   public static void traceInstances(boolean b) {
      traceInstance = b;
   }

   private interface ValueAccessor {
      long get(long var1);
   }
}
