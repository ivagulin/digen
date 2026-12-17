package pdgf.distribution.cernHelper;

public class Gamma extends CernConstants {
   protected Gamma() {
   }

   public static double beta(double a, double b) throws ArithmeticException {
      double y = a + b;
      y = gamma(y);
      if (y == 0.0) {
         return 1.0;
      } else {
         if (a > b) {
            y = gamma(a) / y;
            y *= gamma(b);
         } else {
            y = gamma(b) / y;
            y *= gamma(a);
         }

         return y;
      }
   }

   public static double gamma(double x) throws ArithmeticException {
      double[] P = new double[]{
         1.6011952247675185E-4, 0.0011913514700658638, 0.010421379756176158, 0.04763678004571372, 0.20744822764843598, 0.4942148268014971, 1.0
      };
      double[] Q = new double[]{
         -2.3158187332412014E-5,
         5.396055804933034E-4,
         -0.004456419138517973,
         0.011813978522206043,
         0.035823639860549865,
         -0.23459179571824335,
         0.0714304917030273,
         1.0
      };
      double q = Math.abs(x);
      if (q > 33.0) {
         if (x < 0.0) {
            double p = Math.floor(q);
            if (p == q) {
               throw new ArithmeticException("gamma: overflow");
            } else {
               int i = (int)p;
               double z = q - p;
               if (z > 0.5) {
                  p++;
                  z = q - p;
               }

               z = q * Math.sin(Math.PI * z);
               if (z == 0.0) {
                  throw new ArithmeticException("gamma: overflow");
               } else {
                  z = Math.abs(z);
                  z = Math.PI / (z * stirlingFormula(q));
                  return -z;
               }
            }
         } else {
            return stirlingFormula(x);
         }
      } else {
         double zx = 1.0;

         while (x >= 3.0) {
            zx *= --x;
         }

         while (x < 0.0) {
            if (x == 0.0) {
               throw new ArithmeticException("gamma: singular");
            }

            if (x > -1.0E-9) {
               return zx / ((1.0 + 0.5772156649015329 * x) * x);
            }

            zx /= x;
            x++;
         }

         while (x < 2.0) {
            if (x == 0.0) {
               throw new ArithmeticException("gamma: singular");
            }

            if (x < 1.0E-9) {
               return zx / ((1.0 + 0.5772156649015329 * x) * x);
            }

            zx /= x;
            x++;
         }

         if (x != 2.0 && x != 3.0) {
            x -= 2.0;
            double p = Polynomial.polevl(x, P, 6);
            q = Polynomial.polevl(x, Q, 7);
            return zx * p / q;
         } else {
            return zx;
         }
      }
   }

   public static double incompleteBeta(double aa, double bb, double xx) throws ArithmeticException {
      if (aa <= 0.0 || bb <= 0.0) {
         throw new ArithmeticException("ibeta: Domain error!");
      } else if (!(xx <= 0.0) && !(xx >= 1.0)) {
         boolean flag = false;
         if (bb * xx <= 1.0 && xx <= 0.95) {
            return powerSeries(aa, bb, xx);
         } else {
            double w = 1.0 - xx;
            double a;
            double b;
            double x;
            double xc;
            if (xx > aa / (aa + bb)) {
               flag = true;
               a = bb;
               b = aa;
               xc = xx;
               x = w;
            } else {
               a = aa;
               b = bb;
               xc = w;
               x = xx;
            }

            if (flag && b * x <= 1.0 && x <= 0.95) {
               double t = powerSeries(a, b, x);
               if (t <= 1.110223E-16F) {
                  t = 0.9999999999999999;
               } else {
                  t = 1.0 - t;
               }

               return t;
            } else {
               double y = x * (a + b - 2.0) - (a - 1.0);
               if (y < 0.0) {
                  w = incompleteBetaFraction1(a, b, x);
               } else {
                  w = incompleteBetaFraction2(a, b, x) / xc;
               }

               y = a * Math.log(x);
               double t = b * Math.log(xc);
               if (a + b < 171.6243769563027 && Math.abs(y) < 709.782712893384 && Math.abs(t) < 709.782712893384) {
                  t = Math.pow(xc, b);
                  t *= Math.pow(x, a);
                  t /= a;
                  t *= w;
                  t *= gamma(a + b) / (gamma(a) * gamma(b));
                  if (flag) {
                     if (t <= 1.110223E-16F) {
                        t = 0.9999999999999999;
                     } else {
                        t = 1.0 - t;
                     }
                  }

                  return t;
               } else {
                  y += t + logGamma(a + b) - logGamma(a) - logGamma(b);
                  y += Math.log(w / a);
                  if (y < -745.1332191019412) {
                     t = 0.0;
                  } else {
                     t = Math.exp(y);
                  }

                  if (flag) {
                     if (t <= 1.110223E-16F) {
                        t = 0.9999999999999999;
                     } else {
                        t = 1.0 - t;
                     }
                  }

                  return t;
               }
            }
         }
      } else if (xx == 0.0) {
         return 0.0;
      } else if (xx == 1.0) {
         return 1.0;
      } else {
         throw new ArithmeticException("ibeta: Domain error!");
      }
   }

