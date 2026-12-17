package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.LongWriteable;

public class IdGenerator extends Generator {
   private static final long DEFAULT_MIN = 0L;
   public static final String NODE_PARSER_min = "min";
   public static final String NODE_PARSER_min_desc = "start offset for ID's. Default: 0 If min = 5, generated ID's will range from [5,6,..,n] ";
   public static final String IdGenerator_desc = "Simple ID generator. ID equals GenerationContext.getID(), starting at 0. Starting point can be modified withmin parameter";
   private long min = 0L;
   private final LongWriteable value = new LongWriteable();

   public IdGenerator() throws ConfigurationException {
      super("Simple ID generator. ID equals GenerationContext.getID(), starting at 0. Starting point can be modified withmin parameter");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.min == -2147483648L) {
         this.min = 0L;
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) {
      currentFieldValue.setBothValues(this.value.setValue(this.min + gc.getID()));
   }

   public void setMin(long value) {
      this.min = value;
   }

   public long getMin() {
      return this.min;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(
         new LongParser(
            Long.MIN_VALUE,
            Long.MAX_VALUE,
            false,
            true,
            "min",
            "start offset for ID's. Default: 0 If min = 5, generated ID's will range from [5,6,..,n] ",
            this
         ) {
            @Override
            public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
               IdGenerator.this.setMin(theParsedValue);
            }
         }
      );
   }
}
