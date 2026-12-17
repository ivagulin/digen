package pdgf.distribution;

import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.core.parser.LongParser;
import pdgf.distribution.cernHelper.Arithmetic;
import pdgf.distribution.cernHelper.Probability;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;

public class Binomial extends Distribution {
   private static final String ATTR_PARSER_p = "p";
   private static final String ATTR_PARSER_n = "n";
   protected int n = 1;
   protected double p = 0.1;
   private int n_last = -1;
   private int n_prev = -1;
   private double par;
   private double np;
   private double p0;
   private double q;
   private double p_last = -1.0;
   private double p_prev = -1.0;
   private int b;
   private int m;
   private int nm;
   private double pq;
   private double rc;
   private double ss;
   private double xm;
   private double xl;
   private double xr;
   private double ll;
   private double lr;
   private double c;
   private double p1;
   private double p2;
   private double p3;
   private double p4;
   private double ch;
   private double log_p;
   private double log_q;
   private double log_n;

   public Binomial() throws ConfigurationException {
      super("Binomial");
   }

   public double cdf(int k) {
      return Probability.binomial(k, this.n, this.p);
   }

   private double cdfSlow(int k) {
      if (k < 0) {
         throw new IllegalArgumentException();
      } else {
         double sum = 0.0;

         for (int r = 0; r <= k; r++) {
            sum += this.pdf(r);
         }

         return sum;
      }
   }

   protected int generateBinomial(int n, double p, AbstractPDGFRandom randomGenerator) {
      double C1_3 = 0.3333333333333333;
      double C5_8 = 0.625;
      double C1_6 = 0.16666666666666666;
      int DMAX_KM = 20;
      if (n != this.n_last || p != this.p_last) {
         this.n_last = n;
         this.p_last = p;
         this.par = Math.min(p, 1.0 - p);
         this.q = 1.0 - this.par;
         this.np = n * this.par;
         if (this.np <= 0.0) {
            return -1;
         }

         double rm = this.np + this.par;
         this.m = (int)rm;
         if (this.np < 10.0) {
            this.p0 = Math.exp(n * Math.log(this.q));
            int bh = (int)(this.np + 10.0 * Math.sqrt(this.np * this.q));
            this.b = Math.min(n, bh);
         } else {
            this.rc = (n + 1.0) * (this.pq = this.par / this.q);
            this.ss = this.np * this.q;
            int i = (int)(2.195 * Math.sqrt(this.ss) - 4.6 * this.q);
            this.xm = this.m + 0.5;
            this.xl = this.m - i;
            this.xr = this.m + i + 1L;
            double f = (rm - this.xl) / (rm - this.xl * this.par);
            this.ll = f * (1.0 + 0.5 * f);
            f = (this.xr - rm) / (this.xr * this.q);
            this.lr = f * (1.0 + 0.5 * f);
            this.c = 0.134 + 20.5 / (15.3 + this.m);
            this.p1 = i + 0.5;
            this.p2 = this.p1 * (1.0 + this.c + this.c);
            this.p3 = this.p2 + this.c / this.ll;
            this.p4 = this.p3 + this.c / this.lr;
         }
      }

      if (this.np < 10.0) {
         int K = 0;
         double pk = this.p0;
         double U = randomGenerator.nextDouble();

         while (U > pk) {
            if (++K > this.b) {
               U = randomGenerator.nextDouble();
               K = 0;
               pk = this.p0;
            } else {
               U -= pk;
               pk = (n - K + 1) * this.par * pk / (K * this.q);
            }
         }

         return p > 0.5 ? n - K : K;
      } else {
         int K;
         while (true) {
            double V;
            while (true) {
               V = randomGenerator.nextDouble();
               double U;
               if ((U = randomGenerator.nextDouble() * this.p4) <= this.p1) {
                  K = (int)(this.xm - U + this.p1 * V);
                  return p > 0.5 ? n - K : K;
               }

               if (U <= this.p2) {
                  double X = this.xl + (U - this.p1) / this.c;
                  if (!((V = V * this.c + 1.0 - Math.abs(this.xm - X) / this.p1) >= 1.0)) {
                     K = (int)X;
                     break;
                  }
               } else if (U <= this.p3) {
                  double X;
                  if (!((X = this.xl + Math.log(V) / this.ll) < 0.0)) {
                     K = (int)X;
                     V *= (U - this.p2) * this.ll;
                     break;
                  }
               } else if ((K = (int)(this.xr - Math.log(V) / this.lr)) <= n) {
                  V *= (U - this.p3) * this.lr;
                  break;
               }
            }

            int Km;
            if ((Km = Math.abs(K - this.m)) > 20 && !(Km + Km + 2L >= this.ss)) {
               V = Math.log(V);
               double T = -Km * Km / (this.ss + this.ss);
               double E = Km / this.ss * ((Km * (Km * 0.3333333333333333 + 0.625) + 0.16666666666666666) / this.ss + 0.5);
               if (V <= T - E) {
                  break;
               }

               if (V <= T + E) {
                  if (n != this.n_prev || this.par != this.p_prev) {
                     this.n_prev = n;
                     this.p_prev = this.par;
                     this.nm = n - this.m + 1;
                     this.ch = this.xm * Math.log((this.m + 1.0) / (this.pq * this.nm))
                        + Arithmetic.stirlingCorrection(this.m + 1)
                        + Arithmetic.stirlingCorrection(this.nm);
                  }

                  int nK = n - K + 1;
                  if (V
                     <= this.ch
                        + (n + 1.0) * Math.log((double)this.nm / nK)
                        + (K + 0.5) * Math.log(nK * this.pq / (K + 1.0))
                        - Arithmetic.stirlingCorrection(K + 1)
                        - Arithmetic.stirlingCorrection(nK)) {
                     break;
                  }
               }
            } else {
               double f = 1.0;
               if (this.m < K) {
                  int i = this.m;

                  while (i < K) {
                     if ((f *= this.rc / ++i - this.pq) < V) {
                        break;
                     }
                  }
               } else {
                  int i = K;

                  while (i < this.m) {
                     if ((V *= this.rc / ++i - this.pq) > f) {
                        break;
                     }
                  }
               }

               if (V <= f) {
                  break;
               }
            }
         }

         return p > 0.5 ? n - K : K;
      }
   }

