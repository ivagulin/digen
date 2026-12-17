package pdgf.generator;

import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.io.generator.LongWriteable;

public class LastChoiceGenerator extends Generator {
   private static final Logger log = Logger.getLogger(LastChoiceGenerator.class);
   private Reference r;
   private Generator.LastValueCache samechoiceAsLVC;
   private MakeAChoiceLastValueCache makeAChoiceLVC;
   private boolean isMakeAChoice;
   private LongWriteable value = new LongWriteable();

   public LastChoiceGenerator() throws ConfigurationException {
      super("Outputs the last numeric choice");
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      this.r.getIntraTupelReference(gc, currentFieldValue);
      if (this.isMakeAChoice) {
         currentFieldValue.setBothValues(this.value.setValue((long)this.makeAChoiceLVC.getChoice()));
      } else {
         currentFieldValue.setBothValues(this.value.setValue(this.samechoiceAsLVC.getLastRandomID()));
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setReferencesUsed(1, 1);
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.r = this.getReference(0);
      this.samechoiceAsLVC = this.r.getLastValueCacheOfGenByID();
      this.r.getReferencedGenerator().enableLastValueCache();
      if (this.samechoiceAsLVC instanceof MakeAChoiceLastValueCache) {
         this.makeAChoiceLVC = (MakeAChoiceLastValueCache)this.samechoiceAsLVC;
         this.isMakeAChoice = true;
      } else {
         this.isMakeAChoice = false;
      }

      if (!this.r.isIntraTupelReference()) {
         this.error("Invalid Reference. Only intra tuple references (other column in same table and row) are allowed.: " + this.r);
      }

      if (Constants.DEBUG) {
         log.debug(this.getNodeInfo() + " lvc: " + this.samechoiceAsLVC.getClass().getName() + " ref: " + this.r.getReferencedGenerator().getNodeInfo());
      }
   }
}
