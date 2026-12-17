package pdgf.util;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SpreadGenerator {
   private static final boolean DEBUG = false;
   private static final boolean TIMESTATISTICS = true;
   private static final String formatString = Constants.DATETIME_FORMAT_DEFAULT;
   private static final String defaultStartDate = "2000-01-01";
   private static final long DEFAULT_ERROR_RATE = 100L;
   private static final long DEFAULT_MIN_CORRECT = 1L;
   private long errorRate;
   private long minCorrect;
   private static final int poolSize = Runtime.getRuntime().availableProcessors();
   private static final ExecutorService service = Executors.newFixedThreadPool(poolSize);
   private static final double SQRT_2PI = Math.sqrt(Math.PI * 2);

   public SpreadGenerator() {
      this.errorRate = 100L;
      this.minCorrect = 1L;
   }

   public SpreadGenerator(double errorRate, long minCorrect) {
      this.errorRate = (long)(1.0 / errorRate);
      this.minCorrect = minCorrect;
   }

   public static void main(String[] args) {
      Random r = new Random(2667823L);
      SpreadGenerator sg = new SpreadGenerator();
      SimpleDateFormat df = new SimpleDateFormat(formatString);
      SimpleDateFormat df2 = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
      int updateSize = 100;
      long range = 86400000L;
      int minSpread = 1;

      long startDate;
      try {
         startDate = df.parse("2000-01-01").getTime();
      } catch (ParseException var23) {
         throw new IllegalArgumentException("Value \"2000-01-01\" does not contain an acceptable date.");
      }

      System.out.println("First 10:");
      long[] values = sg.spread(updateSize, range, minSpread, range / updateSize, r);

      for (int i = 0; i < values.length && i < 10; i++) {
         System.out.println(i + "\t| " + values[i] + "\t\t-> " + df2.format(values[i] + startDate) + " diff: " + (i > 0 ? values[i] - values[i - 1] : ""));
      }

      System.out.println("Last 100:");

      for (int i = values.length - 100; i < values.length; i++) {
         System.out.println(i + "\t| " + values[i] + "\t-> " + df2.format(values[i] + startDate) + " diff: " + (i > 0 ? values[i] - values[i - 1] : ""));
      }

      long min = Long.MAX_VALUE;
      long max = Long.MIN_VALUE;

      for (int i = 1; i < values.length; i++) {
         long val = values[i] - values[i - 1];
         min = Math.min(min, val);
         max = Math.max(max, val);
      }

      System.out.println("Min: " + min + " Max: " + max);
      long sum = 0L;

      for (int i = 0; i < 100; i++) {
         long num = Math.round(gaussianFunction(i, 50.0, 30.0) * 1000.0);
         sum += num;
         System.out.println(i + "\t: " + num);
      }

      System.out.println("sum: " + sum);
      System.out.println(30.0 * SQRT_2PI);
   }

   public static long[] spread_OLD(int count, long range, long minSpread, long maxSpread, double errorRate, long minCorrect, Random r) {
      if (count * maxSpread > range) {
         throw new IllegalArgumentException("count * maxSpread must be < range");
      } else if (count * minSpread > range) {
         throw new IllegalArgumentException("count * minSpread must be < range");
      } else {
         long errRate = (long)(1.0 / errorRate);
         long spreadRange = maxSpread - minSpread;
         long sum = 0L;
         long[] values = new long[count];

         for (int i = 0; i < count; i++) {
            long value = minSpread + r.nextLong() % spreadRange;
            sum += value;
            values[i] = value;
         }

         for (long correct = (range - sum) / count;
            correct > minSpread && correct > minCorrect && spreadRange / correct < errRate;
            correct = (range - sum) / count
         ) {
            sum = 0L;

            for (int i = 0; i < count; i++) {
               long value = values[i] + doubleToLong(r.nextDouble(), correct);
               sum += value;
               values[i] = value;
            }
         }

         long var28 = (range - sum) / count;
         sum = 0L;

         for (int i = 0; i < count; i++) {
            long value = values[i] + var28;
            sum += value;
            values[i] = sum;
         }

         return values;
      }
   }

   public long[] spread(int count, long range, long minSpread, long maxSpread, Random r) {
      if (count * maxSpread > range || count * maxSpread < 0L) {
         throw new IllegalArgumentException(
            "count * maxSpread must be < range. count:" + count + " minSpread:" + minSpread + " maxSpread:" + maxSpread + " range:" + range
         );
      } else if (count * minSpread <= range && count * minSpread >= 0L) {
         long sum = 0L;
         double[] tmp = new double[count];
         double tmpSum = 0.0;
         long[] values = new long[count];
         long time = 0L;

         for (int i = 0; i < count; i++) {
            double d = r.nextDouble();
            tmpSum += d;
            tmp[i] = d;
         }

         double valueRange = range - count * minSpread;
         double correctFactor = valueRange / tmpSum;

         for (int i = 0; i < count; i++) {
            long val = minSpread + (long)(tmp[i] * correctFactor);
            sum += val;
            values[i] = sum;
         }

         return values;
      } else {
         throw new IllegalArgumentException(
            "count * minSpread must be < range. count:" + count + " minSpread:" + minSpread + " maxSpread:" + maxSpread + " range:" + range
         );
      }
   }

   private static long doubleToLong(double rand, long max) {
      return (long)(rand * max);
   }

   public void setErrorRate(long errorRate) {
      this.errorRate = errorRate;
   }

   public long getErrorRate() {
      return this.errorRate;
   }

   public void setMinCorrect(long minCorrect) {
      this.minCorrect = minCorrect;
   }

   public long getMinCorrect() {
      return this.minCorrect;
   }

   public static double gaussianFunction(long x, double mu, double sigma) {
      return 1.0 / (sigma * SQRT_2PI) * Math.exp(-0.5 * Math.pow((x - mu) / sigma, 2.0));
   }

   public long getRequiredStorageSize(long count) {
      return count * 8L;
   }
}
