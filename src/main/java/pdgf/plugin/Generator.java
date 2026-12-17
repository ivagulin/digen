package pdgf.plugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.Controller;
import pdgf.common.jmx.PDGFDebugger;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.seeding.SeedingScope;
import pdgf.core.dataGenerator.seeding.SeedingStrategyField;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.GeneratorNodeParser;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;
import pdgf.util.io.resources.file.FileHandler;
import pdgf.util.io.resources.file.LineAccessFile;

public abstract class Generator extends Element<Element> implements PDGFPlugin {
   private static final Logger log = Logger.getLogger(Generator.class);
   private boolean lastValueCacheEnabled = false;
   private final Generator.LastValueCache lastValueCache = this.getNewLastValueCacheInstance();
   private SeedingStrategyField seedingStrat;
   private Generator[] subGenerators = null;
   private boolean subGeneratorPresent = false;
   public static final String NODE_PARSER_generator = "gen";
   public static final String NODE_PARSER_file = "file";
   public static final String NODE_PARSER_distribution = "distribution";
   public static final String NODE_PARSER_reference = ReferenceIMPL.NODE_PARSER_reference;
   public static final String NODE_PARSER_sameChoiceAs = "sameChoiceAs";
   protected Field parentField;
   private int parentFieldID = Integer.MIN_VALUE;
   protected Table parentTable;
   protected int parentTableID = Integer.MIN_VALUE;
   protected Distribution distribution = null;
   protected boolean useDistribution;
   private static final int minFileNodes = 1;
   private int currentFileNodes;
   private final ArrayList<LineAccessFile> lineFiles = new ArrayList<>(1);
   private ReferenceIMPL[] references = null;
   private ArrayList<ReferenceIMPL> tempRefList;
   private HashMap<String, ReferenceIMPL> referencesMap;
   private UpdateBlackBox updateBlackBoxOfParent = null;
   private long fieldHash;
   private long times = 0L;
   private long executions = 0L;
   private long cacheHits = 0L;
   private long cacheTimes = 0L;

   public Generator(String description) throws ConfigurationException {
      super("gen", description);
      this.setLazyRNGInit(false);
      this.nodeInfo = "<" + this.nodeTag + "_" + this.getClass().getName() + ">";
   }

   @Override
   public final void initStage3_Referenzes() throws XmlException, ConfigurationException {
      if (this.tempRefList != null && this.tempRefList.size() > 0) {
         this.references = new ReferenceIMPL[this.tempRefList.size()];
         this.referencesMap = new HashMap<>(this.tempRefList.size(), 1.0F);

         for (int i = 0; i < this.references.length; i++) {
            ReferenceIMPL ref = this.tempRefList.get(i);
            ref.setParent(this);
            ref.setRootElement(this.getRootElement());
            this.references[i] = ref;
            this.referencesMap.put(ref.getElementID() != null ? ref.getElementID() : Integer.valueOf(i).toString(), ref);
         }
      }

      this.tempRefList = null;
      super.initStage3_Referenzes();
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
      Element e = this;

      while (!(e instanceof Field) && e != null) {
         e = e.getParent();
      }

      if (e == null) {
         throw new ConfigurationException("Generator " + this.getNodeInfo() + " failed to find a parent field in the hierarchy of elements.");
      } else {
         this.parentField = (Field)e;
         this.parentTable = this.parentField.getParent();
         this.setParentFieldID(this.parentField.getFieldID());
         this.parentTableID = this.parentTable.getTableID();
         this.seedingStrat = (SeedingStrategyField)this.getProject()
            .getSeedingStrategy()
            .getSeedingStrategy(SeedingScope.FIELD, this.parentTableID, this.getParentFieldID());
         if (this.parentTable.isIncrementalUpdate()) {
            this.updateBlackBoxOfParent = this.parentTable.getUpdateBlackBox();
            if (this.updateBlackBoxOfParent == null) {
               throw new ConfigurationException(
                  this.getNodeInfo() + " Updateblackbox of parent table was null, but parent table consist of incremental updates"
               );
            }
         }

         if (!this.subGeneratorPresent || this.subGenerators == null) {
            this.subGenerators = new Generator[0];
         }

         this.useDistribution = this.getDistribution() != null;
         this.lastValueCache.setField(this.getParentField());
         this.fieldHash = this.seedingStrat.getFieldSeed();
      }
   }

   public abstract void nextValue(AbstractPDGFRandom var1, GenerationContext var2, FieldValueDTO var3) throws Exception;

   public long[] getGenerationStatistics() {
      return new long[]{this.times, this.executions, this.cacheHits, this.cacheTimes};
   }

