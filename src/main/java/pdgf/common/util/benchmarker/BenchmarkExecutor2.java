package pdgf.common.util.benchmarker;

import java.util.Arrays;
import java.util.List;
import pdgf.common.NumberUtils;

public class BenchmarkExecutor2 {
   private static final double WARMUP_TIMER_PERCENTAGE = 0.3;
   private static final long def_singleRunningTime = 1000L;
   private static final int def_bechmarkIterations = 5;

   public static int getSinkVals(Benchmarker2... list) {
      int sink = 0;

      for (Benchmarker2 Benchmarker2 : list) {
         sink += Benchmarker2.getSinkValue();
      }

      return sink;
   }

   public static BenchmarkResult2[] start(List<Benchmarker2> batch, long runningTimePerBenchmark, int bechmarkIterations, boolean printBenchmarkResults) {
      return start(batch.toArray(new Benchmarker2[batch.size()]), runningTimePerBenchmark, bechmarkIterations, printBenchmarkResults);
   }

   public static BenchmarkResult2[] start(List<Benchmarker2> batch, long runningTimePerBenchmark, int bechmarkIterations) {
      return start(batch.toArray(new Benchmarker2[batch.size()]), runningTimePerBenchmark, bechmarkIterations, true);
   }

   public static BenchmarkResult2[] start(Benchmarker2[] batch, long runningTimePerBenchmark, int bechmarkIterations) {
      return start(batch, runningTimePerBenchmark, bechmarkIterations, true);
   }

   public static BenchmarkResult2[] start(Benchmarker2[] batch, long runningTimePerBenchmark, int bechmarkIterations, boolean printResults) {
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

         BenchmarkResult2[] results = getBenchmarkResults(batch, times, iterationsPerBatch, bechmarkIterations);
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

   public static long estimatedBatchRunntime(Benchmarker2[] batch, long runningTimePerBenchmark, int bechmarkIterations) {
      return (bechmarkIterations + 1) * runningTimePerBenchmark * batch.length;
   }

   public static void printResults(List<BenchmarkResult2> results) {
      printResults(results.toArray(new BenchmarkResult2[results.size()]));
   }

   public static void printResults(BenchmarkResult2[] results) {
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

   private static BenchmarkResult2[] getBenchmarkResults(Benchmarker2[] batch, long[] times, long[] iterationsPerBatch, int iterations) {
      BenchmarkResult2[] results = new BenchmarkResult2[batch.length];

      for (int i = 0; i < batch.length; i++) {
         long valuesTotal = iterationsPerBatch[i] * iterations;
         long valuesPerSecond = valuesTotal * 1000L / times[i];
         results[i] = new BenchmarkResult2(valuesPerSecond, i + 1, batch[i]);
      }

      Arrays.sort((Object[])results);
      return results;
   }

   private static void printOverview(Benchmarker2[] batch) {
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

   private static long[] doWarmUpRun(Benchmarker2[] batch, long time) {
      long[] innerIterations = new long[batch.length];

      for (int i = 0; i < batch.length; i++) {
         innerIterations[i] = batch[i].doTimedBenchmark(time);
      }

      return innerIterations;
   }

   private static void doBenchBatch(long[] randTimes, Benchmarker2[] batch, long[] innerIterations) {
      for (int i = 0; i < batch.length; i++) {
         randTimes[i] += batch[i].doBenchmark(innerIterations[i]);
      }
   }

   public static <T extends Benchmarker2.Sink> void printExampleValues(List<Benchmarker2<T>> batch, long... calcI) {
      printExampleValues(batch.toArray(new Benchmarker2[batch.size()]), calcI);
   }

   public static void printExampleValues(Benchmarker2[] batch, long... calcI) {
      int maxNameLen = getBatchMaxNameLen(batch);
      System.out.println("ExampleValues\n=================");
      String formatString = "%-3d| %" + maxNameLen + "s | value: %s\n";

      for (long val : calcI) {
         System.out.println("for value: " + val);

         for (int i = 0; i < batch.length; i++) {
            batch[i].calc(val);
            System.out.printf(formatString, i + 1, batch[i].getName(), batch[i].getSink().getLastValue().toString());
         }
      }
   }

   private static int getBatchMaxNameLen(Benchmarker2[] batch) {
      int maxNameLen = 0;

      for (int i = 0; i < batch.length; i++) {
         maxNameLen = Math.max(maxNameLen, batch[i].getName().length());
      }

      return maxNameLen;
   }
}
