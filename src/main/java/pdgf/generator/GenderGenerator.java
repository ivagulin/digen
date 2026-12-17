package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class GenderGenerator extends Generator {
   public GenderGenerator() throws ConfigurationException {
      super("Generates a gender flag. M for male and F for female");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      if (rng.nextBoolean()) {
         currentFieldValue.setValue("M");
      } else {
         currentFieldValue.setValue("F");
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
   }
}