   public final void getNextValue(long id, int updateID, GenerationContext gc, FieldValueDTO currentFieldValue) {
      if (this.lastValueCacheEnabled) {
         if (!this.lastValueCache.updateOnCacheHit(id, updateID, gc.getUpdate(), currentFieldValue)) {
            this.seedAndGetNextValue(id, updateID, gc, currentFieldValue);
            this.lastValueCache.updateCache(currentFieldValue);
         }
      } else {
         this.seedAndGetNextValue(id, updateID, gc, currentFieldValue);
      }
   }

   public void seedAndGetNextValue(long id, int updateID, GenerationContext gc, FieldValueDTO currentFieldValue) {
      AbstractPDGFRandom elementRng = this.elementRng;
      elementRng.setSeed(this.seedingStrat.getRowSeed(updateID, id));

      try {
         this.nextValue(elementRng, gc, currentFieldValue);
      } catch (Generator.GeneratorException var8) {
         this.assembleTraceException(gc, var8);
      } catch (Exception var9) {
         this.assembleDebugException(gc, var9);
      }
   }

   private void assembleTraceException(GenerationContext gc, Exception e) {
      int lineNum = XMLUtil.getXMLNodeLocation(this.getXmlNode());
      String errmsg = e.getMessage() + "XML Location: " + (lineNum >= 0 ? " line: " + lineNum + " " : "") + this.getNodeInfo() + "\n";
      Generator.GeneratorException newE = new Generator.GeneratorException(errmsg);
      newE.setStackTrace(e.getStackTrace());
      PDGFDebugger.addException(newE, this);
      throw newE;
   }

   private void assembleDebugException(GenerationContext gc, Exception e) {
      int lineNum = XMLUtil.getXMLNodeLocation(this.getXmlNode());
      String location = "-Location not available-";
      if (e.getStackTrace() != null && e.getStackTrace().length > 0) {
         for (StackTraceElement ste : e.getStackTrace()) {
            if (!ste.getClassName().equals(Element.class.getName()) || !ste.getMethodName().equals("error")) {
               location = ste.toString();
               break;
            }
         }
      }

      String errMsg = "\n\n+++++++++++++++\n+ Fatal Error +\n+++++++++++++++\n Exception: "
         + e.getClass().getName()
         + "\n"
         + e.getLocalizedMessage()
         + "\n\nDebug information:\n==================================================\n"
         + "Generator RNG seed: "
         + this.seed
         + "\n"
         + gc.toString()
         + "\n\n"
         + PDGFDebugger.getControllerConfigAndCommandHistory()
         + "\nError location:\n==================================================\n"
         + "The Generator plugin: "
         + this.getClass().getName()
         + "\nXML Location:\n"
         + (lineNum >= 0 ? " " + lineNum + ": " : " ")
         + this.getNodeInfo()
         + "\ncaused a fatal exception at: "
         + location
         + "\n\n"
         + e.getLocalizedMessage();
      Generator.GeneratorException e2 = new Generator.GeneratorException(errMsg);
      log.debug(errMsg, e);
      e2.setStackTrace(e.getStackTrace());
      PDGFDebugger.addException(e2, this);
      log.debug("Full dump initiated by: " + this.getClass().getName() + "\n" + PDGFDebugger.fullDump());
      Controller.getInstance().getDataGenerator().stop();
      throw e2;
   }

   public void enableLastValueCache() {
      this.lastValueCacheEnabled = true;
   }

   public Generator.LastValueCache getLastValueCache() {
      return this.lastValueCache;
   }

   public GenerationContext testGenerator(long id, int updateID, long rowID, FieldValueDTO fwDTO, GenerationContext gc) throws Exception {
      assert updateID >= 0 : "updateID must not be negative " + updateID;

      if (this.updateBlackBoxOfParent != null) {
         Update u = this.updateBlackBoxOfParent.getUpdate(id, updateID);
         gc.setCurRowAndUpdate(rowID, u);
         this.getNextValue(id, u.getFieldUpdateID(this.getParentFieldID()), gc, fwDTO);
      } else {
         gc.setID(id);
         this.getNextValue(id, 0, gc, fwDTO);
      }

      return gc;
   }

   public Reference getReferenceIfExists(String refId) throws XmlException {
      Reference result = null;
      if (this.references != null) {
         result = this.referencesMap.get(refId);
      }

      return result;
   }

   public Reference getReference(String refId) throws XmlException {
      Reference result = null;
      if (this.references != null) {
         result = this.referencesMap.get(refId);
      }

      if (result == null) {
         this.error("Reference with reference ID '" + refId + "' required but not found in configuration file");
      }

      return result;
   }

