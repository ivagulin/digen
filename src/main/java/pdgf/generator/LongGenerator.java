package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.LongWriteable;

public class LongGenerator extends Generator {
   public static final String NODE_PARSER_min = "min";
   public static final String NODE_PARSER_min_desc = "minimum value to generate (inclusive)";
   public static final String NODE_PARSER_max = "max";
   public static final String NODE_PARSER_max_desc = "maximum value to generate (inclusive)";
   public static final String GENERATOR_LongGenerator_DESC = "Generates an 64Bit Integer value within the range [min, max] Distribution of values as specified in parameter distribution";
   private long min = 0L;
   private long max = 0L;
   private final LongWriteable value = new LongWriteable();

   public LongGenerator() throws ConfigurationException {
      super("Generates an 64Bit Integer value within the range [min, max] Distribution of values as specified in parameter distribution");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      currentFieldValue.setBothValues(this.value.setValue(this.getRandomSample(this.min, this.max, rng)));
   }

   public void setMin(long value) {
      this.min = value;
   }

   public long getMin() {
      return this.min;
   }

   public void setMax(long value) {
      this.max = value;
   }

   public long getMax() {
      return this.max;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new LongParser(Long.MIN_VALUE, Long.MAX_VALUE, true, true, "min", "minimum value to generate (inclusive)", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            LongGenerator.this.setMin(theParsedValue);
         }
      });
      this.addNodeParser(new LongParser(Long.MIN_VALUE, Long.MAX_VALUE, true, true, "max", "maximum value to generate (inclusive)", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            LongGenerator.this.setMax(theParsedValue);
         }
      });
      this.setDistributionRequired(false);
   }
}
