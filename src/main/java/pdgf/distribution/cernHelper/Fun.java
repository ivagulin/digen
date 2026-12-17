package pdgf.distribution.cernHelper;

public class Fun {
   protected Fun() {
      throw new RuntimeException("Non instantiable");
   }

   private static double _fkt_value(double lambda, double z1, double z2, double x_value) {
      return Math.cos(z1 * x_value) / Math.pow(x_value * x_value + z2 * z2, lambda + 0.5);
   }

   public static double bessel2_fkt(double lambda, double beta) {
      double pi = Math.PI;
      double epsilon = 0.01;
      double prod = 0.0;
      double[] b0 = new double[]{-1.5787132, -0.6130827, 0.1735823, 1.4793411, 2.6667307, 4.9086836, 8.1355339};
      double[] b05 = new double[]{-1.9694802, -0.7642538, 0.0826017, 1.4276355, 2.6303682, 4.8857787, 8.1207968};
      double[] b1 = new double[]{-2.9807345, -1.1969943, -0.1843161, 1.2739241, 2.5218256, 4.8172216, 8.0765633};
      double[] b2 = new double[]{-5.9889676, -2.7145389, -1.1781269, 0.6782201, 2.0954009, 4.5452152, 7.9003173};
      double[] b3 = new double[]{-9.680344, -4.8211925, -2.6533185, -0.2583337, 1.4091915, 4.0993448, 7.608831};
      double[] b5 = new double[]{-18.1567152, -10.0939408, -6.5819139, -2.9371545, -0.6289005, 2.7270412, 6.6936799};
      double[] b8 = new double[]{-32.4910195, -19.6065943, -14.0347298, -8.3839439, -4.967973, -0.3567823, 4.5589697};
      if (lambda == 0.0) {
         if (beta == 0.1) {
            return b0[0];
         }

         if (beta == 0.5) {
            return b0[1];
         }

         if (beta == 1.0) {
            return b0[2];
         }

         if (beta == 2.0) {
            return b0[3];
         }

         if (beta == 3.0) {
            return b0[4];
         }

         if (beta == 5.0) {
            return b0[5];
         }

         if (beta == 8.0) {
            return b0[6];
         }
      }

      if (lambda == 0.5) {
         if (beta == 0.1) {
            return b05[0];
         }

         if (beta == 0.5) {
            return b05[1];
         }

         if (beta == 1.0) {
            return b05[2];
         }

         if (beta == 2.0) {
            return b05[3];
         }

         if (beta == 3.0) {
            return b05[4];
         }

         if (beta == 5.0) {
            return b05[5];
         }

         if (beta == 8.0) {
            return b05[6];
         }
      }

      if (lambda == 1.0) {
         if (beta == 0.1) {
            return b1[0];
         }

         if (beta == 0.5) {
            return b1[1];
         }

         if (beta == 1.0) {
            return b1[2];
         }

         if (beta == 2.0) {
            return b1[3];
         }

         if (beta == 3.0) {
            return b1[4];
         }

         if (beta == 5.0) {
            return b1[5];
         }

         if (beta == 8.0) {
            return b1[6];
         }
      }

      if (lambda == 2.0) {
         if (beta == 0.1) {
            return b2[0];
         }

         if (beta == 0.5) {
            return b2[1];
         }

         if (beta == 1.0) {
            return b2[2];
         }

         if (beta == 2.0) {
            return b2[3];
         }

         if (beta == 3.0) {
            return b2[4];
         }

         if (beta == 5.0) {
            return b2[5];
         }

         if (beta == 8.0) {
            return b2[6];
         }
      }

      if (lambda == 3.0) {
         if (beta == 0.1) {
            return b3[0];
         }

         if (beta == 0.5) {
            return b3[1];
         }

         if (beta == 1.0) {
            return b3[2];
         }

         if (beta == 2.0) {
            return b3[3];
         }

         if (beta == 3.0) {
            return b3[4];
         }

         if (beta == 5.0) {
            return b3[5];
         }

         if (beta == 8.0) {
            return b3[6];
         }
      }

      if (lambda == 5.0) {
         if (beta == 0.1) {
            return b5[0];
         }

         if (beta == 0.5) {
            return b5[1];
         }

         if (beta == 1.0) {
            return b5[2];
         }

         if (beta == 2.0) {
            return b5[3];
         }

         if (beta == 3.0) {
            return b5[4];
         }

         if (beta == 5.0) {
            return b5[5];
         }

         if (beta == 8.0) {
            return b5[6];
         }
      }

      if (lambda == 8.0) {
         if (beta == 0.1) {
            return b8[0];
         }

         if (beta == 0.5) {
            return b8[1];
         }

         if (beta == 1.0) {
            return b8[2];
         }

         if (beta == 2.0) {
            return b8[3];
         }

         if (beta == 3.0) {
            return b8[4];
         }

         if (beta == 5.0) {
            return b8[5];
         }

         if (beta == 8.0) {
            return b8[6];
         }
      }

      if (beta - 5.0 * lambda - 8.0 >= 0.0) {
         double my = 4.0 * lambda * lambda;
         double c = -0.9189385 + 0.5 * Math.log(beta) + beta;
         double sum = 1.0;
         double value = 1.0;
         double diff = 8.0;

         for (int i = 1; !(factorial(i) * Math.pow(8.0 * beta, i) > 1.0E250) && i <= 10; i++) {
            if (i == 1) {
               prod = my - 1.0;
            } else {
               value += diff;
               prod *= my - value;
               diff *= 2.0;
            }

            sum += prod / (factorial(i) * Math.pow(8.0 * beta, i));
         }

         return c - Math.log(sum);
      } else if (!(lambda > 0.0) || !(beta - 0.04 * lambda <= 0.0)) {
         double x = 0.0;
         if (beta < 1.57) {
            double fx = fkt2_value(lambda, beta, x) * 0.01;
            double y = 0.0;

            do {
               y += 0.1;
            } while (!(fkt2_value(lambda, beta, y) < fx));

            double step = y * 0.001;
            double x1 = step;
            double sum = 0.5 * (10.0 * step + fkt2_value(lambda, beta, step)) * step;
            double first_value = sum;

            double new_value;
            do {
               x = x1;
               x1 += step;
               new_value = 0.5 * (fkt2_value(lambda, beta, x) + fkt2_value(lambda, beta, x1)) * step;
               sum += new_value;
            } while (!(new_value / first_value < epsilon));

            return -Math.log(2.0 * sum);
         } else {
            double z2 = 1.57;
            double z1 = beta / 1.57;
            double sum = 0.0;
            double period = Math.PI / z1;
            double step = 0.1 * period;
            double border = 100.0 / ((lambda + 0.1) * (lambda + 0.1));
            int nr_per = (int)Math.ceil(border / period) + 20;
            double x1 = step;

            for (int i = 1; i <= nr_per; i++) {
               for (int j = 1; j <= 10; j++) {
                  double new_value = 0.5 * (_fkt_value(lambda, z1, z2, x) + _fkt_value(lambda, z1, z2, x1)) * step;
                  sum += new_value;
                  x = x1;
                  x1 += step;
               }
            }

            for (int j = 1; j <= 5; j++) {
               double new_value = 0.5 * (_fkt_value(lambda, z1, z2, x) + _fkt_value(lambda, z1, z2, x1)) * step;
               sum += new_value;
               x = x1;
               x1 += step;
            }

            double first_sum = sum;

            for (int var69 = 1; var69 <= 10; var69++) {
               double new_value = 0.5 * (_fkt_value(lambda, z1, z2, x) + _fkt_value(lambda, z1, z2, x1)) * step;
               sum += new_value;
               x = x1;
               x1 += step;
            }

            sum = 0.5 * (first_sum + sum);
            double erg = gamma(lambda + 0.5) * Math.pow(2.0 * z2, lambda) / (Math.sqrt(Math.PI) * Math.pow(z1, lambda)) * sum;
            return -Math.log(2.0 * erg);
         }
      } else {
         return lambda < 11.5
            ? -Math.log(gamma(lambda)) - lambda * Math.log(2.0) + lambda * Math.log(beta)
            : -(lambda + 1.0) * Math.log(2.0) - (lambda - 0.5) * Math.log(lambda) + lambda + lambda * Math.log(beta) - 0.5 * Math.log(Math.PI / 2);
      }
   }

