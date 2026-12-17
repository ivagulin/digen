package pdgf.distribution;

import java.util.List;
import pdgf.Controller;
import pdgf.plugin.Distribution;
import pdgf.util.random.PdgfDefaultRandom;

public class DistributionTester {
   private static final int SAMPLES = 100000000;
   private static final int MIN = 0;
   private static final int MAX = 100;

   public static int lcm(int... a) {
      int lcm = a.length > 0 ? 1 : 0;

      for (int m : a) {
         int n = m;
         int k = lcm;

         while (m > 0) {
            int g = m;
            m = k % m;
            k = g;
         }

         lcm *= n / k;
      }

      return lcm;
   }

   public static void main(String[] args) {
      System.out.println("lcm: " + lcm(6, 1, 4));
      System.out.println("searching for Distribution implementations");
      List<Class> distClasses = Controller.getInstance().getPlugins(Distribution.class);
      System.out.println("done. found: " + distClasses);
      PdgfDefaultRandom rng = new PdgfDefaultRandom();

      for (Class clazz : distClasses) {
         if (clazz.getPackage().equals(DistributionTester.class.getPackage())) {
            try {
               Distribution d = (Distribution)clazz.newInstance();
               DistributionTester.DistributionTestResult r = testDistribution(d, 0, 100, rng, 100000000);
               System.out.println(r);
            } catch (InstantiationException var7) {
               var7.printStackTrace();
            } catch (IllegalAccessException var8) {
               var8.printStackTrace();
            }
         }
      }
   }

   private static DistributionTester.DistributionTestResult testDistribution(Distribution d, int min, int max, PdgfDefaultRandom rng, int samples) {
      long minL = Long.MAX_VALUE;
      long maxL = Long.MIN_VALUE;
      System.out.println("Benchmarking: " + d);
      long[] vals = new long[max + 1];

      for (int i = 0; i < samples; i++) {
         long sample = d.getLongSample(min, max, rng);
         vals[(int)sample]++;
         maxL = Math.max((long)max, sample);
         minL = Math.min((long)min, sample);
      }

      return new DistributionTester.DistributionTestResult(d.getClass().getName(), min, max, minL, maxL, vals);
   }

   public static class DistributionTestResult {
      private long min;
      private long max;
      private long[] vals;
      private long rangeMin;
      private long rangeMax;
      private String name;

      public DistributionTestResult(String name, long rangeMin, long rangeMax, long min, long max, long[] vals) {
         this.name = name;
         this.rangeMin = rangeMin;
         this.rangeMax = rangeMax;
         this.min = min;
         this.max = max;
         this.vals = vals;
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder(
            this.name + " Range [" + this.rangeMin + ", " + this.rangeMax + "] Samples: [" + this.min + ", " + this.max + "]\n"
         );
         if (this.vals.length > 50) {
            long sum = 0L;
            double x = 50.0 / this.vals.length;
            int last_i = 0;
            int nextPart = 1;

            for (int i = 0; i < this.vals.length; i++) {
               if ((int)(x * i) == nextPart) {
                  sb.append(last_i).append("-").append(i - 1).append("\t: ").append(sum).append('\n');
                  sum = 0L;
                  nextPart++;
                  last_i = i;
               }

               sum += this.vals[i];
            }
         } else {
            for (int i = 0; i < this.vals.length; i++) {
               sb.append(i).append("\t: ").append(this.vals[i]).append('\n');
            }
         }

         return sb.toString();
      }
   }
}
