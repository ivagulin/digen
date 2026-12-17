package pdgf.distribution;

import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;

public class Exponential extends Distribution {
   private static final String ATTR_PARSER_lambda = "lambda";
   protected double lambda = 1.0;

   public Exponential() throws ConfigurationException {
      super("Exponential");
   }

   public double cdf(double x) {
      return x <= 0.0 ? 0.0 : 1.0 - Math.exp(-x * this.lambda);
   }

   public double nextDouble(AbstractPDGFRandom randomGenerator) {
      return this.nextDouble(this.lambda, randomGenerator);
   }

   public double nextDouble(double lambda, AbstractPDGFRandom randomGenerator) {
      return -Math.log(randomGenerator.nextDouble()) / lambda;
   }

   public double pdf(double x) {
      return x < 0.0 ? 0.0 : this.lambda * Math.exp(-x * this.lambda);
   }

   public void setState(double lambda) {
      this.lambda = lambda;
   }

   @Override
   public String toString() {
      return this.getClass().getName() + "(" + this.lambda + ")";
   }

   @Override
   public double nextDoubleSample(AbstractPDGFRandom rng) {
      return this.nextDouble(this.lambda, rng);
   }

   @Override
   public long nextLongSample(AbstractPDGFRandom rng) {
      return Math.round(this.nextDouble(this.lambda, rng));
   }

   @Override
   public int nextIntSample(AbstractPDGFRandom rng) {
      return (int)Math.round(this.nextDouble(this.lambda, rng));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new DoubleParser(0.0, 1.0, true, true, "lambda", "0 < p < 1", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Exponential.this.lambda = value;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