   public static double bessi0(double x) {
      double ax;
      double ans;
      if ((ax = Math.abs(x)) < 3.75) {
         double y = x / 3.75;
         y *= y;
         ans = 1.0 + y * (3.5156229 + y * (3.0899424 + y * (1.2067492 + y * (0.2659732 + y * (0.0360768 + y * 0.0045813)))));
      } else {
         double y = 3.75 / ax;
         ans = Math.exp(ax)
            / Math.sqrt(ax)
            * (
               0.39894228
                  + y
                     * (
                        0.01328592
                           + y
                              * (0.00225319 + y * (-0.00157565 + y * (0.00916281 + y * (-0.02057706 + y * (0.02635537 + y * (-0.01647633 + y * 0.00392377))))))
                     )
            );
      }

      return ans;
   }

   public static double bessi1(double x) {
      double ax;
      double ans;
      if ((ax = Math.abs(x)) < 3.75) {
         double y = x / 3.75;
         y *= y;
         ans = ax * (0.5 + y * (0.87890594 + y * (0.51498869 + y * (0.15084934 + y * (0.02658733 + y * (0.00301532 + y * 3.2411E-4))))));
      } else {
         double y = 3.75 / ax;
         ans = 0.02282967 + y * (-0.02895312 + y * (0.01787654 - y * 0.00420059));
         ans = 0.39894228 + y * (-0.03988024 + y * (-0.00362018 + y * (0.00163801 + y * (-0.01031555 + y * ans))));
         ans *= Math.exp(ax) / Math.sqrt(ax);
      }

      return x < 0.0 ? -ans : ans;
   }

   public static long factorial(int n) {
      return Arithmetic.longFactorial(n);
   }

   private static double fkt2_value(double lambda, double beta, double x_value) {
      return cosh(lambda * x_value) * Math.exp(-beta * cosh(x_value));
   }

   private static double cosh(double x) {
      return (Math.exp(x) + Math.exp(-x)) / 2.0;
   }

   public static double gamma(double x) {
      x = logGamma(x);
      return Math.exp(x);
   }

   public static double logGamma(double x) {
      double c0 = 0.9189385332046728;
      double c1 = 0.08333333333333333;
      double c2 = -0.002777777777777778;
      double c3 = 7.936507936507937E-4;
      double c4 = -5.952380952380953E-4;
      double c5 = 8.417508417508417E-4;
      double c6 = -0.0019175269175269174;
      if (x <= 0.0) {
         return -999.0;
      } else {
         double z;
         for (z = 1.0; x < 11.0; x++) {
            z *= x;
         }

         double r = 1.0 / (x * x);
         double g = 0.08333333333333333
            + r * (-0.002777777777777778 + r * (7.936507936507937E-4 + r * (-5.952380952380953E-4 + r * (8.417508417508417E-4 + r + -0.0019175269175269174))));
         g = (x - 0.5) * Math.log(x) - x + 0.9189385332046728 + g / x;
         return z == 1.0 ? g : g - Math.log(z);
      }
   }
}