   public int nextInt(AbstractPDGFRandom randomGenerator) {
      return this.generateBinomial(this.n, this.p, randomGenerator);
   }

   public int nextInt(int n, double p, AbstractPDGFRandom randomGenerator) {
      if (n * Math.min(p, 1.0 - p) <= 0.0) {
         throw new IllegalArgumentException();
      } else {
         return this.generateBinomial(n, p, randomGenerator);
      }
   }

   public double pdf(int k) {
      if (k < 0) {
         throw new IllegalArgumentException();
      } else {
         int r = this.n - k;
         return Math.exp(this.log_n - Arithmetic.logFactorial(k) - Arithmetic.logFactorial(r) + this.log_p * k + this.log_q * r);
      }
   }

   public void setNandP(int n, double p) {
      if (n * Math.min(p, 1.0 - p) <= 0.0) {
         throw new IllegalArgumentException();
      } else {
         this.n = n;
         this.p = p;
         this.log_p = Math.log(p);
         this.log_q = Math.log(1.0 - p);
         this.log_n = Arithmetic.logFactorial(n);
      }
   }

   @Override
   public String toString() {
      return this.getClass().getName() + "(" + this.n + "," + this.p + ")";
   }

   @Override
   public double nextDoubleSample(AbstractPDGFRandom rng) {
      return this.generateBinomial(this.n, this.p, rng);
   }

   @Override
   public long nextLongSample(AbstractPDGFRandom rng) {
      return this.generateBinomial(this.n, this.p, rng);
   }

   @Override
   public int nextIntSample(AbstractPDGFRandom rng) {
      return this.generateBinomial(this.n, this.p, rng);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new LongParser(-2147483648L, 2147483647L, true, true, "n", "n value", this) {
         @Override
         public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
            Binomial.this.n = (int)value;
         }
      });
      this.addAttrParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "p", "p value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Binomial.this.p = value;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
