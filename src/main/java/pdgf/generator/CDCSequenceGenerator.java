package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.LongWriteable;

public class CDCSequenceGenerator extends Generator {
   private static final String NODE_PARSER_substractHistoricalSize = "substractHistoricalSize";
   private static final String NODE_PARSER_substractHistoricalSize_desc = "Sequence will restart at 0 at updateID 1. Calculate with: generationContext.getCurRow()+ generationContext.getUpdate().getMaxRowID()- parentTableHistoricalSize";
   private final LongWriteable value = new LongWriteable();
   private long parentTableHistoricalSize;
   private boolean doSubStractHistoricalSize = false;

   public CDCSequenceGenerator() throws ConfigurationException {
      super("Calculates a continuous dense sequence number (continuing over all updates), based on the current row.");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.doSubStractHistoricalSize) {
         this.parentTableHistoricalSize = this.getParentField().getParent().getSize();
      } else {
         this.parentTableHistoricalSize = 0L;
      }

      if (!this.parentTable.isIncrementalUpdate()) {
         this.error("This Generator can only be used within an table of type update");
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) {
      if (gc.getUpdateID() <= 0) {
         currentFieldValue.setValue(this.value.setValue(gc.getCurRow() - this.parentTableHistoricalSize));
      } else {
         currentFieldValue.setValue(this.value.setValue(gc.getCurRow() + gc.getUpdate().getHighestRowIDLastUpdate() + 1L - this.parentTableHistoricalSize));
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "substractHistoricalSize",
            "Sequence will restart at 0 at updateID 1. Calculate with: generationContext.getCurRow()+ generationContext.getUpdate().getMaxRowID()- parentTableHistoricalSize",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               CDCSequenceGenerator.this.doSubStractHistoricalSize = value;
            }
         }
      );
   }
}
