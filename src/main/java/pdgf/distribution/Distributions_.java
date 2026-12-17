package pdgf.distribution;

import pdgf.plugin.AbstractPDGFRandom;

class Distributions_ {
   protected Distributions_() {
      throw new RuntimeException("Non instantiable");
   }

   public static double geometricPdf(int k, double p) {
      if (k < 0) {
         throw new IllegalArgumentException();
      } else {
         return p * Math.pow(1.0 - p, k);
      }
   }

   public static double nextBurr1(double r, int nr, AbstractPDGFRandom randomGenerator) {
      double y = Math.exp(Math.log(randomGenerator.nextDouble()) / r);
      switch (nr) {
         case 2:
            return -Math.log(1.0 / y - 1.0);
         case 3:
         case 4:
         case 5:
         case 6:
         case 9:
         default:
            return 0.0;
         case 7:
            return Math.log(2.0 * y / (2.0 - 2.0 * y)) / 2.0;
         case 8:
            return Math.log(Math.tan(y * Math.PI / 2.0));
         case 10:
            return Math.sqrt(-Math.log(1.0 - y));
      }
   }

   public static double nextBurr2(double r, double k, int nr, AbstractPDGFRandom randomGenerator) {
      double u = randomGenerator.nextDouble();
      double y = Math.exp(-Math.log(u) / r) - 1.0;
      switch (nr) {
         case 3:
            return Math.exp(-Math.log(y) / k);
         case 4:
            y = Math.exp(k * Math.log(y)) + 1.0;
            return k / y;
         case 5:
            return Math.atan(-Math.log(y / k));
         case 6:
            y = -Math.log(y / k) / r;
            return Math.log(y + Math.sqrt(y * y + 1.0));
         case 7:
         case 8:
         case 10:
         case 11:
         default:
            return 0.0;
         case 9:
            y = 1.0 + 2.0 * u / (k * (1.0 - u));
            y = Math.exp(Math.log(y) / r) - 1.0;
            return Math.log(y);
         case 12:
            return Math.exp(Math.log(y) / k);
      }
   }

   public static double nextCauchy(AbstractPDGFRandom randomGenerator) {
      return Math.tan(Math.PI * randomGenerator.nextDouble());
   }

   public static double nextErlang(double variance, double mean, AbstractPDGFRandom randomGenerator) {
      int k = (int)(mean * mean / variance + 0.5);
      k = k > 0 ? k : 1;
      double a = k / mean;
      double prod = 1.0;

      for (int i = 0; i < k; i++) {
         prod *= randomGenerator.nextDouble();
      }

      return -Math.log(prod) / a;
   }

   public static int nextGeometric(double p, AbstractPDGFRandom randomGenerator) {
      double u = randomGenerator.nextDouble();
      return (int)(Math.log(u) / Math.log(1.0 - p));
   }

   public static double nextLambda(double l3, double l4, AbstractPDGFRandom randomGenerator) {
      double l_sign;
      if (!(l3 < 0.0) && !(l4 < 0.0)) {
         l_sign = 1.0;
      } else {
         l_sign = -1.0;
      }

      double u = randomGenerator.nextDouble();
      return l_sign * (Math.exp(Math.log(u) * l3) - Math.exp(Math.log(1.0 - u) * l4));
   }

   public static double nextLaplace(AbstractPDGFRandom randomGenerator) {
      double u = randomGenerator.nextDouble();
      u = u + u - 1.0;
      return u > 0.0 ? -Math.log(1.0 - u) : Math.log(1.0 + u);
   }

   public static double nextLogistic(AbstractPDGFRandom randomGenerator) {
      double u = randomGenerator.nextDouble();
      return -Math.log(1.0 / u - 1.0);
   }

   public static double nextPowLaw(double alpha, double cut, AbstractPDGFRandom randomGenerator) {
      return cut * Math.pow(randomGenerator.nextDouble(), 1.0 / (alpha + 1.0));
   }

   public static double nextTriangular(AbstractPDGFRandom randomGenerator) {
      double u = randomGenerator.nextDouble();
      return u <= 0.5 ? Math.sqrt(2.0 * u) - 1.0 : 1.0 - Math.sqrt(2.0 * (1.0 - u));
   }

   public static double nextWeibull(double alpha, double beta, AbstractPDGFRandom randomGenerator) {
      return Math.pow(beta * -Math.log(1.0 - randomGenerator.nextDouble()), 1.0 / alpha);
   }

   public static int nextZipfInt(double z, AbstractPDGFRandom randomGenerator) {
      double b = Math.pow(2.0, z - 1.0);
      double constant = -1.0 / (z - 1.0);
      int result = 0;

      double v;
      double t;
      do {
         double u = randomGenerator.nextDouble();
         v = randomGenerator.nextDouble();
         result = (int)Math.floor(Math.pow(u, constant));
         t = Math.pow(1.0 + 1.0 / result, z - 1.0);
      } while (!(v * result * (t - 1.0) / (b - 1.0) <= t / b));

      return result;
   }
}
