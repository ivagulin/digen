package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.resources.file.LineAccessFile;

public class NameGenerator extends Generator {
   private Field genderField = null;
   private LineAccessFile maleDictionary;
   private LineAccessFile femaleDictionary;
   private Reference reference;

   public NameGenerator() throws ConfigurationException {
      super("First file must provide a list of Male names, second file must provide a list of female names");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.getReferenceCount() > 0) {
         this.reference = this.getReference(0);
         if (!(this.reference.getRefField().getGenerator() instanceof GenderGenerator)) {
            this.error("Generator of reference: " + this.reference.getRefField().getNodeInfo() + " must be an instance of GenderGenerator");
         }
      }

      this.maleDictionary = this.getFile(0);
      this.femaleDictionary = this.getFile(1);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      boolean isMale;
      if (this.reference == null) {
         isMale = rng.nextBoolean();
      } else {
         isMale = this.reference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc).getValue().toString().charAt(0) == 'M';
      }

      if (isMale) {
         currentFieldValue.setValue(this.maleDictionary.getLine(this.getRandomSample(0L, this.maleDictionary.getLineCount() - 1L, rng)));
      } else {
         currentFieldValue.setValue(this.femaleDictionary.getLine(this.getRandomSample(0L, this.femaleDictionary.getLineCount() - 1L, rng)));
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setDistributionRequired(false);
      this.setReferencesUsed(0, 1);
      this.setFilesRequired(2);
   }
}
