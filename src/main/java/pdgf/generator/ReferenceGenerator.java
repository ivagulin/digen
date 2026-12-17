package pdgf.generator;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.seeding.SeedingScope;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dataGenerator.seeding.SeedingStrategyField;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.math.BijectivePermutation;

public class ReferenceGenerator extends Generator {
   private static final Logger log = Logger.getLogger(ReferenceGenerator.class);
   private static final boolean DEBUG = false;
   public static final String MODE_INTRA_TUPEL = "IntraTupelReference";
   public static final String NODE_PARSER_TimeFrameMode = "from";
   public static final String NODE_PARSER_referenceMode = "choose";
   public static final String NODE_PARSER_updateIDOffset = "updateIDOffset";
   public static final String NODE_PARSER_updateIDOffset_desc = " Offset for UpdateID this this Generator is going to use. e.g. If fixed time frame mode is used: refUpdateID = offset + gc.updateID. (Default offset is 0)";
   public static final String NODE_PARSER_updateIDMAX = "updateIDMAX";
   public static final String NODE_PARSER_updateIDMAX_desc = " Maximal chosen updateID this Generator is going to use  relatively to the current UpdateID in GenerationContext.getUpdateID() (or Default max is 'last updateID in table'";
   public static final String NODE_PARSER_includeDeletedIDs = "includeDeletedIDs";
   public static final String NODE_PARSER_includeDeletedIDs_desc = "when generating references to an update table, also include already deleted IDs.";
   public static final String NODE_PARSER_sameChoiceAs_desc = "Requires a <"
      + ReferenceIMPL.NODE_PARSER_referencedField
      + ">  and a <"
      + ReferenceIMPL.NODE_PARSER_generatorByID
      + "> node ( in same Table) to pick the row number from. If specified this "
      + ReferenceGenerator.class.getSimpleName()
      + " does not choose a random row, but it uses the same row as the "
      + ReferenceGenerator.class.getSimpleName()
      + " of the specified field/generator. ";
   public final HashMap<String, Object> cloneStore = new HashMap<>();
   private ReferenceIMPL sameChoiceAsReference = null;
   private Reference reference = null;
   private int updateIDOffset = 0;
   private int updateIDLast = Integer.MIN_VALUE;
   private boolean refTableIsUpdateTable = false;
   private boolean useDistribution;
   private boolean includeDeletedIDS = false;
   private ReferenceGenerator.ReferenceMode selectedReferenceMode;
   private ReferenceGenerator.TimeFrameMode selectedTimeFrameMode;
   ReferenceGenerator.ReferenceResult cachedResult = new ReferenceGenerator.ReferenceResult();
   private static final HashMap<String, Class<ReferenceGenerator.TimeFrameMode>> timeFrameModes = fetchAllowedValues(ReferenceGenerator.TimeFrameMode.class);
   private static final HashMap<String, Class<ReferenceGenerator.ReferenceMode>> referenceModes = fetchAllowedValues(ReferenceGenerator.ReferenceMode.class);

