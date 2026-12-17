package pdgf.generator;

import java.text.ParseException;
import java.util.ArrayList;
import org.w3c.dom.DOMException;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.distribution.WeightedList;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.ElementFactory;

public class ProbabilityGenerator extends Generator {
   private static final boolean USE_WEIGHTED_LIST_IMPLEMENTATION = false;
   public static final String NODE_PARSER_probability = "probability";
   private static final String NODE_PARSER_sameChoiceAs_desc = "Uses the same choice as the given ProbabilityGenerator";
   private static final String NODE_PARSER_chunkSize = "chunkSize";
   private static final String NODE_PARSER_chunkSize_desc = "Sets a chunk size (useful when disableRng is used)";
   private static final String NODE_PARSER_noRng = "disableRng";
   private static final String NODE_PARSER_noRng_desc = "If this is true, random mixing of values will be disabled. The values will be generated in the order specified in the xml (in relation to the current ID).";
   private ArrayList<Double> probabilitiesList = new ArrayList<>();
   private double[] probabilities;
   private double[] probabilities_sum;
   protected ArrayList<Generator> generatorList = new ArrayList<>();
   protected Generator[] subGenerators;
   protected Generator.LastValueCache[] subGeneratorGenCaches;
   protected boolean sameChoiceAs;
   protected Reference sameChoiceAsReference;
   protected MakeAChoiceLastValueCache sameChoiceAsLVC;
   protected ProbabilityGenerator.ProbabilityLastValueCache localLVC;
   protected WeightedList.WeightedListChooserStrategy weightedChooser;
   private boolean disabledRng = false;
   private long[] idSegments;
   private long chunkSize;
   private boolean usingChunkSize = false;

   public ProbabilityGenerator() throws ConfigurationException {
      super("Runs generators with a certain probability");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.sameChoiceAsReference != null) {
         if (this.sameChoiceAsReference.getReferencedGenerator().getLastValueCache() instanceof MakeAChoiceLastValueCache) {
            this.sameChoiceAs = true;
            this.sameChoiceAsReference.getRefField().getGenerator().enableLastValueCache();
            this.sameChoiceAsReference.getReferencedGenerator().enableLastValueCache();
            this.sameChoiceAsLVC = (MakeAChoiceLastValueCache)this.sameChoiceAsReference.getReferencedGenerator().getLastValueCache();
         } else {
            this.error(
               "sameChoiceAs reference target -> '"
                  + this.sameChoiceAsReference.getReferencedGenerator().getNodeInfo()
                  + " is not a generator that supports sharing choices"
            );
         }
      }

      this.localLVC = (ProbabilityGenerator.ProbabilityLastValueCache)this.getLastValueCache();
      if (this.generatorList == null || this.generatorList.size() < 1) {
         this.error("No generators in <probability> nodes found.");
      }

      this.subGenerators = new Generator[this.generatorList.size()];
      this.probabilities = new double[this.probabilitiesList.size()];
      this.probabilities_sum = new double[this.probabilitiesList.size()];
      if (this.getProject().isClone()) {
         ProbabilityGenerator that = (ProbabilityGenerator)this.getCloneSource();
         this.weightedChooser = that.weightedChooser;
         this.probabilities_sum = that.probabilities_sum;
         this.probabilities = that.probabilities;
      } else {
         double sum = 0.0;
         int pos = 0;

         for (double prob : this.probabilitiesList) {
            sum += prob;
            this.probabilities[pos] = prob;
            this.probabilities_sum[pos] = sum;
            pos++;
         }

         if (!NumberUtils.compareDoubleWithPrecision(1.0, sum)) {
            this.error("The given probabilities do not sum up to 1.0 but to " + sum);
         }

         this.probabilitiesList = null;
      }

      this.subGeneratorGenCaches = new Generator.LastValueCache[this.subGenerators.length];

      for (int i = 0; i < this.subGenerators.length; i++) {
         Generator gen = this.generatorList.get(i);
         this.subGenerators[i] = gen;
         this.subGeneratorGenCaches[i] = gen.getLastValueCache();
      }

      if (this.disabledRng) {
         if (!this.usingChunkSize) {
            Table table = this.getParentField().getParent();
            if (table.isIncrementalUpdate()) {
               this.chunkSize = table.getUpdateBlackBox().getMaxID(table.getUpdateBlackBox().getLastUpdateID());
            } else {
               this.chunkSize = table.getSize();
            }
         }

         this.idSegments = new long[this.probabilities_sum.length];

         for (int i = 0; i < this.probabilities_sum.length; i++) {
            double result = this.probabilities_sum[i] * this.chunkSize;
            this.idSegments[i] = Math.round(result);
         }
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      int choice;
      if (this.sameChoiceAs) {
         this.sameChoiceAsReference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc);
         choice = this.sameChoiceAsLVC.getChoice();
         if (choice >= this.subGenerators.length) {
            this.choiceError(choice);
         }
      } else {
         choice = this.newChoice(rng, gc);
      }

