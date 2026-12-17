package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class RelativeGenerator extends Generator {
   private static final String NODE_PARSER_sourceSize = "sourceSize";
   private static final String NODE_PARSER_targetSize = "targetSize";
   private static final String NODE_PARSER_correctionFactor = "correctionFactor";
   private long sourceSize = -2147483648L;
   private long targetSize = -2147483648L;
   private double relativeFactor = 1.0;
   private double staticFactor = 1.0;
   private boolean isUpdateTable;

   public RelativeGenerator() throws ConfigurationException {
      super(
         "Generates a target value relative to the size of the source table. result= (long) Math.floor( staticFactor * relativeFactor * generatedDouble). If not explicitly specified, every factor has a default value of 1.0"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.getAttrParser("sourceSize").isExecuted() && this.getAttrParser("targetSize").isExecuted()) {
         this.relativeFactor = (double)this.targetSize / this.sourceSize;
      } else if (!this.getAttrParser("correctionFactor").isExecuted()) {
         this.error("Either sourceSize and targetSize or correctionFactor must be set");
      }

      this.isUpdateTable = this.getParentField().getParent().isIncrementalUpdate();
      if (!this.isUpdateTable) {
         this.getLastValueCache().setLastRandomUpdateID(0);
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGenerator(0, rng, gc, currentFieldValue);
      Object generatedValue = currentFieldValue.getPlainValue();
      double generatedDouble = 0.0;
      if (generatedValue instanceof Number) {
         generatedDouble = ((Number)generatedValue).doubleValue();
      } else {
         this.error("Generated value must be numeric.");
      }

      double result = this.staticFactor * this.relativeFactor * generatedDouble;
      long roundedResult = (long)Math.floor(result);
      currentFieldValue.setBothValues(roundedResult);
      this.getLastValueCache().setLastRandomID(roundedResult);
      if (this.isUpdateTable) {
         this.getLastValueCache().setLastRandomUpdateID(gc.getUpdateID());
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(1, 1);
      this.addAttrParser(new LongParser(0L, Long.MAX_VALUE, false, true, "sourceSize", "Sets the size of the source table", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            RelativeGenerator.this.sourceSize = theParsedValue;
         }
      });
      this.addAttrParser(new LongParser(0L, Long.MAX_VALUE, false, true, "targetSize", "Sets the size of the target table", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            RelativeGenerator.this.targetSize = theParsedValue;
         }
      });
      this.addAttrParser(
         new DoubleParser(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, false, true, "correctionFactor", "Sets a static correction factor", this) {
            @Override
            public void retrieveParsedValues(double theParsedValue) throws XmlException, ConfigurationException {
               RelativeGenerator.this.staticFactor = theParsedValue;
            }
         }
      );
   }
}
