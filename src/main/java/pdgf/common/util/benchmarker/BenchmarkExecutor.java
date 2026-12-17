package pdgf.common.util.benchmarker;

import java.util.Arrays;
import java.util.List;
import pdgf.common.NumberUtils;

public class BenchmarkExecutor {
   private static final double WARMUP_TIMER_PERCENTAGE = 0.3;
   private static final long def_singleRunningTime = 1000L;
   private static final int def_bechmarkIterations = 5;

   public static <T> void setSink(Benchmarker.Sink<T> sink, List<Benchmarker<T>> list) {
      for (Benchmarker<T> benchmarker : list) {
         benchmarker.setSink(sink);
      }
   }

   public static <T> void setSink(Benchmarker.Sink<T> sink, Benchmarker<T>... list) {
      for (Benchmarker<T> benchmarker : list) {
         benchmarker.setSink(sink);
      }
   }

   public static <T> int getSinkVals(Benchmarker<T>... list) {
      int sink = 0;

      for (Benchmarker<T> benchmarker : list) {
         sink += benchmarker.getSinkValue();
      }

      return sink;
   }

   public static <T> BenchmarkResult[] start(List<Benchmarker<T>> batch, long runningTimePerBenchmark, int bechmarkIterations, boolean printBenchmarkResults) {
      return start(batch.toArray(new Benchmarker[batch.size()]), runningTimePerBenchmark, bechmarkIterations, printBenchmarkResults);
   }

   public static <T> BenchmarkResult[] start(List<Benchmarker<T>> batch, long runningTimePerBenchmark, int bechmarkIterations) {
      return start(batch.toArray(new Benchmarker[batch.size()]), runningTimePerBenchmark, bechmarkIterations, true);
   }

   public static BenchmarkResult[] start(Benchmarker[] batch, long runningTimePerBenchmark, int bechmarkIterations) {
      return start(batch, runningTimePerBenchmark, bechmarkIterations, true);
   }

   public static BenchmarkResult[] start(Benchmarker[] batch, long runningTimePerBenchmark, int bechmarkIterations, boolean printResults) {
      long start = System.currentTimeMillis();
      if (batch != null && batch.length >= 1) {
         long[] times = new long[batch.length];
         System.out
            .printf(
               "All ok! start benchmark..\nthis will take: %s\n Go and grab some coffee! nothing interesting will happen until its finished, I promise!\n\n",
               NumberUtils.formatTime(estimatedBatchRunntime(batch, runningTimePerBenchmark, bechmarkIterations))
            );
         System.out.println("warmup and loop timeing..");
         long[] iterationsPerBatch = doWarmUpRun(batch, runningTimePerBenchmark);
         System.out.println("going to run ");

         for (int i = 0; i < bechmarkIterations; i++) {
            System.out.println("running batch iteration " + (i + 1) + "/" + bechmarkIterations);
            doBenchBatch(times, batch, iterationsPerBatch);
         }

         BenchmarkResult[] results = getBenchmarkResults(batch, times, iterationsPerBatch, bechmarkIterations);
         if (printResults) {
            printOverview(batch);
            printResults(results);
            System.out.println("\nwhole thing took " + NumberUtils.formatTime(System.currentTimeMillis() - start));
         }

         System.out.println("ignore me:" + getSinkVals(batch));
         return results;
      } else {
         System.out.println("ERROR!: Batches are Null or empty");
         return null;
      }
   }

   public static long estimatedBatchRunntime(Benchmarker[] batch, long runningTimePerBenchmark, int bechmarkIterations) {
      return estimatedBatchRunntime(batch.length, runningTimePerBenchmark, bechmarkIterations);
   }

   public static long estimatedBatchRunntime(int batchSize, long runningTimePerBenchmark, int bechmarkIterations) {
      return (bechmarkIterations + 1) * runningTimePerBenchmark * batchSize;
   }

   public static void printResults(List<BenchmarkResult> results) {
      printResults(results.toArray(new BenchmarkResult[results.size()]));
   }

   public static void printResults(BenchmarkResult[] results) {
      int maxNameLen = 0;
      long maxVal = 0L;

      for (int i = 0; i < results.length; i++) {
         maxNameLen = Math.max(maxNameLen, results[i].getName().length());
         maxVal = Math.max(maxVal, results[i].getValue());
      }

      maxVal = Long.toString(maxVal).length();
      maxVal = maxVal / 3L + maxVal;
      String formatString = "%-3d| %" + maxNameLen + "s | values/s: %," + maxVal + "d\n";
      System.out.println("\nTimeings:\n-----------------");

      for (int i = results.length - 1; i >= 0; i--) {
         System.out.print(results[i].toString(formatString));
      }
   }

   private static BenchmarkResult[] getBenchmarkResults(Benchmarker[] batch, long[] times, long[] iterationsPerBatch, int iterations) {
      BenchmarkResult[] results = new BenchmarkResult[batch.length];

      for (int i = 0; i < batch.length; i++) {
         long valuesTotal = iterationsPerBatch[i] * iterations;
         long valuesPerSecond = valuesTotal * 1000L / times[i];
         results[i] = new BenchmarkResult(valuesPerSecond, i + 1, batch[i]);
      }

      Arrays.sort((Object[])results);
      return results;
   }

   private static void printOverview(Benchmarker[] batch) {
      System.out.println("\nResults:\n=================\nIndex | Name | Description:\n---------------");
      int maxNameLen = 0;

      for (int i = 0; i < batch.length; i++) {
         maxNameLen = Math.max(maxNameLen, batch[i].name.length());
      }

      String formatString = "%-3d| %" + maxNameLen + "s | %s\n";

      for (int i = 0; i < batch.length; i++) {
         System.out.format(formatString, i + 1, batch[i].name, batch[i].desc);
      }
   }

   private static long[] doWarmUpRun(Benchmarker[] batch, long time) {
      long[] innerIterations = new long[batch.length];

      for (int i = 0; i < batch.length; i++) {
         innerIterations[i] = batch[i].doTimedBenchmark(time);
      }

      return innerIterations;
   }

   private static void doBenchBatch(long[] randTimes, Benchmarker[] batch, long[] innerIterations) {
      for (int i = 0; i < batch.length; i++) {
         randTimes[i] += batch[i].doBenchmark(innerIterations[i]);
      }
   }

   public static <T> void printExampleValues(List<Benchmarker<T>> batch, long... calcI) {
      printExampleValues(batch.toArray(new Benchmarker[batch.size()]), calcI);
   }

   public static void printExampleValues(Benchmarker[] batch, long... calcI) {
      int maxNameLen = getBatchMaxNameLen(batch);
      System.out.println("ExampleValues\n=================");
      String formatString = "%-3d| %" + maxNameLen + "s | value: %s\n";
      long[] arr$ = calcI;
      int len$ = calcI.length;

      for (int i$ = 0; i$ < len$; i$++) {
         Long val = arr$[i$];
         System.out.println("for value: " + val);

         for (int i = 0; i < batch.length; i++) {
            System.out.printf(formatString, i + 1, batch[i].getName(), batch[i].calc(val).toString());
         }
      }
   }

   private static int getBatchMaxNameLen(Benchmarker[] batch) {
      int maxNameLen = 0;

      for (int i = 0; i < batch.length; i++) {
         maxNameLen = Math.max(maxNameLen, batch[i].getName().length());
      }

      return maxNameLen;
   }
}