      this.localLVC.setLastProbabilityChoice(choice);
      this.runSubGenerator(this.subGenerators[choice], rng, gc, currentFieldValue);
   }

   public double getProbability(int idx) {
      return this.probabilities[idx];
   }

   private int newChoice(AbstractPDGFRandom rng, GenerationContext gc) throws XmlException {
      if (this.disabledRng) {
         long idToUse = gc.getID();
         if (this.usingChunkSize) {
            idToUse %= this.chunkSize;
         }

         for (int i = 0; i < this.idSegments.length; i++) {
            if (idToUse < this.idSegments[i]) {
               return i;
            }
         }
      } else {
         double randomValue = rng.nextDouble();
         double tmp = 0.0;

         for (int ix = 0; ix < this.probabilities_sum.length; ix++) {
            tmp = this.probabilities_sum[ix];
            if (randomValue < tmp) {
               return ix;
            }
         }
      }

      return -1;
   }

   public void choiceError(int lastProbabilityChoice) throws XmlException {
      this.error(
         "Error in <sameChoiceAs> function. This generator has only "
            + this.subGenerators.length
            + " subgenerators defined, but generator '"
            + (lastProbabilityChoice + 1)
            + "' was chosen to be run. The referenced generator: '"
            + this.sameChoiceAsReference.getReferencedGenerator().getNodeInfo()
            + "' seems to have another amount of generators to choose from: subgenerators["
            + ((ProbabilityGenerator)this.sameChoiceAsReference.getReferencedGenerator()).subGenerators.length
            + "]"
      );
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new ProbabilityGenerator.ProbabilityNodeParser(true, true, this));
      this.addNodeParser(new Generator.ReferenceNodeParser(false, true, "sameChoiceAs", "Uses the same choice as the given ProbabilityGenerator", this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
            reference.setElementID("sameChoiceAs");
            ProbabilityGenerator.this.sameChoiceAsReference = reference;
         }
      });
      this.addNodeParser(new LongParser(1L, Long.MAX_VALUE, false, true, "chunkSize", "Sets a chunk size (useful when disableRng is used)", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            ProbabilityGenerator.this.usingChunkSize = true;
            ProbabilityGenerator.this.chunkSize = theParsedValue;
         }
      });
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "disableRng",
            "If this is true, random mixing of values will be disabled. The values will be generated in the order specified in the xml (in relation to the current ID).",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               ProbabilityGenerator.this.disabledRng = value;
            }
         }
      );
   }

   @Override
   public Generator.LastValueCache getNewLastValueCacheInstance() {
      return new ProbabilityGenerator.ProbabilityLastValueCache();
   }

   protected class ProbabilityLastValueCache extends Generator.LastValueCache implements MakeAChoiceLastValueCache {
      private int lastProbabilityChoice;

      @Override
      public int getChoice() {
         return this.lastProbabilityChoice;
      }

      public void setLastProbabilityChoice(int lastProbabilityChoice) {
         this.lastProbabilityChoice = lastProbabilityChoice;
      }

      @Override
      public int getChoiceMax() {
         return ProbabilityGenerator.this.probabilities_sum.length;
      }
   }

   protected class ProbabilityNodeParser extends AbstractParser {
      public ProbabilityNodeParser(boolean required, boolean used, ProbabilityGenerator parent) throws ConfigurationException {
         super(required, used, "probability", parent, "Run given generator with the given probability", Generator.class);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         try {
            ProbabilityGenerator.this.probabilitiesList.add(ProbabilityGenerator.this.evaluateStringToDouble(XMLUtil.getXmlNodeAttributeValue(node, "value")));
         } catch (DOMException var7) {
            this.error(node, "", var7);
         } catch (ParseException var8) {
            this.error(node, "", var8);
         }

         NodeList childNodes = node.getChildNodes();
         Node child = null;
         String childName = "";

         for (int i = 0; i < childNodes.getLength(); i++) {
            child = childNodes.item(i);
            childName = child.getNodeName();
            if (childName.startsWith("gen")) {
               Generator gen = ElementFactory.instance().getElementInstance(child, Generator.class, this.getParserParent());
               ProbabilityGenerator.this.generatorList.add(gen);
               return;
            }
         }

         this.error("No <gen_ > node found");
      }
   }
}
