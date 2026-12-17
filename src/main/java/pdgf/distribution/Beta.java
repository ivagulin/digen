package pdgf.distribution;

import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.distribution.cernHelper.Fun;
import pdgf.distribution.cernHelper.Probability;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;

public class Beta extends Distribution {
   private static final String ATTR_PARSER_alpha = "alpha";
   private static final String ATTR_PARSER_beta = "beta";
   protected double alpha = 1.0;
   protected double beta = 1.0;
   double PDF_CONST;
   double a_last = 0.0;
   double b_last = 0.0;
   double a_;
   double b_;
   double t;
   double fa;
   double fb;
   double p1;
   double p2;
   double c;
   double ml;
   double mu;
   double p_last = 0.0;
   double q_last = 0.0;
   double a;
   double b;
   double s;
   double m;
   double D;
   double Dl;
   double x1;
   double x2;
   double x4;
   double x5;
   double f1;
   double f2;
   double f4;
   double f5;
   double ll;
   double lr;
   double z2;
   double z4;
   double p3;
   double p4;

   public Beta() throws ConfigurationException {
      super("Beta distribution");
   }

   protected double b00(double a, double b, AbstractPDGFRandom randomGenerator) {
      if (a != this.a_last || b != this.b_last) {
         this.a_last = a;
         this.b_last = b;
         this.a_ = a - 1.0;
         this.b_ = b - 1.0;
         this.c = b * this.b_ / (a * this.a_);
         this.t = this.c == 1.0 ? 0.5 : (1.0 - Math.sqrt(this.c)) / (1.0 - this.c);
         this.fa = Math.exp(this.a_ * Math.log(this.t));
         this.fb = Math.exp(this.b_ * Math.log(1.0 - this.t));
         this.p1 = this.t / a;
         this.p2 = (1.0 - this.t) / b + this.p1;
      }

      double X;
      while (true) {
         double U;
         if ((U = randomGenerator.nextDouble() * this.p2) <= this.p1) {
            double Z = Math.exp(Math.log(U / this.p1) / a);
            X = this.t * Z;
            double V;
            if ((V = randomGenerator.nextDouble() * this.fb) <= 1.0 - this.b_ * X
               || V <= 1.0 + (this.fb - 1.0) * Z && Math.log(V) <= this.b_ * Math.log(1.0 - X)) {
               break;
            }
         } else {
            double Z = Math.exp(Math.log((U - this.p1) / (this.p2 - this.p1)) / b);
            X = 1.0 - (1.0 - this.t) * Z;
            double V;
            if ((V = randomGenerator.nextDouble() * this.fa) <= 1.0 - this.a_ * (1.0 - X)
               || V <= 1.0 + (this.fa - 1.0) * Z && Math.log(V) <= this.a_ * Math.log(X)) {
               break;
            }
         }
      }

      return X;
   }

   protected double b01(double a, double b, AbstractPDGFRandom randomGenerator) {
      if (a != this.a_last || b != this.b_last) {
         this.a_last = a;
         this.b_last = b;
         this.a_ = a - 1.0;
         this.b_ = b - 1.0;
         this.t = this.a_ / (a - b);
         this.fb = Math.exp((this.b_ - 1.0) * Math.log(1.0 - this.t));
         this.fa = a - (a + this.b_) * this.t;
         this.t = this.t - (this.t - (1.0 - this.fa) * (1.0 - this.t) * this.fb / b) / (1.0 - this.fa * this.fb);
         this.fa = Math.exp(this.a_ * Math.log(this.t));
         this.fb = Math.exp(this.b_ * Math.log(1.0 - this.t));
         if (this.b_ <= 1.0) {
            this.ml = (1.0 - this.fb) / this.t;
            this.mu = this.b_ * this.t;
         } else {
            this.ml = this.b_;
            this.mu = 1.0 - this.fb;
         }

         this.p1 = this.t / a;
         this.p2 = this.fb * (1.0 - this.t) / b + this.p1;
      }

      double X;
      while (true) {
         double U;
         if ((U = randomGenerator.nextDouble() * this.p2) <= this.p1) {
            double Z = Math.exp(Math.log(U / this.p1) / a);
            X = this.t * Z;
            double V;
            if ((V = randomGenerator.nextDouble()) <= 1.0 - this.ml * X || V <= 1.0 - this.mu * Z && Math.log(V) <= this.b_ * Math.log(1.0 - X)) {
               break;
            }
         } else {
            double Z = Math.exp(Math.log((U - this.p1) / (this.p2 - this.p1)) / b);
            X = 1.0 - (1.0 - this.t) * Z;
            double V;
            if ((V = randomGenerator.nextDouble() * this.fa) <= 1.0 - this.a_ * (1.0 - X)
               || V <= 1.0 + (this.fa - 1.0) * Z && Math.log(V) <= this.a_ * Math.log(X)) {
               break;
            }
         }
      }

      return X;
   }

