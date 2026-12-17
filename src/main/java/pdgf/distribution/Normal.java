package pdgf.distribution;

import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.distribution.cernHelper.Probability;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;
import pdgf.util.random.PdgfDefaultRandom;

public class Normal extends Distribution {
   private static final String ATTR_PARSER_standardDeviation = "sd";
   private static final String ATTR_PARSER_mean = "mean";
   protected double mean = 1.0;
   protected double variance;
   protected double standardDeviation = 1.0;
   protected double SQRT_INV;

   public Normal() throws ConfigurationException {
      super("Normal distribtuion");
   }

   public double cdf(double x) {
      return Probability.normal(this.mean, this.variance, x);
   }

   public double nextDouble(AbstractPDGFRandom randomGenerator) {
      return this.nextDouble(this.mean, this.standardDeviation, randomGenerator);
   }

   public double nextDouble(double mean, double standardDeviation, AbstractPDGFRandom randomGenerator) {
      double y;
      double r;
      do {
         double x = 2.0 * randomGenerator.nextDouble() - 1.0;
         y = 2.0 * randomGenerator.nextDouble() - 1.0;
         r = x * x + y * y;
      } while (r >= 1.0);

      double z = Math.sqrt(-2.0 * Math.log(r) / r);
      return mean + standardDeviation * y * z;
   }

   public double pdf(double x) {
      double diff = x - this.mean;
      return this.SQRT_INV * Math.exp(-(diff * diff) / (2.0 * this.variance));
   }

   @Override
   public String toString() {
      return this.getClass().getName() + "(" + this.mean + "," + this.standardDeviation + ")";
   }

   public static void main(String[] args) throws ConfigurationException {
      AbstractPDGFRandom r = new PdgfDefaultRandom(123452345L);
      Normal n = new Normal();
      int[] result = new int[5];

      for (int i = 0; i < 300000000; i++) {
         int idx = (int)n.nextDouble(4.0, 1.0, r);
         if (idx >= 0) {
            result = grow(result, idx);
            result[idx]++;
         }
      }

      int count = 0;

      for (int res : result) {
         System.out.println(count++ + ": " + res);
      }
   }

   static int[] grow(int[] src, int size) {
      if (size >= src.length) {
         int[] dest = new int[size + 1];
         System.arraycopy(src, 0, dest, 0, src.length);
         return dest;
      } else {
         return src;
      }
   }

   @Override
   public double nextDoubleSample(AbstractPDGFRandom rng) {
      return this.nextDouble(this.mean, this.standardDeviation, rng);
   }

   @Override
   public long nextLongSample(AbstractPDGFRandom rng) {
      return Math.round(this.nextDouble(this.mean, this.standardDeviation, rng));
   }

   @Override
   public int nextIntSample(AbstractPDGFRandom rng) {
      return (int)Math.round(this.nextDouble(this.mean, this.standardDeviation, rng));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "mean", "median value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Normal.this.mean = value;
         }
      });
      this.addAttrParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "sd", "standard deviation value", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Normal.this.standardDeviation = value;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.SQRT_INV = 1.0 / Math.sqrt((Math.PI * 2) * this.variance);
   }
}