   public int getReferenceCount() {
      return this.references != null ? this.references.length : 0;
   }

   public Reference getReference(int refId) throws XmlException {
      if (this.references == null || refId < 0 || refId >= this.references.length) {
         this.error("Reference with reference ID '" + refId + "' required but not found in configuration file");
      }

      return this.references[refId];
   }

   public void setReferencesUsed(int required, int used) throws ConfigurationException {
      if (required > used) {
         throw new ConfigurationException(
            "Number of used references must be greater or equal than the required references. Used: " + used + " required: " + required
         );
      } else {
         if (required >= 0 && used > 0) {
            AbstractParser p = this.getNodeParser(NODE_PARSER_reference);
            if (p == null) {
               p = new Generator.InternalReferenceNodeParser(false, true, NODE_PARSER_reference, NODE_PARSER_reference, this);
               this.addNodeParser(p);
            }

            p.setRequiredExecutions(required, used);
         }
      }
   }

   public void setDistributionRequired(boolean required) throws ConfigurationException {
      AbstractParser p = this.getNodeParser("distribution");
      if (p == null) {
         p = new Generator.DistributionNodeParser(false, true, this);
         this.addNodeParser(p);
      }

      p.setRequired(required);
   }

   public void setSubGeneratorsUsed(int required, int used) throws ConfigurationException {
      if (required > used) {
         throw new ConfigurationException(
            "Number of used references must be greater or equal than the required references. Used: " + used + " required: " + required
         );
      } else {
         if (required >= 0 && used > 0) {
            AbstractParser p = this.getNodeParser("gen");
            if (p == null) {
               p = new GeneratorNodeParser<Generator>(required, used, true, this) {
                  @Override
                  public void retrieveGenerators(Generator[] generators) {
                     if (generators != null && generators.length > 0) {
                        Generator.this.subGeneratorPresent = true;
                        Generator.this.subGenerators = generators;
                     }
                  }
               };
               this.addNodeParser(p);
            }

            ((GeneratorNodeParser)p).setRequiredExecutions(required, used);
         }
      }
   }

   public void setFilesRequired(int required) throws ConfigurationException {
      for (int i = 0; i < required; i++) {
         this.addFileNodeParser();
      }
   }

   public int getFileCount() {
      return this.lineFiles.size();
   }

   public Object usesDistribution() {
      return this.useDistribution;
   }

   public Distribution getDistribution() {
      return this.distribution;
   }

   public LineAccessFile getFile() {
      return this.lineFiles.get(0);
   }

   public LineAccessFile getFile(int id) {
      return this.lineFiles.get(id);
   }

   public void addFileNodeParser() throws ConfigurationException {
      if (this.currentFileNodes == 0) {
         this.currentFileNodes = 1;
         this.addNodeParser(new Generator.FileNodeParser("file", true, true, this));
      } else {
         this.addNodeParser(new Generator.FileNodeParser("file" + this.currentFileNodes, true, true, this));
      }

      this.currentFileNodes++;
   }

   public Field getParentField() {
      return this.parentField;
   }

   @Override
   public AbstractPDGFRandom getRNG() {
      return this.elementRng;
   }

   public Generator.LastValueCache getNewLastValueCacheInstance() {
      return new Generator.LastValueCache();
   }

   private void loadFile(String filename) throws XmlException {
      try {
         this.lineFiles.add(FileHandler.instance().getLineAccessFile(filename));
      } catch (IOException var3) {
         throw new XmlException(this.getNodeInfo() + " error loading file: " + var3.getMessage());
      }
   }

   protected int getNumberOfSubGenerators() {
      return this.subGenerators.length;
   }

   public double getRandomSample(double min, double max, AbstractPDGFRandom rng) {
      if (this.distribution != null) {
         return this.distribution.getDoubleSample(min, max, rng);
      } else {
         double u = rng.nextDouble();
         return min + u * (max - min);
      }
   }

   public long getRandomSample(long min, long max, AbstractPDGFRandom rng) {
      if (this.distribution != null) {
         return this.distribution.getLongSample(min, max, rng);
      } else {
         double r = rng.nextDouble();
         return (long)(r * max + (1.0 - r) * min + r);
      }
   }

   public int getRandomSample(int min, int max, AbstractPDGFRandom rng) {
      if (this.distribution != null) {
         return this.distribution.getIntSample(min, max, rng);
      } else {
         double r = rng.nextDouble();
         return (int)(r * max + (1.0 - r) * min + r);
      }
   }

   public Generator[] getSubGenerators() {
      return this.subGenerators;
   }