   protected double b1prs(double p, double q, AbstractPDGFRandom randomGenerator) {
      if (p != this.p_last || q != this.q_last) {
         this.p_last = p;
         this.q_last = q;
         this.a = p - 1.0;
         this.b = q - 1.0;
         this.s = this.a + this.b;
         this.m = this.a / this.s;
         if (this.a > 1.0 || this.b > 1.0) {
            this.D = Math.sqrt(this.m * (1.0 - this.m) / (this.s - 1.0));
         }

         if (this.a <= 1.0) {
            this.x2 = this.Dl = this.m * 0.5;
            this.x1 = this.z2 = 0.0;
            this.f1 = this.ll = 0.0;
         } else {
            this.x2 = this.m - this.D;
            this.x1 = this.x2 - this.D;
            this.z2 = this.x2 * (1.0 - (1.0 - this.x2) / (this.s * this.D));
            if (!(this.x1 <= 0.0) && !((this.s - 6.0) * this.x2 - this.a + 3.0 > 0.0)) {
               this.Dl = this.D;
            } else {
               this.x1 = this.z2;
               this.x2 = (this.x1 + this.m) * 0.5;
               this.Dl = this.m - this.x2;
            }

            this.f1 = f(this.x1, this.a, this.b, this.m);
            this.ll = this.x1 * (1.0 - this.x1) / (this.s * (this.m - this.x1));
         }

         this.f2 = f(this.x2, this.a, this.b, this.m);
         if (this.b <= 1.0) {
            this.x4 = 1.0 - (this.D = (1.0 - this.m) * 0.5);
            this.x5 = this.z4 = 1.0;
            this.f5 = this.lr = 0.0;
         } else {
            this.x4 = this.m + this.D;
            this.x5 = this.x4 + this.D;
            this.z4 = this.x4 * (1.0 + (1.0 - this.x4) / (this.s * this.D));
            if (this.x5 >= 1.0 || (this.s - 6.0) * this.x4 - this.a + 3.0 < 0.0) {
               this.x5 = this.z4;
               this.x4 = (this.m + this.x5) * 0.5;
               this.D = this.x4 - this.m;
            }

            this.f5 = f(this.x5, this.a, this.b, this.m);
            this.lr = this.x5 * (1.0 - this.x5) / (this.s * (this.x5 - this.m));
         }

         this.f4 = f(this.x4, this.a, this.b, this.m);
         this.p1 = this.f2 * (this.Dl + this.Dl);
         this.p2 = this.f4 * (this.D + this.D) + this.p1;
         this.p3 = this.f1 * this.ll + this.p2;
         this.p4 = this.f5 * this.lr + this.p3;
      }

      while (true) {
         double X;
         double W;
         while (true) {
            double U;
            if ((U = randomGenerator.nextDouble() * this.p4) <= this.p1) {
               if ((W = U / this.Dl - this.f2) <= 0.0) {
                  return this.m - U / this.f2;
               }

               if (W <= this.f1) {
                  return this.x2 - W / this.f1 * this.Dl;
               }

               double V = this.Dl * (U = randomGenerator.nextDouble());
               X = this.x2 - V;
               double Y = this.x2 + V;
               if (W * (this.x2 - this.z2) <= this.f2 * (X - this.z2)) {
                  return X;
               }

               if ((V = this.f2 + this.f2 - W) < 1.0) {
                  if (V <= this.f2 + (1.0 - this.f2) * U) {
                     return Y;
                  }

                  if (V <= f(Y, this.a, this.b, this.m)) {
                     return Y;
                  }
               }
               break;
            }

            if (U <= this.p2) {
               U -= this.p1;
               if ((W = U / this.D - this.f4) <= 0.0) {
                  return this.m + U / this.f4;
               }

               if (W <= this.f5) {
                  return this.x4 + W / this.f5 * this.D;
               }

               double Vx = this.D * (U = randomGenerator.nextDouble());
               X = this.x4 + Vx;
               double Yx = this.x4 - Vx;
               if (W * (this.z4 - this.x4) <= this.f4 * (this.z4 - X)) {
                  return X;
               }

               if ((Vx = this.f4 + this.f4 - W) < 1.0) {
                  if (Vx <= this.f4 + (1.0 - this.f4) * U) {
                     return Yx;
                  }

                  if (Vx <= f(Yx, this.a, this.b, this.m)) {
                     return Yx;
                  }
               }
               break;
            }

            if (U <= this.p3) {
               double var17;
               double Yxx = Math.log(var17 = (U - this.p2) / (this.p3 - this.p2));
               if (!((X = this.x1 + this.ll * Yxx) <= 0.0)) {
                  W = randomGenerator.nextDouble() * var17;
                  if (W <= 1.0 + Yxx) {
                     return X;
                  }

                  W *= this.f1;
                  break;
               }
            } else {
               double var16;
               double Yxx = Math.log(var16 = (U - this.p3) / (this.p4 - this.p3));
               if (!((X = this.x5 - this.lr * Yxx) >= 1.0)) {
                  W = randomGenerator.nextDouble() * var16;
                  if (W <= 1.0 + Yxx) {
                     return X;
                  }

                  W *= this.f5;
                  break;
               }
            }
         }

         if (Math.log(W) <= this.a * Math.log(X / this.m) + this.b * Math.log((1.0 - X) / (1.0 - this.m))) {
            return X;
         }
      }
   }

