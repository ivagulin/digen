package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.DoubleParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class NullGenerator extends Generator {
   public static final String NODE_PARSER_probability = "probability";
   private static final String NODE_PARSER_sameChoiceAs_desc = "Another '"
      + NullGenerator.class.getSimpleName()
      + " within the same table to pick his choice from. If specified, this generator does not decide upon 'null' on its own, but it uses the same choice as the referenced "
      + NullGenerator.class.getSimpleName()
      + " made";
   private double probability = Double.NaN;
   protected NullGenerator.NullLastValueCache sameChoiceAsLVC;
   protected Reference sameChoiceAsReference = null;
   private boolean sameChoiceAs;
   private NullGenerator.NullLastValueCache localLastValueCache;

   public NullGenerator() throws ConfigurationException {
      super("Generates a NULL value with probability <probability>");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.sameChoiceAsReference != null) {
         if (this.sameChoiceAsReference.getReferencedGenerator() instanceof NullGenerator) {
            this.sameChoiceAs = true;
            this.sameChoiceAsReference.getReferencedGenerator().enableLastValueCache();
            this.sameChoiceAsLVC = (NullGenerator.NullLastValueCache)this.sameChoiceAsReference.getReferencedGenerator().getLastValueCache();
         } else {
            this.error(
               "sameChoiceAs reference target -> '"
                  + this.sameChoiceAsReference.getReferencedGenerator().getNodeInfo()
                  + " is not another "
                  + WeightedListGenerator.class.getName()
                  + " generator. "
            );
         }
      }

      this.localLastValueCache = (NullGenerator.NullLastValueCache)this.getLastValueCache();
      if (this.getNumberOfSubGenerators() != 1) {
         this.error("One generator needs to be defined to generate a non-null value");
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      boolean nullWasGenerated;
      if (this.sameChoiceAs) {
         this.sameChoiceAsReference.getIntraTupelReference(gc, currentFieldValue);
         nullWasGenerated = this.sameChoiceAsLVC.getGenerateNull();
      } else if (this.probability <= 0.0) {
         nullWasGenerated = false;
      } else {
         nullWasGenerated = rng.nextDouble() <= this.probability;
      }

      this.localLastValueCache.setGenerateNull(nullWasGenerated);
      if (nullWasGenerated) {
         currentFieldValue.setBothValues(null);
      } else {
         this.runSubGenerator(0, rng, gc, currentFieldValue);
      }
   }

   @Override
   public Generator.LastValueCache getNewLastValueCacheInstance() {
      return new NullGenerator.NullLastValueCache();
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addAttrParser(new DoubleParser(0.0, 1.0, true, true, "probability", "Sets the probability [0.0, 1.0] for 'NULL'", this) {
         @Override
         public void retrieveParsedValues(double theParsedValue) throws XmlException, ConfigurationException {
            NullGenerator.this.probability = theParsedValue;
         }
      });
      this.addNodeParser(new Generator.ReferenceNodeParser(false, true, "sameChoiceAs", NODE_PARSER_sameChoiceAs_desc, this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
            reference.setElementID("sameChoiceAs");
            NullGenerator.this.sameChoiceAsReference = reference;
         }
      });
   }

   protected class NullLastValueCache extends Generator.LastValueCache {
      private boolean generateNull;

      public boolean getGenerateNull() {
         return this.generateNull;
      }

      public void setGenerateNull(boolean generateNull) {
         this.generateNull = generateNull;
      }
   }
}
