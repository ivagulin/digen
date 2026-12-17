package pdgf.distribution;

import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;

public class Zeta extends Distribution {
   private static final String ATTR_PARSER_ro = "ro";
   private static final String ATTR_PARSER_pk = "pk";
   protected double ro = 1.0;
   protected double pk = 1.0;
   protected double c;
   protected double d;
   protected double ro_prev = -1.0;
   protected double pk_prev = -1.0;
   protected double maxlongint = 9.223372E18F;

   public Zeta() throws ConfigurationException {
      super(
         "Zeta distribution with parameters ro and pk. Returns a zeta distributed random number. zeta sample range is defined as [1,n] but this distribution interface requires range [0,n], so generateZeta() substracts -1 to map results to [0,n]"
      );
   }

   protected long generateZeta(double ro, double pk, AbstractPDGFRandom randomGenerator) {
      if (ro != this.ro_prev || pk != this.pk_prev) {
         this.ro_prev = ro;
         this.pk_prev = pk;
         if (ro < pk) {
            this.c = pk - 0.5;
            this.d = 0.0;
         } else {
            this.c = ro - 0.5;
            this.d = (1.0 + ro) * Math.log((1.0 + pk) / (1.0 + ro));
         }
      }

      while (true) {
         double u = randomGenerator.nextDouble();
         double v = randomGenerator.nextDouble();
         double x = (this.c + 0.5) * Math.exp(-Math.log(u) / ro) - this.c;
         if (!(x <= 0.5) && !(x >= this.maxlongint)) {
            long k = (int)(x + 0.5);
            double e = -Math.log(v);
            if (!(e < (1.0 + ro) * Math.log((k + pk) / (x + this.c)) - this.d)) {
               return k - 1L;
            }
         }
      }
   }

   public int nextInt(AbstractPDGFRandom randomGenerator) {
      return (int)this.generateZeta(this.ro, this.pk, randomGenerator);
   }

   public long nextLong(AbstractPDGFRandom randomGenerator) {
      return this.generateZeta(this.ro, this.pk, randomGenerator);
   }

   public double nextDouble(AbstractPDGFRandom randomGenerator) {
      return this.generateZeta(this.ro, this.pk, randomGenerator);
   }

   public void setState(double ro, double pk) {
      this.ro = ro;
      this.pk = pk;
   }

   @Override
   public String toString() {
      return this.getClass().getName() + "(" + this.ro + "," + this.pk + ")";
   }

   @Override
   protected double nextDoubleSample(AbstractPDGFRandom rng) {
      return this.nextDouble(rng);
   }

   @Override
   protected long nextLongSample(AbstractPDGFRandom rng) {
      return this.nextLong(rng);
   }

   @Override
   protected int nextIntSample(AbstractPDGFRandom rng) {
      return this.nextInt(rng);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "ro", "ro value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Zeta.this.ro = value;
         }
      });
      this.addAttrParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "pk", "pk value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Zeta.this.pk = value;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
