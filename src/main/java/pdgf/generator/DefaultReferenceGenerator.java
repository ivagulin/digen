package pdgf.generator;

import org.apache.log4j.Logger;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public class DefaultReferenceGenerator extends Generator {
   private static final Logger log = Logger.getLogger(DefaultReferenceGenerator.class);
   private static final boolean DEBUG = false;
   public static final String NODE_PARSER_sameChoiceAs_desc = "Requires a <"
      + ReferenceIMPL.NODE_PARSER_referencedField
      + ">  and a <"
      + ReferenceIMPL.NODE_PARSER_generatorByID
      + "> node ( in same Table) to pick the row number from. If specified this "
      + DefaultReferenceGenerator.class.getSimpleName()
      + " does not choose a random row, but it uses the same row as the "
      + DefaultReferenceGenerator.class.getSimpleName()
      + " of the specified field/generator. ";
   private static final String NODE_PARSER_updateIDOffset = "updateIDOffset";
   private static final String NODE_PARSER_updateIDOffset_desc = "Default: chose reference from SAME updateID. This may skew time dependencies as it might choose a reference to an ID yet to be created in this generation. To prevent this, use an updateIDOffset of -1 to choose reference from previous generation in referenced Table. Default offset is 0.";
   private static final String NODE_PARSER_includeDeletedIDs = "includeDeletedIDs";
   private static final String NODE_PARSER_includeDeletedIDs_desc = "when generating references to an update table, also reference already deleted IDs.";
   private static final String NODE_PARSER_useRelativeUpdateIDs = "useRelativeUpdateIDs";
   private static final String NODE_PARSER_useRelativeUpdateIDs_desc = "Use updateIDs relative to the number of updates of the parent table for reference access";
   private static final String GENERATOR_DefaultReferenceGenerator_desc = "Generates values for referencing field by following the reference and randomly (following the specified distribution) picking an ID from the value set of valid ID's from the referenced Table and recalculating its Value. Default updateIDOffset = 0. Default: chose reference from SAME updateID. This may skew time dependencies as it might chooses a reference to an ID yet to be created in this generation. To prevent this, use an updateIDOffset of -1 to choose reference from previous generation of referenced Table. ";
   private int parentFieldID;
   private int updateIDOffset = 0;
   private boolean refTableIsUpdateTable = false;
   private boolean includeDeletedIDS = false;
   private boolean useRelativeUpdateIDs = false;
   private double updateIDRatio;
   private int cache_lastUpdateID = Integer.MIN_VALUE;
   private long cache_lastID = -2147483648L;
   private Reference reference;
   private boolean sameChoiceAs;
   private Reference sameChoiceAsReference;
   private Generator.LastValueCache sameChoiceAsLVC;
   private Generator.LastValueCache localLVC;

   public DefaultReferenceGenerator() throws ConfigurationException {
      super(
         "Generates values for referencing field by following the reference and randomly (following the specified distribution) picking an ID from the value set of valid ID's from the referenced Table and recalculating its Value. Default updateIDOffset = 0. Default: chose reference from SAME updateID. This may skew time dependencies as it might chooses a reference to an ID yet to be created in this generation. To prevent this, use an updateIDOffset of -1 to choose reference from previous generation of referenced Table. "
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if ((this.reference = this.getReference(0)) == null) {
         this.error(" no reference defined for parent field! You can not use this Generator if reference is not defined.");
      }

      this.refTableIsUpdateTable = this.reference.getRefTable().isIncrementalUpdate();
      this.useDistribution = this.getDistribution() != null;
      this.parentFieldID = this.getParentField().getFieldID();
      if (this.updateIDOffset != 0 && !this.reference.getRefTable().isIncrementalUpdate()) {
         this.error(
            this.getNodeParser("useRelativeUpdateIDs").getLastNode(),
            " updateID offset feature can only be used if referenced table is an incremental update table, but table '"
               + this.reference.getRefTable().getName()
               + " is of type: "
               + this.reference.getRefTable().getTableType()
         );
      }

      if (this.sameChoiceAsReference != null) {
         if (!this.sameChoiceAsReference.isIntraTupelReference()) {
            this.error(
               this.getNodeParser("sameChoiceAs").getLastNode(),
               " reference points to an foreigen table. You must only specify fields of Table: '" + this.getParentField().getParent().getName() + "'"
            );
         }

         this.sameChoiceAs = true;
         this.sameChoiceAsReference.getReferencedGenerator().enableLastValueCache();
         this.sameChoiceAsLVC = this.sameChoiceAsReference.getReferencedGenerator().getLastValueCache();
      }

      this.localLVC = this.getLastValueCache();
      if (this.useRelativeUpdateIDs) {
         if (!this.reference.getRefTable().isIncrementalUpdate()) {
            this.error(
               this.getNodeParser("useRelativeUpdateIDs").getLastNode(),
               " relative updateID feature can only be used if referenced table is an incremental update table, but table '"
                  + this.reference.getRefTable().getName()
                  + " is of type: "
                  + this.reference.getRefTable().getTableType()
            );
         }

         if (this.getParentField().getParent().getUpdateFirstID() + this.updateIDOffset < 0) {
            log.warn(
               this.getNodeInfo()
                  + "<"
                  + "updateIDOffset"
                  + ">\n\tReferenced updateID may be to small. UpdateID is chosen with: gc.getUpdateID() + "
                  + "updateIDOffset"
                  + ". But <Table><"
                  + Table.NODE_PARSER_updateFirstID
                  + "> is: "
                  + this.getParentField().getParent().getUpdateFirstID()
                  + ". Therefore the first chosen UpdateID('s) will be < 0. You may want to choose a bigger value for <"
                  + "updateIDOffset"
                  + ">."
            );
         }

         int numberOfTargetTableUpdates = this.reference.getRefTable().getUpdateLastID() - this.updateIDOffset;
         int numberOfThisTableUpdates = this.getParentField().getParent().getUpdateLastID();
         this.updateIDRatio = (double)numberOfThisTableUpdates / numberOfTargetTableUpdates;
         int updateIDToUse = this.getRelativeUpdateID(numberOfThisTableUpdates);
         if (updateIDToUse != numberOfTargetTableUpdates) {
            log.warn(
               "WARNING! Double rounding error. Cannot reach full range of target table updateIDs \n"
                  + this.getNodeInfo()
                  + "\n==========================\nnumberOfThisTableUpdates: "
                  + numberOfThisTableUpdates
                  + "\nnumberOfTargetTableUpdates: "
                  + numberOfTargetTableUpdates
                  + "\nupdateIDRatio: "
                  + this.updateIDRatio
                  + "\nnumberOfThisTableUpdates/updateIDRatio: "
                  + updateIDToUse
                  + " <------- ERROR!"
            );
         }

         if (NumberUtils.compareDoubleWithPrecision(this.updateIDRatio, 0.0)) {
            this.error(
               "<useRelativeUpdateIDs>=true. UpdateIDs are calculated using the ratio of: UpdateIDCountThisTable/UpdateIDCountTarget table, but updateID ratio of source table '"
                  + this.getParentField().getParent().getName()
                  + "' updates="
                  + numberOfThisTableUpdates
                  + " and target table '"
                  + this.reference.getRefTable().getName()
                  + "' updates="
                  + numberOfTargetTableUpdates
                  + " is zero (or nerly zero within an error margin of compare precision): "
                  + this.updateIDRatio
            );
         }
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      long referencedIDToUse;
      int updateIDToUse;
      Update cachedUpdate;
      if (this.sameChoiceAs) {
         this.sameChoiceAsReference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc, currentFieldValue);
         referencedIDToUse = this.sameChoiceAsLVC.getLastRandomID();
         updateIDToUse = this.sameChoiceAsLVC.getLastRandomUpdateID();
         cachedUpdate = this.sameChoiceAsLVC.getLastRandomUpdate();
         if (!this.refTableIsUpdateTable) {
            updateIDToUse = 0;
         }

         this.validateSameChoiceAsChoosenIDValues(referencedIDToUse, updateIDToUse);
      } else {
         cachedUpdate = null;
         Update updateFromGC;
         if (this.refTableIsUpdateTable && (updateFromGC = gc.getUpdate()) != null) {
            updateIDToUse = this.updateIDOffset;
            if (this.useRelativeUpdateIDs) {
               updateIDToUse += this.getRelativeUpdateID(updateFromGC.getFieldUpdateID(this.parentFieldID));
            } else {
               updateIDToUse += updateFromGC.getFieldUpdateID(this.parentFieldID);
            }
         } else {
            updateIDToUse = 0;
         }

         referencedIDToUse = this.getRandomIDForReference(rng, gc, updateIDToUse);
      }

      Update usedUpdate = null;
      if (referencedIDToUse >= 0L) {
         usedUpdate = this.reference.getReferencedValue(referencedIDToUse, updateIDToUse, gc, currentFieldValue, cachedUpdate).getUpdate();
         if (usedUpdate != null) {
            updateIDToUse = usedUpdate.getUpdateID();
         }
      }

      this.localLVC.setReferenceIDs(referencedIDToUse, updateIDToUse, usedUpdate);
   }

   protected int getRelativeUpdateID(int numberOfThisTableUpdates) {
      return (int)(numberOfThisTableUpdates / this.updateIDRatio);
   }

   protected long getRandomIDForReference(AbstractPDGFRandom rng, GenerationContext gc, int updateID) throws XmlException {
      return this.includeDeletedIDS
         ? this.getRandomSample(0L, this.reference.getRefTableMaxID(updateID), rng)
         : this.reference.getRandomExistingID(rng, updateID);
   }

   protected void validateSameChoiceAsChoosenIDValues(long referencedIDToUse, int updateIDToUse) throws XmlException {
      if (updateIDToUse < 0) {
         this.error(this.assembleErrorMsg_SameChoiceAsInvalidUpdateID(updateIDToUse));
      }

      if (!this.checkReferencedID(referencedIDToUse, updateIDToUse)) {
         this.error(this.assembleErrorMSG_SameChoiceAsinvalidReferenceID(referencedIDToUse, updateIDToUse));
      }
   }

   private boolean checkReferencedID(long referencedIDToUse, int updateIDToUse) throws XmlException {
      return referencedIDToUse >= 0L && referencedIDToUse <= this.reference.getRefTableMaxID(updateIDToUse);
   }

   private String assembleErrorMsg_SameChoiceAsInvalidUpdateID(int updateIDToUse) {
      return "\n\n"
         + this.getClass().getName()
         + " detected an error in <"
         + "sameChoiceAs"
         + "> feature. Generator returned a erroneous update ID :'"
         + updateIDToUse
         + "'\nused "
         + "sameChoiceAs"
         + " Generator: "
         + StaticHelper.getXmlNodePath(this.sameChoiceAsReference.getReferencedGenerator())
         + "\nLastValueCache contents of  <"
         + "sameChoiceAs"
         + "> generator: "
         + this.sameChoiceAsLVC.toString();
   }

   private String assembleErrorMSG_SameChoiceAsinvalidReferenceID(long referencedIDToUse, int updateIDToUse) {
      return "\n"
         + this.getClass().getName()
         + " detected an error in <"
         + "sameChoiceAs"
         + "> feature. Selected generator returned an invalid ID:'"
         + referencedIDToUse
         + "'. Referenced table has only "
         + this.reference.getRefTable().getSize()
         + " ID's in selected updateID "
         + updateIDToUse
         + "\nused "
         + "sameChoiceAs"
         + " generator: "
         + StaticHelper.getXmlNodePath(this.sameChoiceAsReference.getReferencedGenerator())
         + "\nLastValueCache contents of  <"
         + "sameChoiceAs"
         + "> generator: "
         + this.sameChoiceAsLVC.toString();
   }

   public int getCache_lastUpdateID() {
      return this.cache_lastUpdateID;
   }

   public long getCache_lastID() {
      return this.cache_lastID;
   }

   public Reference getReference() {
      return this.reference;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setReferencesUsed(1, 1);
      this.setDistributionRequired(false);
      this.addNodeParser(new Generator.ReferenceNodeParser(false, true, "sameChoiceAs", NODE_PARSER_sameChoiceAs_desc, this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
            reference.setElementID("sameChoiceAs");
            DefaultReferenceGenerator.this.sameChoiceAsReference = reference;
         }
      });
      this.addNodeParser(
         new LongParser(
            -2147483648L,
            2147483647L,
            false,
            true,
            "updateIDOffset",
            "Default: chose reference from SAME updateID. This may skew time dependencies as it might choose a reference to an ID yet to be created in this generation. To prevent this, use an updateIDOffset of -1 to choose reference from previous generation in referenced Table. Default offset is 0.",
            this
         ) {
            @Override
            public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
               DefaultReferenceGenerator.this.updateIDOffset = (int)value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(false, true, "includeDeletedIDs", "when generating references to an update table, also reference already deleted IDs.", this) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               DefaultReferenceGenerator.this.includeDeletedIDS = value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false, true, "useRelativeUpdateIDs", "Use updateIDs relative to the number of updates of the parent table for reference access", this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               DefaultReferenceGenerator.this.useRelativeUpdateIDs = value;
            }
         }
      );
   }
}