   static double incompleteBetaFraction1(double a, double b, double x) throws ArithmeticException {
      double k1 = a;
      double k2 = a + b;
      double k3 = a;
      double k4 = a + 1.0;
      double k5 = 1.0;
      double k6 = b - 1.0;
      double k7 = k4;
      double k8 = a + 2.0;
      double pkm2 = 0.0;
      double qkm2 = 1.0;
      double pkm1 = 1.0;
      double qkm1 = 1.0;
      double ans = 1.0;
      double r = 1.0;
      int n = 0;
      double thresh = 3.330669E-16F;

      do {
         double xk = -(x * k1 * k2) / (k3 * k4);
         double pk = pkm1 + pkm2 * xk;
         double qk = qkm1 + qkm2 * xk;
         xk = x * k5 * k6 / (k7 * k8);
         double var46 = pk + pkm1 * xk;
         double var49 = qk + qkm1 * xk;
         pkm2 = pk;
         pkm1 = var46;
         qkm2 = qk;
         qkm1 = var49;
         if (var49 != 0.0) {
            r = var46 / var49;
         }

         double t;
         if (r != 0.0) {
            t = Math.abs((ans - r) / r);
            ans = r;
         } else {
            t = 1.0;
         }

         if (t < thresh) {
            return ans;
         }

         k1++;
         k2++;
         k3 += 2.0;
         k4 += 2.0;
         k5++;
         k6--;
         k7 += 2.0;
         k8 += 2.0;
         if (Math.abs(var49) + Math.abs(var46) > 4.5035996E15F) {
            pkm2 = pk * 2.220446E-16F;
            pkm1 = var46 * 2.220446E-16F;
            qkm2 = qk * 2.220446E-16F;
            qkm1 = var49 * 2.220446E-16F;
         }

         if (Math.abs(var49) < 2.220446E-16F || Math.abs(var46) < 2.220446E-16F) {
            pkm2 *= 4.5035996E15F;
            pkm1 *= 4.5035996E15F;
            qkm2 *= 4.5035996E15F;
            qkm1 *= 4.5035996E15F;
         }
      } while (++n < 300);

      return ans;
   }

