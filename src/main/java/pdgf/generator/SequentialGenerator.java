package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class SequentialGenerator extends Generator {
   private boolean concatenateResults;
   private StringBuilder buffer;
   private int subGenLen;

   public SequentialGenerator() throws ConfigurationException {
      super("Runs multiple generators one after another and optionally keeps interim results.");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      this.buffer = new StringBuilder();
      this.subGenLen = this.getNumberOfSubGenerators();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      int subGenLen = this.subGenLen;
      if (this.concatenateResults) {
         StringBuilder buf = this.buffer;
         buf.setLength(0);

         for (int i = 0; i < subGenLen; i++) {
            this.runSubGenerator(i, rng, generationContext, currentFieldValue);
            Object o;
            if ((o = currentFieldValue.getValue()) != null) {
               buf.append(o.toString());
            }
         }

         currentFieldValue.setValue(buf.toString());
      } else {
         for (int ix = 0; ix < subGenLen; ix++) {
            this.runSubGenerator(ix, rng, generationContext, currentFieldValue);
         }
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(1, Integer.MAX_VALUE);
      this.addAttrParser(new BooleanParser(false, true, "concatenateResults", "Concatenate all sub-generator values as string.", this) {
         @Override
         public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
            SequentialGenerator.this.concatenateResults = value;
         }
      });
   }
}
