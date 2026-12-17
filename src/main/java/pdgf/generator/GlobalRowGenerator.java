package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.LongWriteable;

public class GlobalRowGenerator extends Generator {
   private LongWriteable lw = new LongWriteable();

   public GlobalRowGenerator() throws ConfigurationException {
      super("This generator generates the global row over all updates.");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) {
      if (gc.getUpdateID() <= 0) {
         currentFieldValue.setBothValues(this.lw.setValue(gc.getCurRow()));
      } else {
         currentFieldValue.setBothValues(this.lw.setValue(gc.getCurRow() + gc.getUpdate().getHighestRowIDLastUpdate() + 1L));
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
   }
}
