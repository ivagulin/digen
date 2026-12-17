package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class ActionDeleteIsAlsoUpdateGenerator extends Generator {
   public ActionDeleteIsAlsoUpdateGenerator() throws ConfigurationException {
      super(
         "Transforms a 'delete' action into a 'change' action. In Action=='delete': instead of retrieving the last state of a field, re-seed the RandomNumberGenerator and run the specified subgenerator. Because of the re-seed the subgenerator will calculate a new (updated) value."
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws CycleException, Exception {
      if (generationContext.getUpdate().getAction() == UpdateBlackBox.ACTION.ACTION_DELETE) {
         rng.setSeed(rng.nextLong());
      }

      this.runSubGenerator(0, rng, generationContext, currentFieldValue);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(1, 1);
   }
}