   protected boolean runSubGeneratorIfPresent(int generatorID, AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      int len;
      if ((len = this.subGenerators.length) > 0) {
         if (generatorID < len) {
            this.runSubGenerator(this.subGenerators[generatorID], rng, generationContext, currentFieldValue);
            return true;
         }

         this.error(
            "invalid ID of sub generator '" + generatorID + "'. IDs must not be negative and within range: [0, " + (this.subGenerators.length - 1) + "]"
         );
      }

      return false;
   }

   public void runSubGenerator(int generatorID, AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGenerator(this.subGenerators[generatorID], rng, generationContext, currentFieldValue);
   }

   public void runSubGenerator(Generator g, AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      g.nextValue(rng, generationContext, currentFieldValue);
      this.lastValueCache.setReferenceIDs(g);
   }

   @Override
   protected final void initStage0_configParsers_() throws ConfigurationException {
      this.getAttrParser(ATTRIBUTE_PARSER_Name).setRequired(false);
      this.initStage0_configParsers();
   }

   protected abstract void initStage0_configParsers() throws ConfigurationException;

   public boolean isLastValueCacheEnabled() {
      return this.lastValueCacheEnabled;
   }

   public int getParentFieldID() {
      return this.parentFieldID;
   }

   public void setParentFieldID(int parentFieldID) {
      this.parentFieldID = parentFieldID;
   }

   public class DistributionNodeParser extends AbstractParser<Generator> {
      public DistributionNodeParser(boolean isRequired, boolean used, Generator parent) throws ConfigurationException {
         super(isRequired, used, "distribution", parent, "Distribution to be used by a generator when calculating a value", Distribution.class);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         if (Generator.this.distribution == null) {
            String name = StaticHelper.getPluginClassName(node);
            if (name != null && !name.isEmpty()) {
               Generator.this.distribution = ElementFactory.instance().getElementInstance(node, Distribution.class, this.getParserParent());
            } else {
               if (this.isRequired()) {
                  this.error(node, " is required but name attribute was empty.");
               }

               Generator.log
                  .debug(XMLUtil.getXmlNodePath(node) + "a <" + "distribution" + "> node was found but it is ignored because the \"name\" attribute was empty");
            }
         }
      }
   }

   public class FileNodeParser extends AbstractParser<Generator> {
      public FileNodeParser(String nodeName, boolean isRequired, boolean used, Generator parent) throws ConfigurationException {
         super(isRequired, used, nodeName, parent, "A path to a file to be used by a generator. See pdgf.generator.DictList source for a example.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String filename = node.getTextContent();
         if (filename != null && !filename.isEmpty()) {
            Generator.this.loadFile(filename);
         } else if (this.isRequired()) {
            this.error(node, " is required but empty! ");
         }
      }
   }

   private class GeneratorException extends RuntimeException {
      public GeneratorException() {
      }

      public GeneratorException(String arg0) {
         super(arg0);
      }

      public GeneratorException(Throwable arg0) {
         super(arg0);
      }

      public GeneratorException(String arg0, Throwable arg1) {
         super(arg0, arg1);
      }
   }

   private class InternalReferenceNodeParser extends Generator.ReferenceNodeParser {
      public InternalReferenceNodeParser(boolean required, boolean used, String name, String desc, Generator parent) throws ConfigurationException {
         super(required, used, name, desc, parent);
      }

      @Override
      protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
         if (Generator.this.tempRefList == null) {
            Generator.this.tempRefList = new ArrayList<>();
         }

         Generator.this.tempRefList.add(reference);
      }
   }

   public class LastValueCache {
      private Object value = null;
      private Object plainValue = null;
      private long id = -2147483648L;
      private int updateID = Integer.MIN_VALUE;
      private long lastRandomID = -2147483648L;
      private int lastRandomUpdateID = Integer.MIN_VALUE;
      private Update lastRandomUpdate = null;
      private int type;
      private Field field;
      private Update updateObj;

      public void setField(Field f) {
         if (f != null) {
            this.field = f;
            this.type = f.getTypeID();
         }
      }

      public boolean updateOnCacheHit(long id, int updateID, Update u, FieldValueDTO currentFieldValue) {
         if ((u != null || id != this.id) && (u == null || !u.equals(this.updateObj))) {
            this.clearOnCacheMiss(id, updateID, u);
            return false;
         } else {
            currentFieldValue.setBothValues(this.value, this.plainValue);
            return true;
         }
      }

      private void clearOnCacheMiss(long id, int updateID, Update u) {
         this.lastRandomID = -2147483648L;
         this.lastRandomUpdateID = Integer.MIN_VALUE;
         this.updateObj = u;
         this.updateID = updateID;
         this.id = id;
      }