   static double incompleteBetaFraction2(double a, double b, double x) throws ArithmeticException {
      double k1 = a;
      double k2 = b - 1.0;
      double k3 = a;
      double k4 = a + 1.0;
      double k5 = 1.0;
      double k6 = a + b;
      double k7 = a + 1.0;
      double k8 = a + 2.0;
      double pkm2 = 0.0;
      double qkm2 = 1.0;
      double pkm1 = 1.0;
      double qkm1 = 1.0;
      double z = x / (1.0 - x);
      double ans = 1.0;
      double r = 1.0;
      int n = 0;
      double thresh = 3.330669E-16F;

      do {
         double xk = -(z * k1 * k2) / (k3 * k4);
         double pk = pkm1 + pkm2 * xk;
         double qk = qkm1 + qkm2 * xk;
         xk = z * k5 * k6 / (k7 * k8);
         double var48 = pk + pkm1 * xk;
         double var51 = qk + qkm1 * xk;
         pkm2 = pk;
         pkm1 = var48;
         qkm2 = qk;
         qkm1 = var51;
         if (var51 != 0.0) {
            r = var48 / var51;
         }

         double t;
         if (r != 0.0) {
            t = Math.abs((ans - r) / r);
            ans = r;
         } else {
            t = 1.0;
         }

         if (t < thresh) {
            return ans;
         }

         k1++;
         k2--;
         k3 += 2.0;
         k4 += 2.0;
         k5++;
         k6++;
         k7 += 2.0;
         k8 += 2.0;
         if (Math.abs(var51) + Math.abs(var48) > 4.5035996E15F) {
            pkm2 = pk * 2.220446E-16F;
            pkm1 = var48 * 2.220446E-16F;
            qkm2 = qk * 2.220446E-16F;
            qkm1 = var51 * 2.220446E-16F;
         }

         if (Math.abs(var51) < 2.220446E-16F || Math.abs(var48) < 2.220446E-16F) {
            pkm2 *= 4.5035996E15F;
            pkm1 *= 4.5035996E15F;
            qkm2 *= 4.5035996E15F;
            qkm1 *= 4.5035996E15F;
         }
      } while (++n < 300);

      return ans;
   }

   public static double incompleteGamma(double a, double x) throws ArithmeticException {
      if (x <= 0.0 || a <= 0.0) {
         return 0.0;
      } else if (x > 1.0 && x > a) {
         return 1.0 - incompleteGammaComplement(a, x);
      } else {
         double ax = a * Math.log(x) - x - logGamma(a);
         if (ax < -709.782712893384) {
            return 0.0;
         } else {
            ax = Math.exp(ax);
            double r = a;
            double c = 1.0;
            double ans = 1.0;

            do {
               r++;
               c *= x / r;
               ans += c;
            } while (c / ans > 1.110223E-16F);

            return ans * ax / a;
         }
      }
   }

   public static double incompleteGammaComplement(double a, double x) throws ArithmeticException {
      if (!(x <= 0.0) && !(a <= 0.0)) {
         if (!(x < 1.0) && !(x < a)) {
            double ax = a * Math.log(x) - x - logGamma(a);
            if (ax < -709.782712893384) {
               return 0.0;
            } else {
               ax = Math.exp(ax);
               double y = 1.0 - a;
               double z = x + y + 1.0;
               double c = 0.0;
               double pkm2 = 1.0;
               double qkm2 = x;
               double pkm1 = x + 1.0;
               double qkm1 = z * x;
               double ans = pkm1 / qkm1;

               double t;
               do {
                  c++;
                  y++;
                  z += 2.0;
                  double yc = y * c;
                  double pk = pkm1 * z - pkm2 * yc;
                  double qk = qkm1 * z - qkm2 * yc;
                  if (qk != 0.0) {
                     double r = pk / qk;
                     t = Math.abs((ans - r) / r);
                     ans = r;
                  } else {
                     t = 1.0;
                  }

                  pkm2 = pkm1;
                  pkm1 = pk;
                  qkm2 = qkm1;
                  qkm1 = qk;
                  if (Math.abs(pk) > 4.5035996E15F) {
                     pkm2 *= 2.220446E-16F;
                     pkm1 = pk * 2.220446E-16F;
                     qkm2 *= 2.220446E-16F;
                     qkm1 = qk * 2.220446E-16F;
                  }
               } while (t > 1.110223E-16F);

               return ans * ax;
            }
         } else {
            return 1.0 - incompleteGamma(a, x);
         }
      } else {
         return 1.0;
      }
   }

