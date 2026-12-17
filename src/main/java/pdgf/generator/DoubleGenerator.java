package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.plugin.AbstractPDGFRandom;

public class DoubleGenerator extends AbstractDecimalGenerator {
   public static final String NODE_PARSER_minD = "minD";
   public static final String NODE_PARSER_maxD = "maxD";
   private double minD;
   private double maxD;

   public DoubleGenerator() throws ConfigurationException {
      super("Generates real double values between min and max");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      double result = this.getRandomSample(this.minD, this.maxD, rng);
      this.setResult(result, currentFieldValue);
   }

   public void setMinD(double mind) {
      this.minD = mind;
   }

   public double getMind() {
      return this.minD;
   }

   public void setMaxD(double maxd) {
      this.maxD = maxd;
   }

   public double getMaxd() {
      return this.maxD;
   }

   @Override
   protected void _initStage0_configParsers() throws ConfigurationException {
      this.setDistributionRequired(false);
      this.addNodeParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "minD", "minimal oputput value of this generator", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            DoubleGenerator.this.minD = value;
         }
      });
      this.addNodeParser(new DoubleParser(-Double.MAX_VALUE, Double.MAX_VALUE, true, true, "maxD", "maximal oputput value of this generator", this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            DoubleGenerator.this.maxD = value;
         }
      });
   }
}
