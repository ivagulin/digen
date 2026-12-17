package pdgf.generator;

import java.util.List;
import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.NamedGeneratorNodeParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.NamedArrayList;
import pdgf.util.io.generator.Writeable;

public class ForGenerator extends Generator {
   private static final Logger log = Logger.getLogger(ForGenerator.class);
   private static final String NODE_PARSER_DO = "do";
   private static final String NODE_PARSER_i = "i";
   public static final String NODE_PARSER_staticValues = "staticValue";
   private static final String NODE_PARSER_sameChoiceAs_desc = "";
   private static final String ATTR_PARSER_RESULTS_ARRAY = "resultsToArray";
   private static final String ATTR_PARSER_RESULTS_ARRAY_DESC = "add each iteration result into an ArrayList";
   private static final String ATTR_PARSER_LIST_NAME = "listName";
   private static final String ATTR_PARSER_LIST_NAME_DESC = "name of result list. List will be of type "
      + NamedArrayList.class.getName()
      + " extends "
      + NamedArrayList.class.getSuperclass().getName()
      + " and has a getName() method which you can use in your custom output.";
   private String listName = null;
   private ReferenceIMPL sameChoiceAsReference;
   private Generator iterationCountGenerator = null;
   private Generator subGenerator = null;
   private boolean resultsToArray = true;
   private MakeAChoiceLastValueCache sameChoiceAsLVC;
   private ForGenerator.ForValueCache localLVC;
   private boolean sameChoiceAs;

   public ForGenerator() throws ConfigurationException {
      super(
         "Example: <field name=\"kung foo\" size=\"50\" type=\"VARCHAR\" >\r\n\t\t\t<gen_ForGenerator resultsToArray=\"true\">\r\n\t\t\t\t<i>\r\n\t\t\t\t\t<gen_LongGenerator>\r\n\t\t\t\t\t\t<min>1</min><max>3</max>\r\n\t\t\t\t\t</gen_LongGenerator>\r\n\t\t\t\t</i>\r\n\t\t\t\t<do>\r\n\t\t\t\t\t<gen_StaticValueGenerator><value>foo </value></gen_StaticValueGenerator>\r\n\t\t\t\t</do>\r\n\t\t\t</gen_ForGenerator>\r\n\t\t</field>"
      );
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

      this.localLVC = (ForGenerator.ForValueCache)this.getLastValueCache();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      int choice;
      if (this.sameChoiceAs) {
         this.sameChoiceAsReference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc);
         choice = this.sameChoiceAsLVC.getChoice();
      } else {
         this.runSubGenerator(this.iterationCountGenerator, rng, gc, currentFieldValue);
         if (currentFieldValue.getPlainValue() instanceof Number) {
            choice = ((Number)currentFieldValue.getPlainValue()).intValue();
         } else {
            this.notANumberError(currentFieldValue);
            choice = -1;
         }
      }

      this.localLVC.choice = choice;
      if (this.resultsToArray) {
         List<Object> results = new NamedArrayList<>(this.listName);

         for (int i = 0; i < choice; i++) {
            currentFieldValue.setPlainValue(i);
            this.runSubGenerator(this.subGenerator, rng, gc, currentFieldValue);
            Object val = currentFieldValue.getValue();
            if (val instanceof Writeable) {
               results.add(((Writeable)val).clone());
            } else if (val instanceof Number) {
               results.add(val);
            } else if (val instanceof List) {
               results.add(val);
            } else {
               val = val == null ? null : val.toString();
               results.add(val);
            }
         }

         currentFieldValue.setBothValues(results);
      } else {
         for (int ix = 0; ix < choice; ix++) {
            this.runSubGenerator(this.subGenerator, rng, gc, currentFieldValue);
         }
      }
   }

   private void notANumberError(FieldValueDTO currentFieldValue) throws XmlException {
      this.error("Sub generator " + this.subGenerator.getNodeInfo() + " did not conatain a number:" + currentFieldValue);
   }

   @Override
   public Generator.LastValueCache getNewLastValueCacheInstance() {
      return new ForGenerator.ForValueCache();
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(new BooleanParser(false, true, "resultsToArray", "add each iteration result into an ArrayList", this) {
         @Override
         public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
            ForGenerator.this.resultsToArray = theParsedValue;
         }
      });
      this.addNodeParser(new NamedGeneratorNodeParser(true, true, "do", "Contains generator node to n times as speciifed by <i> subgenerator", this) {
         @Override
         public void retrieveParsedValue(Generator parsedGen) {
            ForGenerator.this.subGenerator = parsedGen;
         }
      });
      this.addNodeParser(new NamedGeneratorNodeParser(true, true, "i", "Generator that specifies the iteration count", this) {
         @Override
         public void retrieveParsedValue(Generator parsedGen) {
            ForGenerator.this.iterationCountGenerator = parsedGen;
         }
      });
      this.addNodeParser(new Generator.ReferenceNodeParser(false, true, "sameChoiceAs", "", this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
            reference.setElementID("sameChoiceAs");
            ForGenerator.this.sameChoiceAsReference = reference;
            ForGenerator.this.getNodeParser("i").setRequired(false).setUsed(false);
         }
      });
      this.addAttrParser(new StringParser(false, true, "listName", ATTR_PARSER_LIST_NAME_DESC, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            ForGenerator.this.listName = value;
         }
      });
   }

   protected class ForValueCache extends Generator.LastValueCache implements MakeAChoiceLastValueCache {
      private int choice;

      @Override
      public int getChoice() {
         return this.choice;
      }

      public void setChoice(int choice) {
         this.choice = choice;
      }

      @Override
      public int getChoiceMax() {
         return Integer.MAX_VALUE;
      }
   }
}