   public static double logGamma(double x) throws ArithmeticException {
      double[] A = new double[]{8.116141674705085E-4, -5.950619042843014E-4, 7.936503404577169E-4, -0.002777777777300997, 0.08333333333333319};
      double[] B = new double[]{-1378.2515256912086, -38801.631513463784, -331612.9927388712, -1162370.974927623, -1721737.0082083966, -853555.6642457654};
      double[] C = new double[]{-351.81570143652345, -17064.210665188115, -220528.59055385445, -1139334.4436798252, -2532523.0717758294, -2018891.4143353277};
      if (x < -34.0) {
         double q = -x;
         double w = logGamma(q);
         double p = Math.floor(q);
         if (p == q) {
            throw new ArithmeticException("lgam: Overflow");
         } else {
            double z = q - p;
            if (z > 0.5) {
               p++;
               z = p - q;
            }

            z = q * Math.sin(Math.PI * z);
            if (z == 0.0) {
               throw new ArithmeticException("lgamma: Overflow");
            } else {
               return 1.1447298858494002 - Math.log(z) - w;
            }
         }
      } else if (!(x < 13.0)) {
         if (x > 2.556348E305) {
            throw new ArithmeticException("lgamma: Overflow");
         } else {
            double q = (x - 0.5) * Math.log(x) - x + 0.9189385332046728;
            if (x > 1.0E8) {
               return q;
            } else {
               double p = 1.0 / (x * x);
               if (x >= 1000.0) {
                  q += ((7.936507936507937E-4 * p - 0.002777777777777778) * p + 0.08333333333333333) / x;
               } else {
                  q += Polynomial.polevl(p, A, 4) / x;
               }

               return q;
            }
         }
      } else {
         double zx = 1.0;

         while (x >= 3.0) {
            zx *= --x;
         }

         while (x < 2.0) {
            if (x == 0.0) {
               throw new ArithmeticException("lgamma: Overflow");
            }

            zx /= x;
            x++;
         }

         if (zx < 0.0) {
            zx = -zx;
         }

         if (x == 2.0) {
            return Math.log(zx);
         } else {
            x -= 2.0;
            double p = x * Polynomial.polevl(x, B, 5) / Polynomial.p1evl(x, C, 6);
            return Math.log(zx) + p;
         }
      }
   }

   static double powerSeries(double a, double b, double x) throws ArithmeticException {
      double ai = 1.0 / a;
      double u = (1.0 - b) * x;
      double v = u / (a + 1.0);
      double t1 = v;
      double t = u;
      double n = 2.0;
      double s = 0.0;

      for (double z = 1.110223E-16F * ai; Math.abs(v) > z; n++) {
         u = (n - b) * x / n;
         t *= u;
         v = t / (a + n);
         s += v;
      }

      s += t1;
      s += ai;
      u = a * Math.log(x);
      if (a + b < 171.6243769563027 && Math.abs(u) < 709.782712893384) {
         t = gamma(a + b) / (gamma(a) * gamma(b));
         s = s * t * Math.pow(x, a);
      } else {
         t = logGamma(a + b) - logGamma(a) - logGamma(b) + u + Math.log(s);
         if (t < -745.1332191019412) {
            s = 0.0;
         } else {
            s = Math.exp(t);
         }
      }

      return s;
   }

   static double stirlingFormula(double x) throws ArithmeticException {
      double[] STIR = new double[]{7.873113957930937E-4, -2.2954996161337813E-4, -0.0026813261780578124, 0.0034722222160545866, 0.08333333333334822};
      double MAXSTIR = 143.01608;
      double w = 1.0 / x;
      double y = Math.exp(x);
      w = 1.0 + w * Polynomial.polevl(w, STIR, 4);
      if (x > MAXSTIR) {
         double v = Math.pow(x, 0.5 * x - 0.25);
         y = v * (v / y);
      } else {
         y = Math.pow(x, x - 0.5) / y;
      }

      return 2.5066282746310007 * y * w;
   }
}