      public boolean isCacheHit(long id, int updateID) {
         return this.id == id && this.updateID == updateID;
      }

      public boolean isCacheHit(GenerationContext gc) {
         return gc.getID() == this.id && gc.getUpdateID() == this.updateID;
      }

      void updateCache(FieldValueDTO currentFieldValue) {
         this.value = currentFieldValue.value;
         this.plainValue = currentFieldValue.plainValue;
      }

      public void retriveCachedValues(FieldValueDTO fvDTOToUpdate) {
         fvDTOToUpdate.setBothValues(this.value, this.plainValue);
      }

      public int getFieldType() {
         return this.type;
      }

      public Update getUpdate() {
         return this.updateObj;
      }

      public Field getField() {
         return this.field;
      }

      public long getId() {
         return this.id;
      }

      public int getUpdateID() {
         return this.updateID;
      }

      public void setLastRandomID(long lastRandomID) {
         this.lastRandomID = lastRandomID;
      }

      public long getLastRandomID() {
         return this.lastRandomID;
      }

      public void setLastRandomUpdateID(int lastRandomID) {
         this.lastRandomUpdateID = lastRandomID;
      }

      public int getLastRandomUpdateID() {
         return this.lastRandomUpdateID;
      }

      public void setReferenceIDs(long referencedIDToUse, int updateIDToUse, Update cachedUpdate) {
         this.lastRandomUpdateID = updateIDToUse;
         this.lastRandomID = referencedIDToUse;
         this.lastRandomUpdate = cachedUpdate;
         if (Constants.VALIDATE_MODE) {
            this.validateProvidedUpdate(referencedIDToUse, updateIDToUse, cachedUpdate);
         }
      }

      private void validateProvidedUpdate(long referencedIDToUse, int updateIDToUse, Update cachedUpdate) {
         if (cachedUpdate != null && (cachedUpdate.getId() != referencedIDToUse || cachedUpdate.getUpdateID() != updateIDToUse)) {
            throw new GenerationException(
               "VALIDATION_MODE FATAL ERROR. A reference generator tried to set an ivalid update Object as reference source: referencedIDToUse:"
                  + referencedIDToUse
                  + " updateIDToUse:"
                  + updateIDToUse
                  + " "
                  + cachedUpdate
            );
         }
      }

      public void setReferenceIDs(Generator.LastValueCache foreigenCache) {
         this.lastRandomID = foreigenCache.lastRandomID;
         this.lastRandomUpdateID = foreigenCache.lastRandomUpdateID;
      }

      public void setReferenceIDs(Generator foreigenCache) {
         this.lastRandomID = foreigenCache.lastValueCache.lastRandomID;
         this.lastRandomUpdateID = foreigenCache.lastValueCache.lastRandomUpdateID;
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();
         sb.append(this.getClass().getSimpleName());
         sb.append(" of : ");
         sb.append(Generator.this.getNodeInfo());
         sb.append("\n ").append(this.getClass().getSimpleName());
         sb.append("{ id: ").append(this.id);
         sb.append(", updateID: ").append(this.updateID);
         sb.append(", lastRandomID: ").append(this.lastRandomID);
         sb.append(", lastRandomUpdateID: ").append(this.lastRandomUpdateID);
         sb.append(", value: '");
         if (this.value == null) {
            sb.append("null");
         } else {
            sb.append(this.value.toString());
         }

         sb.append("'");
         sb.append(", plainValue: '");
         if (this.plainValue == null) {
            sb.append("null");
         } else {
            sb.append(this.plainValue.toString());
         }

         sb.append("'");
         sb.append("\nupdateObject: ");
         if (this.updateObj != null) {
            sb.append(this.updateObj.toString());
         } else {
            sb.append("null");
         }

         sb.append('}');
         return sb.toString();
      }

      public Update getLastRandomUpdate() {
         return this.lastRandomUpdate;
      }
   }

   public abstract class ReferenceNodeParser extends AbstractParser<Generator> {
      public ReferenceNodeParser(boolean required, boolean used, String name, String desc, Generator parent) throws ConfigurationException {
         super(required, used, name, parent, desc, ReferenceIMPL.class);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         ReferenceIMPL reference = new ReferenceIMPL(this.getParserParent());
         reference.initStage1_parseConfig(node);

         try {
            Generator.this.addChild(reference);
         } catch (InvalidElementException var4) {
            this.error(this.getLastNode(), var4.getMessage(), var4);
         }

         this.retrieveParsedValue(reference);
      }

      protected abstract void retrieveParsedValue(ReferenceIMPL var1) throws XmlException;
   }
}
