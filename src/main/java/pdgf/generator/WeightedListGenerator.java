package pdgf.generator;

import java.io.IOException;
import java.text.ParseException;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.StringParser;
import pdgf.distribution.WeightedList;
import pdgf.distribution.WeightedListStore;
import pdgf.generator.template.NextValueTemplate;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class WeightedListGenerator extends Generator {
   private static final String NODE_PARSER_sameChoiceAs_desc = "Another '"
      + WeightedListGenerator.class.getSimpleName()
      + " within the same table to pick his choice from. If specified, this generator does not decide upon the row in the weightedList on its own, but it uses the same choice as the referenced "
      + WeightedListGenerator.class.getSimpleName()
      + " made";
   public static final String NODE_PARSER_WEIGHETLIST_NAME = "list";
   public static final String NODE_PARSER_WEIGHETLIST_NAME_desc = "list";
   public static final String NODE_PARSER_VALUE_COLUMN = "valueColumn";
   public static final String NODE_PARSER_VALUE_COLUMN_desc = "";
   public static final String NODE_PARSER_WEIGHT_COLUMN = "weightColumn";
   public static final String NODE_PARSER_WEIGHT_COLUMN_desc = "";
   public static final String NODE_PARSER_FILE_NAME = "filename";
   public static final String NODE_PARSER_FILE_NAME_desc = "Example file:\n\n SIMPLE:\ncreate terminators;\r\nset types = (varchar);\r\nset weights = 1;\r\nadd (\".\": 10);\r\nadd (\"\\;\": 2);\r\nadd (\" --\": 1);\r\nadd (\":\": 1);\n\n\n Complex:-- fields\tweights (aliases in parens)\r\n-- =============\r\n-- 1: FIPS code\t(fips)\t\t1: uniform (uniform)\r\n-- 2: county name (name) \t\t2: population (population)\r\n-- 3: state abreviation (st)\t3: timezone weighting (tz)\r\n-- 4: full state name (state)\t4: in zone1 (tz90)\r\n-- 5: ZIP prefix (zone)\t\t5: in zone2 (tz9)\r\n-- 6: gmt offset (gmt)\t\t\t6 in zone3 (tz1)\r\n--\r\ncreate fips_county;\r\nset types = (int, varchar, varchar, varchar, varchar, int);\r\nset weights = 6; \r\nset names = (fips, county, st, state, zone, gmt:uniform, population, tz, tz90, tz9, tz1);\r\nadd (47187,\"Williamson County\", \"TN\", \"Tennesee\", \"3\", -5:1, 117569, 1387, 1, 0, 0);\r\nadd (46137,\"Ziebach County\", \"SD\", \"South Dakota\", \"5\", -6:1, 2176, 1148, 1, 0, 0);\r\nadd (01127,\"Walker County\", \"AL\", \"Alabama\", \"3\", -6:1, 71027, 1148, 1, 0, 0);\r\nadd (45039,\"Fairfield County\", \"SC\", \"South Carolina\", \"2\", -5:1, 22394, 1387, 1, 0, 0);\r\nadd (39139,\"Richland County\", \"OH\", \"Ohio\", \"4\", -5:1, 127342, 1387, 1, 0, 0);\r\nadd (22041,\"Franklin Parish\", \"LA\", \"Louisiana\", \"7\", -6:1, 22163, 1148, 1, 0, 0);\r\nadd (29061,\"Daviess County\", \"MO\", \"Mosourri\", \"6\", -6:1, 7842, 1148, 1, 0, 0);";
   private WeightedList wl;
   private String weightedListName;
   private String weightColumnName;
   private String valueColumnName;
   private int weightColumnID;
   private int valueColumnID;
   private String weightedListFileName;
   private boolean sameChoiceAs;
   private Reference sameChoiceAsReference;
   private MakeAChoiceLastValueCache sameChoiceAsLVC;
   private WeightedListGenerator.WeightedListLastValueCache localLVC;
   private WeightedListGenerator.WeightedListWriteable writeable;

   public WeightedListGenerator() throws ConfigurationException {
      super(
         "A dictionary with weights. example:Example file:\n\n SIMPLE:\ncreate terminators;\r\nset types = (varchar);\r\nset weights = 1;\r\nadd (\".\": 10);\r\nadd (\"\\;\": 2);\r\nadd (\" --\": 1);\r\nadd (\":\": 1);\n\n\n Complex:-- fields\tweights (aliases in parens)\r\n-- =============\r\n-- 1: FIPS code\t(fips)\t\t1: uniform (uniform)\r\n-- 2: county name (name) \t\t2: population (population)\r\n-- 3: state abreviation (st)\t3: timezone weighting (tz)\r\n-- 4: full state name (state)\t4: in zone1 (tz90)\r\n-- 5: ZIP prefix (zone)\t\t5: in zone2 (tz9)\r\n-- 6: gmt offset (gmt)\t\t\t6 in zone3 (tz1)\r\n--\r\ncreate fips_county;\r\nset types = (int, varchar, varchar, varchar, varchar, int);\r\nset weights = 6; \r\nset names = (fips, county, st, state, zone, gmt:uniform, population, tz, tz90, tz9, tz1);\r\nadd (47187,\"Williamson County\", \"TN\", \"Tennesee\", \"3\", -5:1, 117569, 1387, 1, 0, 0);\r\nadd (46137,\"Ziebach County\", \"SD\", \"South Dakota\", \"5\", -6:1, 2176, 1148, 1, 0, 0);\r\nadd (01127,\"Walker County\", \"AL\", \"Alabama\", \"3\", -6:1, 71027, 1148, 1, 0, 0);\r\nadd (45039,\"Fairfield County\", \"SC\", \"South Carolina\", \"2\", -5:1, 22394, 1387, 1, 0, 0);\r\nadd (39139,\"Richland County\", \"OH\", \"Ohio\", \"4\", -5:1, 127342, 1387, 1, 0, 0);\r\nadd (22041,\"Franklin Parish\", \"LA\", \"Louisiana\", \"7\", -6:1, 22163, 1148, 1, 0, 0);\r\nadd (29061,\"Daviess County\", \"MO\", \"Mosourri\", \"6\", -6:1, 7842, 1148, 1, 0, 0);"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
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

      this.localLVC = (WeightedListGenerator.WeightedListLastValueCache)this.getLastValueCache();
      this.wl = WeightedListStore.instance().getWeightedList(this.weightedListName);
      if (this.wl == null) {
         this.error(
            this.getAttrParser("list").getLastNode(),
            "Weighted List '"
               + this.weightedListName
               + "' does not exist. Please specify a weighted list file contain such a list. You can do this by adding a <"
               + "filename"
               + "> node."
         );
      }

      try {
         this.weightColumnID = (int)this.evaluateStringToLong(this.weightColumnName);
      } catch (ParseException var4) {
         this.weightColumnID = this.wl.getWeightIDForName(this.weightColumnName);
         if (this.weightColumnID < 0) {
            this.error(
               this.getAttrParser("weightColumn").getLastNode(),
               "Weight column  '"
                  + this.weightColumnName
                  + "' does not exist in weighted list '"
                  + this.weightedListName
                  + "' "
                  + WeightedListStore.instance().getSourceFileForWLKey(this.weightedListFileName)
            );
         }
      }

      try {
         this.valueColumnID = (int)this.evaluateStringToLong(this.valueColumnName);
      } catch (ParseException var3) {
         this.valueColumnID = this.wl.getValueIDForName(this.valueColumnName);
         if (this.valueColumnID < 0) {
            this.error(
               this.getAttrParser("valueColumn").getLastNode(),
               "Value column  '"
                  + this.valueColumnName
                  + "' does not exist in weighted list '"
                  + this.weightedListName
                  + "' "
                  + WeightedListStore.instance().getSourceFileForWLKey(this.weightedListFileName)
            );
         }
      }

      this.writeable = new WeightedListGenerator.WeightedListWriteable(this.wl, this.valueColumnID);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      int choice;
      if (this.sameChoiceAs) {
         this.sameChoiceAsReference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc);
         choice = this.sameChoiceAsLVC.getChoice();
      } else {
         choice = this.wl.getWeighted(this.weightColumnID, rng);
      }

      this.localLVC.lastWeightedListChoice = choice;
      currentFieldValue.setBothValues(this.writeable.setValue(choice));
   }

   @Override
   public Generator.LastValueCache getNewLastValueCacheInstance() {
      return new WeightedListGenerator.WeightedListLastValueCache();
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(
         new StringParser<WeightedListGenerator>(
            false,
            true,
            "filename",
            "Example file:\n\n SIMPLE:\ncreate terminators;\r\nset types = (varchar);\r\nset weights = 1;\r\nadd (\".\": 10);\r\nadd (\"\\;\": 2);\r\nadd (\" --\": 1);\r\nadd (\":\": 1);\n\n\n Complex:-- fields\tweights (aliases in parens)\r\n-- =============\r\n-- 1: FIPS code\t(fips)\t\t1: uniform (uniform)\r\n-- 2: county name (name) \t\t2: population (population)\r\n-- 3: state abreviation (st)\t3: timezone weighting (tz)\r\n-- 4: full state name (state)\t4: in zone1 (tz90)\r\n-- 5: ZIP prefix (zone)\t\t5: in zone2 (tz9)\r\n-- 6: gmt offset (gmt)\t\t\t6 in zone3 (tz1)\r\n--\r\ncreate fips_county;\r\nset types = (int, varchar, varchar, varchar, varchar, int);\r\nset weights = 6; \r\nset names = (fips, county, st, state, zone, gmt:uniform, population, tz, tz90, tz9, tz1);\r\nadd (47187,\"Williamson County\", \"TN\", \"Tennesee\", \"3\", -5:1, 117569, 1387, 1, 0, 0);\r\nadd (46137,\"Ziebach County\", \"SD\", \"South Dakota\", \"5\", -6:1, 2176, 1148, 1, 0, 0);\r\nadd (01127,\"Walker County\", \"AL\", \"Alabama\", \"3\", -6:1, 71027, 1148, 1, 0, 0);\r\nadd (45039,\"Fairfield County\", \"SC\", \"South Carolina\", \"2\", -5:1, 22394, 1387, 1, 0, 0);\r\nadd (39139,\"Richland County\", \"OH\", \"Ohio\", \"4\", -5:1, 127342, 1387, 1, 0, 0);\r\nadd (22041,\"Franklin Parish\", \"LA\", \"Louisiana\", \"7\", -6:1, 22163, 1148, 1, 0, 0);\r\nadd (29061,\"Daviess County\", \"MO\", \"Mosourri\", \"6\", -6:1, 7842, 1148, 1, 0, 0);",
            this
         ) {
            @Override
            public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
               try {
                  WeightedListGenerator.this.weightedListFileName = value;
                  WeightedListStore.instance().parse(value);
               } catch (IOException var3) {
                  this.error(var3);
               }
            }
         }
      );
      this.addAttrParser(new StringParser<WeightedListGenerator>(true, true, "valueColumn", "", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            WeightedListGenerator.this.valueColumnName = value;
         }
      });
      this.addAttrParser(new StringParser<WeightedListGenerator>(true, true, "weightColumn", "", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            WeightedListGenerator.this.weightColumnName = value;
         }
      });
      this.addAttrParser(new StringParser<WeightedListGenerator>(true, true, "list", "list", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            WeightedListGenerator.this.weightedListName = value;
         }
      });
      this.addNodeParser(new Generator.ReferenceNodeParser(false, true, "sameChoiceAs", NODE_PARSER_sameChoiceAs_desc, this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
            reference.setElementID("sameChoiceAs");
            WeightedListGenerator.this.sameChoiceAsReference = reference;
         }
      });
   }

   private class TemplateTester extends NextValueTemplate {
      @Override
      public void getValue(AbstractPDGFRandom rng, FieldValueDTO fvdto, GenerationContext gc) throws Exception {
         WeightedListGenerator.WeightedListWriteable w = (WeightedListGenerator.WeightedListWriteable)this.generator(0, rng, gc, fvdto).getValue();
         long plainWeight = WeightedListGenerator.this.writeable.getWl().getPlainWeightValue(1, w.getChoice());
         if (plainWeight == 0L) {
            fvdto.setBothValues(this.generator(1, rng, gc, fvdto));
         } else {
            fvdto.setBothValues(this.generator(2, rng, gc, fvdto));
         }
      }
   }

   protected class WeightedListLastValueCache extends Generator.LastValueCache implements MakeAChoiceLastValueCache {
      private int lastWeightedListChoice;

      @Override
      public int getChoice() {
         return this.lastWeightedListChoice;
      }

      public void setLastWeightedListChoice(int lastWeightedListChoice) {
         this.lastWeightedListChoice = lastWeightedListChoice;
      }

      @Override
      public int getChoiceMax() {
         return WeightedListGenerator.this.wl.getWeightSize(0);
      }
   }

   public static class WeightedListWriteable {
      private int valueColumnID;
      private int choice;
      private WeightedList wl;

      public WeightedListWriteable(WeightedList wl2, int valueColumnID) {
         this.wl = wl2;
         this.valueColumnID = valueColumnID;
      }

      public int getValueColumnID() {
         return this.valueColumnID;
      }

      public void setValueColumnID(int valueColumnID) {
         this.valueColumnID = valueColumnID;
      }

      public int getChoice() {
         return this.choice;
      }

      public void setChoice(int choice) {
         this.choice = choice;
      }

      public WeightedList getWl() {
         return this.wl;
      }

      public void setWl(WeightedList wl) {
         this.wl = wl;
      }

      public WeightedListGenerator.WeightedListWriteable setValue(int choice) {
         this.choice = choice;
         return this;
      }

      @Override
      public String toString() {
         return this.wl.getValue(this.valueColumnID, this.choice).toString();
      }
   }
}