   public ReferenceGenerator() throws ConfigurationException {
      super(
         "Generates values for referencing field by following the reference and randomly (following the specified distribution) picking a row from the value set (rows) of the referenced Table and recalculating its Value. Default updateIDOffset = 0"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if ((this.reference = this.getReference(0)) == null) {
         this.error(" no reference defined for parent field! You can not use this Generator if reference is not defined.");
      }

      this.setRefTableIsUpdateTable(this.reference.getRefTable().isIncrementalUpdate());
      this.useDistribution = this.getDistribution() != null;
      if (this.getUpdateIDOffset() != 0 && !this.reference.getRefTable().isIncrementalUpdate()) {
         this.error(
            this.getNodeParser("updateIDOffset").getLastNode(),
            " updateID offset feature can only be used if referenced table is an incremental update table, but table '"
               + this.reference.getRefTable().getName()
               + " is of type: "
               + this.reference.getRefTable().getTableType()
         );
      }

      if (this.getReferenceTableLastUpdateID() == Integer.MIN_VALUE) {
         this.setReferenceTableLastUpdateID(this.reference.getRefTable().getUpdateLastID());
      }

      if (this.selectedTimeFrameMode != null) {
         this.selectedTimeFrameMode.initialize(this);
      }

      this.selectedReferenceMode.initialize(this, this.selectedTimeFrameMode, this.reference);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      ReferenceGenerator.ReferenceResult referenceResult = this.cachedResult;
      this.selectedReferenceMode.chooseIDs(rng, gc, currentFieldValue, referenceResult);
      long referencedIDToUse = referenceResult.id;
      int updateIDToUse = referenceResult.updateID;
      Update usedUpdate = null;
      if (referenceResult.isValidReference()) {
         usedUpdate = this.reference.getReferencedValue(referencedIDToUse, updateIDToUse, gc, currentFieldValue, referenceResult.update).getUpdate();
         if (usedUpdate != null) {
            updateIDToUse = usedUpdate.getUpdateID();
         }
      } else if (!this.runSubGeneratorIfPresent(0, rng, gc, currentFieldValue)) {
         this.illegalRefError(referenceResult);
      }

      this.getLastValueCache().setReferenceIDs(referencedIDToUse, updateIDToUse, usedUpdate);
   }

   private void addDebugInfo(FieldValueDTO currentFieldValue, long referencedIDToUse, int updateIDToUse) {
      Update u = this.reference.getRefField().getGenerator().getLastValueCache().getUpdate();
      currentFieldValue.value = "(refID:"
         + referencedIDToUse
         + " upID:"
         + updateIDToUse
         + " refUpdate_uId:"
         + (u != null ? this.reference.getRefField().getGenerator().getLastValueCache().getUpdate().getUpdateID() : "")
         + u
         + ")"
         + currentFieldValue;
   }

   public ReferenceGenerator.ReferenceMode getReferenceMode() {
      return this.selectedReferenceMode;
   }

   public ReferenceGenerator.TimeFrameMode getTimeFrameMode() {
      return this.selectedTimeFrameMode;
   }

   @Override
   public String getNodeInfo() {
      return super.getNodeInfo()
         + (this.getReference() == null ? "NULL" : "->" + this.getReference().getRefTableName() + ":" + this.getReference().getRefFieldName());
   }

   public void illegalRefError(ReferenceGenerator.ReferenceResult referenceResult) throws XmlException {
      this.error(
         "Illegal Reference! Illegal references can occur for multiple reasons e.g. in 'Unique mode' the space of available ID from the reference table is not big enought to prevent repetition. There was no SubGenerator specified. You can define a SubGenerator node to prevent this exception from showing. The SubGenerator will be executed in case of an Illegal References.\n"
            + referenceResult
      );
   }

   public Reference getReference() {
      return this.reference;
   }

   public boolean isUseDistribution() {
      return this.useDistribution;
   }

   public boolean isIncludeDeletedIDS() {
      return this.includeDeletedIDS;
   }

   private static <T extends ReferenceGenerator.Mode> HashMap<String, Class<T>> fetchAllowedValues(Class<T> superclass) {
      List<Class> list = Controller.getInstance().getPlugins(superclass);
      HashMap<String, Class<T>> allowed = new HashMap<>();

      for (Class<T> clazz : list) {
         try {
            T choosenMode = (T)clazz.newInstance();
            allowed.put(choosenMode.getName(), clazz);
         } catch (InstantiationException var6) {
            var6.printStackTrace();
         } catch (IllegalAccessException var7) {
            var7.printStackTrace();
         } catch (IllegalArgumentException var8) {
            var8.printStackTrace();
         } catch (SecurityException var9) {
            var9.printStackTrace();
         }
      }

      return allowed;
   }

   public int getUpdateIDOffset() {
      return this.updateIDOffset;
   }

   public void setUpdateIDOffset(int updateIDOffset) {
      this.updateIDOffset = updateIDOffset;
   }

   public int getReferenceTableLastUpdateID() {
      return this.updateIDLast;
   }

   public void setReferenceTableLastUpdateID(int updateIDMAx) {
      this.updateIDLast = updateIDMAx;
   }

   public boolean isRefTableIsUpdateTable() {
      return this.refTableIsUpdateTable;
   }

   public void setRefTableIsUpdateTable(boolean refTableIsUpdateTable) {
      this.refTableIsUpdateTable = refTableIsUpdateTable;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setReferencesUsed(1, 1);
      this.setSubGeneratorsUsed(0, 1);
      this.setDistributionRequired(false);
      this.addAttrParser(new ReferenceGenerator.ReferenceModeParser(true, true, this));
      this.addAttrParser(new ReferenceGenerator.TimeFrameModeParser(true, true, this));
      this.addNodeParser(new Generator.ReferenceNodeParser(false, true, "sameChoiceAs", NODE_PARSER_sameChoiceAs_desc, this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) {
            ReferenceGenerator.this.sameChoiceAsReference = reference;
            ReferenceGenerator.this.sameChoiceAsReference.setElementID("sameChoiceAs");
         }
      });
      this.addAttrParser(
         new LongParser(
            -2147483648L,
            2147483647L,
            false,
            true,
            "updateIDOffset",
            " Offset for UpdateID this this Generator is going to use. e.g. If fixed time frame mode is used: refUpdateID = offset + gc.updateID. (Default offset is 0)",
            this
         ) {
            @Override
            public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
               ReferenceGenerator.this.setUpdateIDOffset((int)value);
            }
         }
      );
      this.addAttrParser(
         new LongParser(
            -2147483648L,
            2147483647L,
            false,
            true,
            "updateIDMAX",
            " Maximal chosen updateID this Generator is going to use  relatively to the current UpdateID in GenerationContext.getUpdateID() (or Default max is 'last updateID in table'",
            this
         ) {
            @Override
            public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
               ReferenceGenerator.this.setReferenceTableLastUpdateID((int)value);
            }
         }
      );
      this.addAttrParser(
         new BooleanParser(false, true, "includeDeletedIDs", "when generating references to an update table, also include already deleted IDs.", this) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               ReferenceGenerator.this.includeDeletedIDS = value;
            }
         }
      );
   }

   private static class AtActionNewTimeFrameMode extends ReferenceGenerator.TimeFrameMode {
      private UpdateBlackBox ubb;

      public AtActionNewTimeFrameMode() {
         super("atInsert");
      }

      @Override
      public void initialize(ReferenceGenerator parent) throws XmlException {
         if (!parent.getReference().isIntraTupelReference()) {
            parent.error("Mode from='" + this.getName() + "' only available in " + "choose" + "='" + new ReferenceGenerator.IntraTupelMode().getName() + "' ");
         }

         Table t = parent.getReference().getRefTable();
         if (!t.isIncrementalUpdate()) {
            parent.error("Mode from='" + this.getName() + "' only available for incremental update tables ");
         }

         this.ubb = t.getUpdateBlackBox();
      }

      @Override
      public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto) throws XmlException {
         return this.ubb.getNewInWhichUpdateID(gc.getID());
      }
   }

   private static class DirectRowMappingMode extends ReferenceGenerator.ReferenceMode {
      private Table refTable;
      private boolean isUpdateTable;
      private int cachedUpdateID = Integer.MIN_VALUE;
      private long[] cached_IDinRow;

      public DirectRowMappingMode() {
         super("directRowMapping");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         int updateIDToUse = this.chooseUpdateID(r, gc, dto);
         result.setResult(this.selectIDForReference(r, gc, updateIDToUse), updateIDToUse);
      }

      protected long selectIDForReference(AbstractPDGFRandom rng, GenerationContext gc, int updateID) throws XmlException {
         if (this.isUpdateTable) {
            if (updateID != this.cachedUpdateID) {
               this.cachedUpdateID = updateID;
               this.cached_IDinRow = this.refTable.getUpdateBlackBox().getIDsPerRow(updateID);
            }

            return this.cached_IDinRow[(int)(gc.getCurRow() % this.cached_IDinRow.length)];
         } else {
            return gc.getCurRow() % this.refTable.getSize();
         }
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
         this.refTable = parent.reference.getRefTable();
         this.isUpdateTable = this.refTable.isIncrementalUpdate();
      }
   }

   private static class FixedTimeFrameMode extends ReferenceGenerator.TimeFrameMode {
      private int fixedUpdateID;

      public FixedTimeFrameMode() {
         super("fixedTimeFrame");
      }

      @Override
      public void initialize(ReferenceGenerator parent) throws XmlException {
         this.fixedUpdateID = parent.getUpdateIDOffset();
         if (this.fixedUpdateID > parent.reference.getRefTable().getUpdateLastID()) {
            parent.error(
               "FixedTimeFrameMode: fixedTimeframe(updateIDOffset)="
                  + this.fixedUpdateID
                  + " 'exceeds available updatesID's in referenced table: '"
                  + parent.reference.getRefTable().getName()
                  + "'. last validID:"
                  + parent.reference.getRefTable().getUpdateLastID()
            );
         }
      }

      @Override
      public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto) throws XmlException {
         return this.fixedUpdateID;
      }
   }

   private static class HistoricalTimeFrameMode extends ReferenceGenerator.TimeFrameMode {
      public HistoricalTimeFrameMode() {
         super("historical");
      }

      @Override
      public void initialize(ReferenceGenerator parent) throws XmlException {
      }

      @Override
      public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto) throws XmlException {
         return 0;
      }
   }

   private static class IntraTupelMode extends ReferenceGenerator.ReferenceMode {
      public IntraTupelMode() {
         super("intraTupel");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         result.setResult(gc.getID(), this.chooseUpdateID(r, gc, dto));
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
         if (!parent.getReference().isIntraTupelReference()) {
            parent.error(
               parent.getNodeParser(Generator.NODE_PARSER_reference).getLastNode(),
               " reference points to an foreign table. Only intra tuple references are allowed in mode: IntraTupelReference"
            );
         }
      }
   }

   private abstract static class Mode {
      private String name;

      public Mode(String name) {
         this.name = name;
      }

      public final String getName() {
         return this.name;
      }
   }

   private static class RandomMode extends ReferenceGenerator.ReferenceMode {
      public RandomMode() {
         super("random");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         int updateIDToUse = this.chooseUpdateID(r, gc, dto);
         result.setResult(this.getRandomIDForReference(r, gc, updateIDToUse), updateIDToUse);
      }

      protected long getRandomIDForReference(AbstractPDGFRandom rng, GenerationContext gc, int updateID) throws XmlException {
         if (this.getParentReferenceGenerator().includeDeletedIDS) {
            long idsPrimTable = this.reference.getRefTableMaxID(updateID);
            return this.getParentReferenceGenerator().getRandomSample(0L, idsPrimTable, rng);
         } else {
            return this.reference.getRandomExistingID(rng, updateID);
         }
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
      }
   }

   private abstract static class ReferenceMode extends ReferenceGenerator.Mode {
      protected String name;
      protected ReferenceGenerator.TimeFrameMode tfm;
      protected ReferenceGenerator parentReferenceGenerator;
      protected Reference reference;

      public ReferenceMode(String name) {
         super(name);
      }

      public void configure(ReferenceGenerator parent) {
      }

      public void initialize(ReferenceGenerator parent, ReferenceGenerator.TimeFrameMode tfm, Reference r) throws XmlException {
         this.tfm = tfm;
         this.parentReferenceGenerator = parent;
         this.reference = r;
         this.init(parent);
      }

      public ReferenceGenerator getParentReferenceGenerator() {
         return this.parentReferenceGenerator;
      }

      public Reference getReference() {
         return this.reference;
      }

      public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto) throws Exception {
         return this.tfm.chooseUpdateID(r, gc, dto);
      }

      protected abstract void init(ReferenceGenerator var1) throws XmlException;

      public abstract void chooseIDs(AbstractPDGFRandom var1, GenerationContext var2, FieldValueDTO var3, ReferenceGenerator.ReferenceResult var4) throws Exception;
   }

   private static class ReferenceModeParser extends AbstractParser<Generator> {
      private static final HashMap<String, Class<ReferenceGenerator.ReferenceMode>> allowedValues = ReferenceGenerator.referenceModes;
      private static final String description = "supported modes: " + Arrays.toString((Object[])allowedValue());

      public ReferenceModeParser(boolean isRequired, boolean used, Generator parent) throws ConfigurationException {
         super(isRequired, used, "choose", parent, description);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         ReferenceGenerator parrent = (ReferenceGenerator)this.getParserParent();
         String name = node.getTextContent();
         HashMap<String, Class<ReferenceGenerator.ReferenceMode>> allowed = allowedValues;
         if (allowed.containsKey(name)) {
            try {
               parrent.selectedReferenceMode = allowed.get(name).newInstance();
               parrent.selectedReferenceMode.configure((ReferenceGenerator)this.getParserParent());
               return;
            } catch (InstantiationException var6) {
               var6.printStackTrace();
            } catch (IllegalAccessException var7) {
               var7.printStackTrace();
            } catch (IllegalArgumentException var8) {
               var8.printStackTrace();
            } catch (SecurityException var9) {
               var9.printStackTrace();
            }
         }

         this.error("value '" + name + "' is unsupported. Choose one of the following: " + Arrays.toString(allowed.keySet().toArray()));
      }

      @Override
      public String[] getAllowedValues() {
         return allowedValue();
      }

      private static String[] allowedValue() {
         Set<String> allowed = allowedValues.keySet();
         String[] values = new String[allowed.size()];
         int i = 0;

         for (String string : allowed) {
            values[i++] = string;
         }

         return values;
      }
   }

   private static class ReferenceResult {
      private int updateID;
      private long id;
      private Update update = null;
      private boolean valid;

      private ReferenceResult() {
      }

      private boolean isValidReference() {
         return this.valid;
      }

      public void setResult(long choosenId, int chossenUpdateID) {
         this.id = choosenId;
         this.updateID = chossenUpdateID;
         this.valid = chossenUpdateID >= 0;
      }

      @Override
      public String toString() {
         return "ReferenceResult{id:" + this.id + " UpdateID:" + this.updateID + " valid:" + this.valid + "}";
      }
   }

   private static class RelativeRowMappingMode extends ReferenceGenerator.ReferenceMode {
      private Table refTable;
      private Table thisTable;
      private double refTableSize;
      private double thisTableSize;
      private boolean thisIsUpdateTable;
      private double histRatio;

      public RelativeRowMappingMode() {
         super("relativeRowMapping");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         int updateIDToUse = this.chooseUpdateID(r, gc, dto);
         result.setResult(this.selectIDForReference(r, gc, updateIDToUse), updateIDToUse);
      }

      protected long selectIDForReference(AbstractPDGFRandom rng, GenerationContext gc, int updateID) throws XmlException {
         if (this.thisIsUpdateTable) {
            long thisTableRows = gc.getUpdate().getRowsThisUpdate();
            double ratio = this.refTableSize / thisTableRows;
            return (long)Math.floor(ratio * gc.getCurRow());
         } else {
            return (long)Math.floor(this.histRatio * gc.getCurRow());
         }
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
         this.refTable = parent.reference.getRefTable();
         this.refTableSize = this.refTable.getSize();
         this.thisTable = parent.getParentField().getParent();
         this.thisTableSize = this.thisTable.getSize();
         this.thisIsUpdateTable = this.thisTable.isIncrementalUpdate();
         if (!this.thisIsUpdateTable) {
            this.histRatio = this.refTableSize / this.thisTableSize;
         }

         if (this.refTable.isIncrementalUpdate()) {
            parent.error("Selected mode " + this + " does not support the referenced table to be of type: " + this.refTable.getTableType());
         }
      }
   }

   private static class RelativeTimeFrameMode extends ReferenceGenerator.TimeFrameMode {
      private int offset;
      private int refTableLastUpdateID;
      private int parentFieldID;
      private double updateIDRatio;
      private boolean refTableIsUpdateTable;
      private ReferenceGenerator parent;

      public RelativeTimeFrameMode() {
         super("relativeTimeFrame");
      }

      @Override
      public void initialize(ReferenceGenerator parent) throws XmlException {
         this.parent = parent;
         this.offset = parent.getUpdateIDOffset();
         this.refTableLastUpdateID = parent.getReferenceTableLastUpdateID();
         this.parentFieldID = parent.getParentFieldID();
         Reference reference = parent.reference;
         this.refTableIsUpdateTable = parent.isRefTableIsUpdateTable();
         if (!reference.getRefTable().isIncrementalUpdate()) {
            parent.error(
               " relative updateID feature can only be used if referenced table is an incremental update table, but table '"
                  + reference.getRefTable().getName()
                  + " is of type: "
                  + reference.getRefTable().getTableType()
            );
         }

         if (parent.getParentField().getParent().getUpdateFirstID() + this.offset < 0) {
            ReferenceGenerator.log
               .warn(
                  parent.getNodeInfo()
                     + "<"
                     + "updateIDOffset"
                     + ">\n\tReferenced updateID may be to small. UpdateID is chosen with: gc.getUpdateID() + "
                     + "updateIDOffset"
                     + ". But <Table><"
                     + Table.NODE_PARSER_updateFirstID
                     + "> is: "
                     + parent.getParentField().getParent().getUpdateFirstID()
                     + ". Therefore the first chosen UpdateID('s) will be < 0. You may want to choose a bigger value for <"
                     + "updateIDOffset"
                     + ">."
               );
         }

         int numberOfThisTableUpdates = parent.getParentField().getParent().getUpdateLastID();
         this.updateIDRatio = this.calculateUpdateIDRatio(this.offset, this.refTableLastUpdateID, numberOfThisTableUpdates);
         int updateIDToUse = this.getRelativeUpdateID(numberOfThisTableUpdates);
         if (!this.validateChoosenUpdateID(updateIDToUse) || updateIDToUse != this.refTableLastUpdateID) {
            parent.error(
               "WARNING! updateID boundaries check violation during initialization of:\n"
                  + parent.getNodeInfo()
                  + "\n===========================================================================\nRelative updateID ratio calculation error! offset+(numberOfThisTableUpdates/updateIDRatio) != numberOfTargetTableUpdates\nRunning with this settings might still work, depending on your configuration."
                  + "\nnumberOfThisTableUpdates: "
                  + numberOfThisTableUpdates
                  + "\nnumberOfTargetTableUpdates: "
                  + reference.getRefTable().getUpdateLastID()
                  + "\ntargetTable_UpdateIDMAX: "
                  + parent.getReferenceTableLastUpdateID()
                  + "\nupdateIDOffset: "
                  + parent.getUpdateIDOffset()
                  + "\nupdateIDRatio (targetTable_UpdateIDMAX - offset) / numberOfThisTableUpdates: "
                  + this.updateIDRatio
                  + "\nnumberOfThisTableUpdates * updateIDRatio: "
                  + updateIDToUse
                  + " <------- ERROR!\n"
            );
         }

         if (NumberUtils.compareDoubleWithPrecision(this.updateIDRatio, 0.0)) {
            parent.error(
               "ERROR! during initialization of:\n"
                  + parent.getNodeInfo()
                  + "\n===========================================================================\n Time Frame Mode: '"
                  + this.getName()
                  + "'.  Calculated updateIDRation equals 0.0d  (or nearly zero within an error margin of compare precision of: "
                  + Constants.DOUBLE_EVALUATION_PRECISION
                  + "\nnumberOfThisTableUpdates: "
                  + numberOfThisTableUpdates
                  + "\nnumberOfTargetTableUpdates: "
                  + reference.getRefTable().getUpdateLastID()
                  + "\ntargetTable_UpdateIDMAX: "
                  + parent.getReferenceTableLastUpdateID()
                  + "\nupdateIDOffset: "
                  + parent.getUpdateIDOffset()
                  + "\nupdateIDRatio (targetTable_UpdateIDMAX - offset) / numberOfThisTableUpdates: "
                  + this.updateIDRatio
                  + " <------- ERROR!"
            );
         }
      }

      private boolean validateChoosenUpdateID(int updateID) throws XmlException {
         if (updateID < this.offset) {
            this.parent
               .error("RelativeTimeFrameMode: chosen updateID '" + updateID + "' is smaller then specified " + "updateIDOffset" + " '" + this.offset + "'");
         }

         if (updateID > this.refTableLastUpdateID) {
            this.parent
               .error(
                  "RelativeTimeFrameMode: chosen updateID '"
                     + updateID
                     + "' is bigger then specified "
                     + "updateIDMAX"
                     + " '"
                     + this.refTableLastUpdateID
                     + "'"
               );
         }

         return true;
      }

      @Override
      public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto) throws XmlException {
         if (this.refTableIsUpdateTable) {
            Update u;
            int currentUpdateID;
            if ((u = gc.getUpdate()) != null) {
               currentUpdateID = u.getFieldUpdateID(this.parentFieldID);
            } else {
               currentUpdateID = gc.getUpdateID();
            }

            return this.getRelativeUpdateID(currentUpdateID);
         } else {
            return 0;
         }
      }

      private int getRelativeUpdateID(int currentUpdateID) {
         return this.offset + (int)Math.floor(currentUpdateID * this.updateIDRatio);
      }

      private double calculateUpdateIDRatio(int offset, int refTableMaxUpdateID, int numberOfThisTableUpdates) throws XmlException {
         if (refTableMaxUpdateID < offset) {
            this.parent
               .error(
                  "updateIDOffset"
                     + "='"
                     + offset
                     + "' exceeds number of of available updateIDs "
                     + Table.NODE_PARSER_updateLastID
                     + "='"
                     + refTableMaxUpdateID
                     + "' in referenced table '"
                     + this.parent.reference.getRefTableName()
                     + "'"
               );
         }

         return (double)(refTableMaxUpdateID - offset) / numberOfThisTableUpdates;
      }
   }

   private static class SameChoiceAsMode extends ReferenceGenerator.ReferenceMode {
      private Generator.LastValueCache sameIDAsReferenceGen_lvc;
      private ReferenceIMPL sameChoiceAsReference;
      private boolean refTableIsUpdateTable;

      public SameChoiceAsMode() {
         super("sameChoiceAs");
      }

      @Override
      public void configure(ReferenceGenerator parent) {
         if (parent != null) {
            parent.getNodeParser("sameChoiceAs").setRequired(true);
         }
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         this.sameChoiceAsReference.getIntraTupelReference(gc, dto);
         long referencedIDToUse = this.sameIDAsReferenceGen_lvc.getLastRandomID();
         int updateIDToUse = this.sameIDAsReferenceGen_lvc.getLastRandomUpdateID();
         Update cachedUpdate = this.sameIDAsReferenceGen_lvc.getLastRandomUpdate();
         if (!this.refTableIsUpdateTable) {
            updateIDToUse = 0;
         }

         result.setResult(referencedIDToUse, updateIDToUse);
         result.update = cachedUpdate;
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
         this.refTableIsUpdateTable = parent.isRefTableIsUpdateTable();
         this.sameChoiceAsReference = parent.sameChoiceAsReference;
         if (!this.sameChoiceAsReference.isIntraTupelReference()) {
            parent.error(
               parent.getNodeParser("sameChoiceAs").getLastNode(),
               " reference points to an foreign table. You must only specify fields of Table: '" + parent.getParentField().getParent().getName() + "'"
            );
         }

         this.sameChoiceAsReference.getRefField().getGenerator().enableLastValueCache();
         this.sameChoiceAsReference.getReferencedGenerator().enableLastValueCache();
         this.sameIDAsReferenceGen_lvc = this.sameChoiceAsReference.getReferencedGenerator().getLastValueCache();
      }

      protected void validateChoosenIDValues(long referencedIDToUse, int updateIDToUse) throws XmlException {
         ReferenceGenerator refGen = this.getParentReferenceGenerator();
         if (updateIDToUse < 0) {
            refGen.error(this.assembleErrorMsg_InvalidUpdateID(updateIDToUse));
         }

         if (!this.checkReferencedID(referencedIDToUse, updateIDToUse)) {
            refGen.error(this.assembleErrorMSG_invalidReferenceID(referencedIDToUse, updateIDToUse));
         }
      }

      private boolean checkReferencedID(long referencedIDToUse, int updateIDToUse) throws XmlException {
         return referencedIDToUse >= 0L && referencedIDToUse <= this.reference.getRefTableMaxID(updateIDToUse);
      }

      private String assembleErrorMsg_InvalidUpdateID(int updateIDToUse) {
         return "\n\n"
            + this.getClass().getName()
            + " detected an error in <"
            + "sameChoiceAs"
            + "> feature. Generator returned a erronous update ID :'"
            + updateIDToUse
            + "'\nused "
            + "sameChoiceAs"
            + " Generator: "
            + StaticHelper.getXmlNodePath(this.sameChoiceAsReference.getReferencedGenerator())
            + "\nLastValueCache contents of  <"
            + "sameChoiceAs"
            + "> generator: "
            + this.sameIDAsReferenceGen_lvc.toString();
      }

      private String assembleErrorMSG_invalidReferenceID(long referencedIDToUse, int updateIDToUse) {
         return "\n"
            + this.getClass().getName()
            + " detected an error in <"
            + "sameChoiceAs"
            + "> feature. Selected generator returned an invalid ID:'"
            + referencedIDToUse
            + "'. Referenced table has only "
            + this.getParentReferenceGenerator().reference.getRefTable().getSize()
            + " ID's in selected updateID "
            + updateIDToUse
            + "\nused "
            + "sameChoiceAs"
            + " generator: "
            + StaticHelper.getXmlNodePath(this.sameChoiceAsReference.getReferencedGenerator())
            + "\nLastValueCache contents of  <"
            + "sameChoiceAs"
            + "> generator: "
            + this.sameIDAsReferenceGen_lvc.toString();
      }
   }

   private static class SameTimeFrameMode extends ReferenceGenerator.TimeFrameMode {
      private int parentFieldID;
      private boolean refTableIsUpdateTable;
      private int offset;
      private int lastUpdateID;
      private ReferenceGenerator parent;

      public SameTimeFrameMode() {
         super("sameTimeFrame");
      }

      @Override
      public void initialize(ReferenceGenerator parent) throws XmlException {
         this.parent = parent;
         this.offset = parent.getUpdateIDOffset();
         this.lastUpdateID = parent.getReferenceTableLastUpdateID();
         this.parentFieldID = parent.getParentFieldID();
         this.refTableIsUpdateTable = parent.isRefTableIsUpdateTable();
      }

      @Override
      public int chooseUpdateID(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto) throws XmlException {
         int result = 0;
         if (this.refTableIsUpdateTable) {
            Update u;
            if ((u = gc.getUpdate()) != null) {
               result = this.offset + u.getFieldUpdateID(this.parentFieldID);
            } else {
               result = this.offset + gc.getUpdateID();
            }
         }

         if (result > this.lastUpdateID) {
            this.validationErrorMaxUpdateIDExceeded(result);
         }

         return result;
      }

      private void validationErrorMaxUpdateIDExceeded(int choosenUpdateID) throws XmlException {
         int tableLastUpdateID = this.parent.reference.getRefTable().getUpdateLastID();
         this.parent
            .error(
               "SameTimeFrameMode: choosen updateID='"
                  + choosenUpdateID
                  + "'exceeds allowed values. Allowed interval defined by ["
                  + "updateIDOffset"
                  + ", "
                  + "updateIDMAX"
                  + "] is:  ["
                  + this.offset
                  + ", "
                  + this.lastUpdateID
                  + "] Last valid updateID in referenced table='"
                  + this.parent.reference.getRefTable().getName()
                  + "' is:"
                  + tableLastUpdateID
            );
      }
   }

   public abstract static class TimeFrameMode extends ReferenceGenerator.Mode {
      private String name;

      public TimeFrameMode(String name) {
         super(name);
      }

      public abstract void initialize(ReferenceGenerator var1) throws XmlException;

      public abstract int chooseUpdateID(AbstractPDGFRandom var1, GenerationContext var2, FieldValueDTO var3) throws Exception;
   }

   private static class TimeFrameModeParser extends AbstractParser<Generator> {
      private static final HashMap<String, Class<ReferenceGenerator.TimeFrameMode>> allowedValues = ReferenceGenerator.timeFrameModes;
      private static final String description = "supported modes: " + Arrays.toString((Object[])allowedValue());

      public TimeFrameModeParser(boolean isRequired, boolean used, Generator parent) throws ConfigurationException {
         super(isRequired, used, "from", parent, description);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         String name = node.getTextContent();
         ReferenceGenerator parrent = (ReferenceGenerator)this.getParserParent();
         ReferenceGenerator.ReferenceMode selectedRefMode = ((ReferenceGenerator)this.getParserParent()).selectedReferenceMode;
         if (!this.getParserParent().getAttrParser("choose").isExecuted()) {
            this.error("Wrong attribute order. Attribute 'choose' must be specified before this attribute.");
         }

         if (selectedRefMode instanceof ReferenceGenerator.SameChoiceAsMode) {
            if (!name.isEmpty()) {
               this.error("in choose '" + selectedRefMode.getName() + ", value of " + "from" + " must be empty.");
            }
         } else {
            HashMap<String, Class<ReferenceGenerator.TimeFrameMode>> allowed = allowedValues;
            if (allowed.containsKey(name)) {
               try {
                  parrent.selectedTimeFrameMode = allowed.get(name).newInstance();
               } catch (InstantiationException var7) {
                  throw new XmlException(var7);
               } catch (IllegalAccessException var8) {
                  throw new XmlException(var8);
               }
            } else {
               this.error("value '" + name + "' is unsupported. Choose one of the following: " + Arrays.toString(allowed.keySet().toArray()));
            }
         }
      }

      @Override
      public String[] getAllowedValues() {
         return allowedValue();
      }

      private static String[] allowedValue() {
         Set<String> allowed = allowedValues.keySet();
         String[] values = new String[allowed.size()];
         int i = 0;

         for (String string : allowed) {
            values[i++] = string;
         }

         return values;
      }
   }

   private static class UniqueGlobalMode extends ReferenceGenerator.ReferenceMode {
      private BijectivePermutation[] uniqes;
      private UpdateBlackBox refUBB;
      private UpdateBlackBox thisUBB;
      private int updateIDOffset;

      public UniqueGlobalMode() {
         super("globalUnique");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         UpdateBlackBox ubb = this.thisUBB;
         int newInUpdatedID = ubb.getNewInWhichUpdateID(gc.getID());
         long id;
         if (newInUpdatedID == 0) {
            id = gc.getID();
         } else {
            id = gc.getID() - ubb.getMaxID(newInUpdatedID - 1);
         }

         int updateIDToUse = this.chooseUpdateID(r, gc, dto);
         BijectivePermutation perm = this.uniqes[updateIDToUse];
         long choosenID;
         if (id >= perm.getMax()) {
            choosenID = -1L;
            updateIDToUse = -1;
         } else if (updateIDToUse <= this.updateIDOffset) {
            choosenID = perm.getPermutation(id);
            updateIDToUse = this.refUBB.getNewInWhichUpdateID(choosenID);
         } else {
            long index = perm.getPermutation(id);
            choosenID = this.refUBB.getNewID(updateIDToUse, index);
         }

         result.setResult(choosenID, updateIDToUse);
      }

      @Override
      public void init(ReferenceGenerator parent) throws XmlException {
         AbstractPDGFRandom r = parent.getRNG();
         this.thisUBB = parent.getParentField().getParent().getUpdateBlackBox();
         this.refUBB = parent.getReference(0).getRefTable().getUpdateBlackBox();
         this.updateIDOffset = parent.getUpdateIDOffset();
         long newIDsHist = 0L;
         int lastRefUpdateID = this.refUBB.getLastUpdateID();

         for (int i = 0; i <= this.updateIDOffset; i++) {
            newIDsHist += this.refUBB.getNewIDsCountInUpdate(i);
         }

         BijectivePermutation histPartPermuation = BijectivePermutation.newInstance(newIDsHist, r);
         this.uniqes = new BijectivePermutation[lastRefUpdateID + 1];

         for (int i = 0; i < this.uniqes.length; i++) {
            if (i <= this.updateIDOffset) {
               this.uniqes[i] = histPartPermuation;
            } else {
               this.uniqes[i] = BijectivePermutation.newInstance(this.refUBB.getNewIDsCountInUpdate(i), r);
            }
         }
      }
   }

   private static class UniqueRelativeMode extends ReferenceGenerator.ReferenceMode {
      private UpdateBlackBox refUpdateBB;
      private boolean refTableIsIncrementalUpdate;
      private BijectivePermutation[] permutations;

      public UniqueRelativeMode() {
         super("relativeUnique");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         int updateIDToUse = this.chooseUpdateID(r, gc, dto);
         result.setResult(this.getRandomIDForReference(r, gc, updateIDToUse), updateIDToUse);
      }

      private long getRandomIDForReference(AbstractPDGFRandom rng, GenerationContext generationContext, int updateID) throws XmlException {
         long curRow = generationContext.getCurRow();
         this.validateIDRange(updateID, curRow);
         return this.refTableIsIncrementalUpdate
            ? this.refUpdateBB.getExistingID(this.permutations[updateID].getPermutation(curRow), updateID)
            : this.permutations[0].getPermutation(curRow);
      }

      public void validateIDRange(int updateID, long curRow) throws XmlException {
         long existingIds_tilCurUpdateID = this.reference.getRefTableMaxID(updateID);
         if (curRow >= existingIds_tilCurUpdateID) {
            this.getParentReferenceGenerator()
               .error(
                  "Permutation exhausted!. The source table has not enough unique ID's in update to do a sampling without replacement.\nCurRow: "
                     + curRow
                     + " refTable: "
                     + this.reference.getRefTable().getName()
                     + " refTableExistingID's: "
                     + existingIds_tilCurUpdateID
                     + " provided updateID: "
                     + updateID
               );
         }
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
         this.refUpdateBB = this.getReference().getRefTable().getUpdateBlackBox();
         this.refTableIsIncrementalUpdate = this.reference.getRefTableIsIncrementalUpdateTable();
         BijectivePermutation[] permutations;
         if (parent.getProject().isClone()) {
            ReferenceGenerator that = (ReferenceGenerator)parent.getCloneSource();
            permutations = (BijectivePermutation[])that.cloneStore.get("UniqueRelativeMode_Permutations");
         } else {
            SeedingStrategy seedStrat = parent.getProject().getSeedingStrategy();
            int fieldID = parent.getParentField().getFieldID();
            int tableID = parent.getParentField().getParent().getTableID();
            AbstractPDGFRandom permuationRNG = parent.getNewElementRng(0L);
            if (this.refTableIsIncrementalUpdate) {
               permutations = new BijectivePermutation[this.refUpdateBB.getLastUpdateID()];

               for (int i = 0; i < permutations.length; i++) {
                  permuationRNG.setSeed(seedStrat.getUpdateSeed(i, fieldID, tableID));
                  permutations[i] = BijectivePermutation.newInstance(this.refUpdateBB.getExistingIDsCount(i), permuationRNG);
               }
            } else {
               permuationRNG.setSeed(seedStrat.getUpdateSeed(0, fieldID, tableID));
               permutations = new BijectivePermutation[]{BijectivePermutation.newInstance(this.getReference().getRefTableMaxID(0) - 1L, permuationRNG)};
            }

            parent.cloneStore.put("UniqueRelativeMode_Permutations", permutations);
         }

         this.permutations = permutations;
      }
   }

   private static class UniqueRelativeWithoutDeletedNextUpdateMode extends ReferenceGenerator.ReferenceMode {
      private long permutationSeed_;
      private AbstractPDGFRandom permuationRNG;
      private UpdateBlackBox refUpdateBB;
      private long cached_validRange;
      private BijectivePermutation shuffel;
      private SeedingStrategyField seedStrat;

      public UniqueRelativeWithoutDeletedNextUpdateMode() {
         super("relativeUnique_withoutDeletedInNextUpdate");
      }

      @Override
      public void chooseIDs(AbstractPDGFRandom r, GenerationContext gc, FieldValueDTO dto, ReferenceGenerator.ReferenceResult result) throws Exception {
         int updateIDToUse = this.chooseUpdateID(r, gc, dto);
         result.setResult(this.getRandomIDForReference(r, gc, updateIDToUse), updateIDToUse);
      }

      private long getRandomIDForReference(AbstractPDGFRandom rng, GenerationContext generationContext, int updateID) throws XmlException {
         long curRow = generationContext.getCurRow();
         long deletedCountNextUpdate = this.refUpdateBB.getDeletedIDsCountInUpdate(updateID + 1);
         long existingIDs_TillCurrentUpdate = this.refUpdateBB.getExistingIDsCount(updateID);
         long validRange = existingIDs_TillCurrentUpdate - deletedCountNextUpdate;
         if (curRow >= validRange) {
            this.throwPermutationExhaustedError(generationContext, updateID, curRow, existingIDs_TillCurrentUpdate, validRange);
         }

         if (this.cached_validRange != validRange) {
            this.cached_validRange = validRange;
            this.permuationRNG.setSeed(this.seedStrat.getUpdateSeed(updateID));
            this.shuffel = BijectivePermutation.newInstance(validRange, this.permuationRNG);
         }

         long shuffelValue = this.shuffel.getPermutation(curRow);
         long choosenID = this.refUpdateBB.getExistingID(deletedCountNextUpdate + shuffelValue, updateID);
         if (Constants.VALIDATE_MODE) {
            this.validate(updateID, deletedCountNextUpdate, shuffelValue, choosenID);
         }

         return choosenID;
      }

      private void validate(int updateID, long deletedCountNextUpdate, long shuffelValue, long choosenID) {
         if (this.refUpdateBB.isDeleted(choosenID, updateID) || this.refUpdateBB.isDeleted(choosenID, updateID + 1)) {
            String foo = "\n\n===============================\nERROR!!!!!!!!!! shuffelValue: "
               + shuffelValue
               + " ChoosenID:  "
               + choosenID
               + " is deleted in updateID: "
               + (updateID + 1)
               + "?="
               + this.refUpdateBB.getLastAction(choosenID, updateID + 5)
               + " curUpdateID: "
               + updateID
               + " deletedCountNextUpdate:"
               + deletedCountNextUpdate
               + " deleted("
               + updateID
               + "): "
               + " deleted("
               + (updateID + 1)
               + "): "
               + " deleted(over internal perm): ";

            for (int i = 0; i < deletedCountNextUpdate; i++) {
               foo = foo + this.refUpdateBB.getInternalPermutation().getPermutation(i, updateID) + ", ";
            }

            ReferenceGenerator.log
               .error(
                  foo
                     + "\n"
                     + this.refUpdateBB.getExistingID(0L, updateID - 1)
                     + " "
                     + this.refUpdateBB.getExistingID(0L, updateID)
                     + " "
                     + this.refUpdateBB.getExistingID(0L, updateID + 1)
               );
         }
      }

      public void throwPermutationExhaustedError(
         GenerationContext generationContext, int updateID, long curRow, long existingIDs_TillCurrentUpdate, long validRange
      ) throws XmlException {
         this.getParentReferenceGenerator()
            .error(
               "Permutation exhausted!. Source table has not enough unique ID's in update to do a sampling without replacement.\n target table relative updateID: "
                  + updateID
                  + "\n gc.upID: "
                  + generationContext.getUpdateID()
                  + "\n gc.CurrentRow: "
                  + curRow
                  + "\t lastRowInUpdate("
                  + generationContext.getUpdateID()
                  + "): "
                  + generationContext.getUpdate().getRowsThisUpdate()
                  + "\n refTable: '"
                  + this.reference.getRefTable().getName()
                  + "'\n "
                  + this.reference.getRefTable().getName()
                  + ".maxValidID("
                  + updateID
                  + ")="
                  + this.refUpdateBB.getMaxID(updateID)
                  + "\n "
                  + this.reference.getRefTable().getName()
                  + ".existingIDs_TillCurrentUpdate="
                  + existingIDs_TillCurrentUpdate
                  + "'\n validPermuationRange(existing-deletedNextUpdate): "
                  + validRange
                  + " <--ERROR!"
            );
      }

      @Override
      protected void init(ReferenceGenerator parent) throws XmlException {
         this.seedStrat = (SeedingStrategyField)this.getParentReferenceGenerator()
            .getProject()
            .getSeedingStrategy()
            .getSeedingStrategy(SeedingScope.FIELD, parent.getParentField().getParent().getTableID(), parent.getParentField().getFieldID());
         this.permuationRNG = parent.getNewElementRng(this.seedStrat.getUpdateSeed(0));
         this.reference = parent.getReference();
         if (!this.reference.getRefTableIsIncrementalUpdateTable()) {
            parent.error(
               "Mode '"
                  + this.getName()
                  + "' requires a reference to an incremental update table in order to function correctly. Referenced table does not match required criteria. "
                  + (this.reference instanceof ReferenceIMPL ? ((ReferenceIMPL)this.reference).toString_Debug() : this.reference.toString())
            );
         }

         this.refUpdateBB = this.reference.getRefTable().getUpdateBlackBox();
      }
   }
}