   public double cdf(double x) {
      return Probability.beta(this.alpha, this.beta, x);
   }

   private static double f(double x, double a, double b, double m) {
      return Math.exp(a * Math.log(x / m) + b * Math.log((1.0 - x) / (1.0 - m)));
   }

   public double nextDouble(AbstractPDGFRandom randomGenerator) {
      return this.nextDouble(this.alpha, this.beta, randomGenerator);
   }

   public double nextDouble(double alpha, double beta, AbstractPDGFRandom randomGenerator) {
      if (alpha > 1.0) {
         if (beta > 1.0) {
            return this.b1prs(alpha, beta, randomGenerator);
         }

         if (beta < 1.0) {
            return 1.0 - this.b01(beta, alpha, randomGenerator);
         }

         if (beta == 1.0) {
            return Math.exp(Math.log(randomGenerator.nextDouble()) / alpha);
         }
      }

      if (alpha < 1.0) {
         if (beta > 1.0) {
            return this.b01(alpha, beta, randomGenerator);
         }

         if (beta < 1.0) {
            return this.b00(alpha, beta, randomGenerator);
         }

         if (beta == 1.0) {
            return Math.exp(Math.log(randomGenerator.nextDouble()) / alpha);
         }
      }

      if (alpha == 1.0) {
         if (beta != 1.0) {
            return 1.0 - Math.exp(Math.log(randomGenerator.nextDouble()) / beta);
         }

         if (beta == 1.0) {
            return randomGenerator.nextDouble();
         }
      }

      return 0.0;
   }

   public double pdf(double x) {
      return !(x < 0.0) && !(x > 1.0) ? Math.exp(this.PDF_CONST) * Math.pow(x, this.alpha - 1.0) * Math.pow(1.0 - x, this.beta - 1.0) : 0.0;
   }

   public void setState(double alpha, double beta) {
      this.alpha = alpha;
      this.beta = beta;
      this.PDF_CONST = Fun.logGamma(alpha + beta) - Fun.logGamma(alpha) - Fun.logGamma(beta);
   }

   @Override
   public String toString() {
      return this.getClass().getName() + "(" + this.alpha + "," + this.beta + ")";
   }

   @Override
   public double nextDoubleSample(AbstractPDGFRandom rng) {
      return this.nextDouble(this.alpha, this.beta, rng);
   }

   @Override
   public long nextLongSample(AbstractPDGFRandom rng) {
      return Math.round(this.nextDouble(this.alpha, this.beta, rng));
   }

   @Override
   public int nextIntSample(AbstractPDGFRandom rng) {
      return (int)Math.round(this.nextDouble(this.alpha, this.beta, rng));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new DoubleParser(0.0, Double.MAX_VALUE, true, true, "alpha", "alpha value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Beta.this.alpha = value;
         }
      });
      this.addAttrParser(new DoubleParser(0.0, Double.MAX_VALUE, true, true, "beta", "beta value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Beta.this.beta = value;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
