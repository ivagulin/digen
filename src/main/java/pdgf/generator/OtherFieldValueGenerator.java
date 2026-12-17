package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class OtherFieldValueGenerator extends Generator {
   public final String NODE_PARSER_field = "otherField";
   private String field = null;
   private Generator.LastValueCache fieldObjectGenCache;
   private Generator.LastValueCache localGenCache;
   private Reference reference;

   public OtherFieldValueGenerator() throws ConfigurationException {
      super("Writes out the field value generated in another field in the same table");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      this.reference = this.getReference(0);
      this.fieldObjectGenCache = this.reference.getRefField().getGenerator().getLastValueCache();
      this.localGenCache = this.getLastValueCache();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) {
      this.reference.getIntraTupelReference(gc, currentFieldValue);
      this.localGenCache.setReferenceIDs(this.fieldObjectGenCache);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setReferencesUsed(1, 1);
   }
}
