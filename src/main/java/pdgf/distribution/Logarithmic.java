package pdgf.distribution;

import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;

public class Logarithmic extends Distribution {
   private static final String ATTR_PARSER_p = "p";
   protected double my_p = 0.5;
   private double t;
   private double h;
   private double a_prev = -1.0;

   public Logarithmic() throws ConfigurationException {
      super("Logarithmic distribution");
   }

   public double nextDouble(AbstractPDGFRandom randomGenerator) {
      return this.nextDouble(this.my_p, randomGenerator);
   }

   public double nextDouble(double a, AbstractPDGFRandom randomGenerator) {
      if (a != this.a_prev) {
         this.a_prev = a;
         if (a < 0.97) {
            this.t = -a / Math.log(1.0 - a);
         } else {
            this.h = Math.log(1.0 - a);
         }
      }

      double u = randomGenerator.nextDouble();
      if (!(a < 0.97)) {
         if (u > a) {
            return 1.0;
         } else {
            u = randomGenerator.nextDouble();
            double q = 1.0 - Math.exp(u * this.h);
            if (u <= q * q) {
               int k = (int)(1.0 + Math.log(u) / Math.log(q));
               return k;
            } else {
               return u > q ? 1.0 : 2.0;
            }
         }
      } else {
         int k = 1;

         for (double p = this.t; u > p; p *= a * (k - 1.0) / k) {
            u -= p;
            k++;
         }

         return k;
      }
   }

   public void setState(double p) {
      this.my_p = p;
   }

   @Override
   public String toString() {
      return this.getClass().getName() + "(" + this.my_p + ")";
   }

   @Override
   public double nextDoubleSample(AbstractPDGFRandom rng) {
      return this.nextDouble(this.my_p, rng);
   }

   @Override
   public long nextLongSample(AbstractPDGFRandom rng) {
      return Math.round(this.nextDouble(this.my_p, rng));
   }

   @Override
   public int nextIntSample(AbstractPDGFRandom rng) {
      return (int)Math.round(this.nextDouble(this.my_p, rng));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new DoubleParser(0.0, 1.0, true, true, "p", "0 < p < 1", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Logarithmic.this.my_p = value;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
