package pdgf.generator;

import java.io.IOException;
import java.text.ParseException;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.distribution.WeightedList;
import pdgf.distribution.WeightedListStore;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class WeightedSubListGenerator extends Generator {
   private static final String NODE_PARSER_sameChoiceAs_desc = "Another '"
      + WeightedSubListGenerator.class.getSimpleName()
      + " within the same table to pick his choice from. If specified, this generator does not decide upon the row in the weightedList on its own, but it uses the same choice as the referenced "
      + WeightedSubListGenerator.class.getSimpleName()
      + " made";
   public static final String NODE_PARSER_WEIGHETLIST_SCA_NAME = "sameChoiceAsList";
   public static final String NODE_PARSER_WEIGHETLIST_NAME_desc = "list";
   public static final String NODE_PARSER_VALUE_COLUMN = "valueColumn";
   public static final String NODE_PARSER_VALUE_COLUMN_SCA = "sameChoiceAsValueColumn";
   public static final String NODE_PARSER_VALUE_COLUMN_desc = "";
   public static final String NODE_PARSER_WEIGHT_COLUMN = "weightColumn";
   public static final String NODE_PARSER_WEIGHT_COLUMN_desc = "";
   public static final String NODE_PARSER_FILE_NAME = "filename";
   public static final String NODE_PARSER_FILE_NAME_desc = "Example file:\n\n SIMPLE:\ncreate terminators;\r\nset types = (varchar);\r\nset weights = 1;\r\nadd (\".\": 10);\r\nadd (\"\\;\": 2);\r\nadd (\" --\": 1);\r\nadd (\":\": 1);\n\n\n Complex:-- fields\tweights (aliases in parens)\r\n-- =============\r\n-- 1: FIPS code\t(fips)\t\t1: uniform (uniform)\r\n-- 2: county name (name) \t\t2: population (population)\r\n-- 3: state abreviation (st)\t3: timezone weighting (tz)\r\n-- 4: full state name (state)\t4: in zone1 (tz90)\r\n-- 5: ZIP prefix (zone)\t\t5: in zone2 (tz9)\r\n-- 6: gmt offset (gmt)\t\t\t6 in zone3 (tz1)\r\n--\r\ncreate fips_county;\r\nset types = (int, varchar, varchar, varchar, varchar, int);\r\nset weights = 6; \r\nset names = (fips, county, st, state, zone, gmt:uniform, population, tz, tz90, tz9, tz1);\r\nadd (47187,\"Williamson County\", \"TN\", \"Tennesee\", \"3\", -5:1, 117569, 1387, 1, 0, 0);\r\nadd (46137,\"Ziebach County\", \"SD\", \"South Dakota\", \"5\", -6:1, 2176, 1148, 1, 0, 0);\r\nadd (01127,\"Walker County\", \"AL\", \"Alabama\", \"3\", -6:1, 71027, 1148, 1, 0, 0);\r\nadd (45039,\"Fairfield County\", \"SC\", \"South Carolina\", \"2\", -5:1, 22394, 1387, 1, 0, 0);\r\nadd (39139,\"Richland County\", \"OH\", \"Ohio\", \"4\", -5:1, 127342, 1387, 1, 0, 0);\r\nadd (22041,\"Franklin Parish\", \"LA\", \"Louisiana\", \"7\", -6:1, 22163, 1148, 1, 0, 0);\r\nadd (29061,\"Daviess County\", \"MO\", \"Mosourri\", \"6\", -6:1, 7842, 1148, 1, 0, 0);";
   private String weightedListFileName;
   private WeightedList sameChoiceAsWl;
   private String sameChoiceAsListName;
   private int sameChoiceAsValueColumnID;
   private String sameChoiceAsValueColumnName;
   private int weightColumnID;
   private int valueColumnID;
   private Reference sameChoiceAsReference;
   private MakeAChoiceLastValueCache sameChoiceAsLVC;
   private WeightedSubListGenerator.WeightedListLastValueCache localLVC;
   private WeightedListGenerator.WeightedListWriteable writeable;

   public WeightedSubListGenerator() throws ConfigurationException {
      super(
         "A dictionary with weights. example:Example file:\n\n SIMPLE:\ncreate terminators;\r\nset types = (varchar);\r\nset weights = 1;\r\nadd (\".\": 10);\r\nadd (\"\\;\": 2);\r\nadd (\" --\": 1);\r\nadd (\":\": 1);\n\n\n Complex:-- fields\tweights (aliases in parens)\r\n-- =============\r\n-- 1: FIPS code\t(fips)\t\t1: uniform (uniform)\r\n-- 2: county name (name) \t\t2: population (population)\r\n-- 3: state abreviation (st)\t3: timezone weighting (tz)\r\n-- 4: full state name (state)\t4: in zone1 (tz90)\r\n-- 5: ZIP prefix (zone)\t\t5: in zone2 (tz9)\r\n-- 6: gmt offset (gmt)\t\t\t6 in zone3 (tz1)\r\n--\r\ncreate fips_county;\r\nset types = (int, varchar, varchar, varchar, varchar, int);\r\nset weights = 6; \r\nset names = (fips, county, st, state, zone, gmt:uniform, population, tz, tz90, tz9, tz1);\r\nadd (47187,\"Williamson County\", \"TN\", \"Tennesee\", \"3\", -5:1, 117569, 1387, 1, 0, 0);\r\nadd (46137,\"Ziebach County\", \"SD\", \"South Dakota\", \"5\", -6:1, 2176, 1148, 1, 0, 0);\r\nadd (01127,\"Walker County\", \"AL\", \"Alabama\", \"3\", -6:1, 71027, 1148, 1, 0, 0);\r\nadd (45039,\"Fairfield County\", \"SC\", \"South Carolina\", \"2\", -5:1, 22394, 1387, 1, 0, 0);\r\nadd (39139,\"Richland County\", \"OH\", \"Ohio\", \"4\", -5:1, 127342, 1387, 1, 0, 0);\r\nadd (22041,\"Franklin Parish\", \"LA\", \"Louisiana\", \"7\", -6:1, 22163, 1148, 1, 0, 0);\r\nadd (29061,\"Daviess County\", \"MO\", \"Mosourri\", \"6\", -6:1, 7842, 1148, 1, 0, 0);"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.sameChoiceAsReference != null) {
         if (this.sameChoiceAsReference.getReferencedGenerator().getLastValueCache() instanceof MakeAChoiceLastValueCache) {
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

      this.localLVC = (WeightedSubListGenerator.WeightedListLastValueCache)this.getLastValueCache();
      this.sameChoiceAsWl = WeightedListStore.instance().getWeightedList(this.sameChoiceAsListName);
      if (this.sameChoiceAsWl == null) {
         this.error(
            this.getAttrParser("sameChoiceAsList").getLastNode(),
            "Weighted List '"
               + this.sameChoiceAsListName
               + "' does not exist. Please specify a weighted list file contain such a list. You can do this by adding a <"
               + "filename"
               + "> node."
         );
      }

      try {
         this.sameChoiceAsValueColumnID = (int)this.evaluateStringToLong(this.sameChoiceAsValueColumnName);
      } catch (ParseException var3) {
         this.sameChoiceAsValueColumnID = this.sameChoiceAsWl.getValueIDForName(this.sameChoiceAsValueColumnName);
         if (this.sameChoiceAsValueColumnID < 0) {
            this.error(
               this.getAttrParser("sameChoiceAsValueColumn").getLastNode(),
               "Value column  '"
                  + this.sameChoiceAsValueColumnName
                  + "' does not exist in weighted list '"
                  + this.sameChoiceAsListName
                  + "' "
                  + WeightedListStore.instance().getSourceFileForWLKey(this.weightedListFileName)
            );
         }
      }

      this.writeable = new WeightedListGenerator.WeightedListWriteable(this.sameChoiceAsWl, this.valueColumnID);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      this.sameChoiceAsReference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc);
      int foreignChoice = this.sameChoiceAsLVC.getChoice();
      this.localLVC.lastWeightedListChoice = foreignChoice;
      Object c = this.sameChoiceAsWl.getValue(this.sameChoiceAsValueColumnID, foreignChoice);
      if (c instanceof String) {
         WeightedList subList = WeightedListStore.instance().getWeightedList((String)c);
         int subChoice = subList.getWeighted(this.weightColumnID, rng);
         this.localLVC.lastWeightedListChoice = subChoice;
         currentFieldValue.setBothValues(this.writeable.setValue(subChoice));
      } else {
         this.invalidChoiceError(c);
      }
   }

   private void invalidChoiceError(Object c) throws XmlException {
      this.error("Failed to retrieve sublist '" + c + "'");
   }

   @Override
   public Generator.LastValueCache getNewLastValueCacheInstance() {
      return new WeightedSubListGenerator.WeightedListLastValueCache();
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(
         new StringParser<WeightedSubListGenerator>(
            false,
            true,
            "filename",
            "Example file:\n\n SIMPLE:\ncreate terminators;\r\nset types = (varchar);\r\nset weights = 1;\r\nadd (\".\": 10);\r\nadd (\"\\;\": 2);\r\nadd (\" --\": 1);\r\nadd (\":\": 1);\n\n\n Complex:-- fields\tweights (aliases in parens)\r\n-- =============\r\n-- 1: FIPS code\t(fips)\t\t1: uniform (uniform)\r\n-- 2: county name (name) \t\t2: population (population)\r\n-- 3: state abreviation (st)\t3: timezone weighting (tz)\r\n-- 4: full state name (state)\t4: in zone1 (tz90)\r\n-- 5: ZIP prefix (zone)\t\t5: in zone2 (tz9)\r\n-- 6: gmt offset (gmt)\t\t\t6 in zone3 (tz1)\r\n--\r\ncreate fips_county;\r\nset types = (int, varchar, varchar, varchar, varchar, int);\r\nset weights = 6; \r\nset names = (fips, county, st, state, zone, gmt:uniform, population, tz, tz90, tz9, tz1);\r\nadd (47187,\"Williamson County\", \"TN\", \"Tennesee\", \"3\", -5:1, 117569, 1387, 1, 0, 0);\r\nadd (46137,\"Ziebach County\", \"SD\", \"South Dakota\", \"5\", -6:1, 2176, 1148, 1, 0, 0);\r\nadd (01127,\"Walker County\", \"AL\", \"Alabama\", \"3\", -6:1, 71027, 1148, 1, 0, 0);\r\nadd (45039,\"Fairfield County\", \"SC\", \"South Carolina\", \"2\", -5:1, 22394, 1387, 1, 0, 0);\r\nadd (39139,\"Richland County\", \"OH\", \"Ohio\", \"4\", -5:1, 127342, 1387, 1, 0, 0);\r\nadd (22041,\"Franklin Parish\", \"LA\", \"Louisiana\", \"7\", -6:1, 22163, 1148, 1, 0, 0);\r\nadd (29061,\"Daviess County\", \"MO\", \"Mosourri\", \"6\", -6:1, 7842, 1148, 1, 0, 0);",
            this
         ) {
            @Override
            public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
               try {
                  WeightedSubListGenerator.this.weightedListFileName = value;
                  WeightedListStore.instance().parse(value);
               } catch (IOException var3) {
                  this.error(var3);
               }
            }
         }
      );
      this.addAttrParser(new LongParser<WeightedSubListGenerator>(0L, 2147483647L, true, true, "weightColumn", "", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            WeightedSubListGenerator.this.weightColumnID = (int)theParsedValue;
         }
      });
      this.addAttrParser(new LongParser<WeightedSubListGenerator>(0L, 2147483647L, true, true, "valueColumn", "", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            WeightedSubListGenerator.this.valueColumnID = (int)theParsedValue;
         }
      });
      this.addNodeParser(new Generator.ReferenceNodeParser(true, true, "sameChoiceAs", NODE_PARSER_sameChoiceAs_desc, this) {
         @Override
         protected void retrieveParsedValue(ReferenceIMPL reference) throws XmlException {
            reference.setElementID("sameChoiceAs");
            WeightedSubListGenerator.this.sameChoiceAsReference = reference;
         }
      });
      this.addAttrParser(new StringParser<WeightedSubListGenerator>(true, true, "sameChoiceAsValueColumn", "", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            WeightedSubListGenerator.this.sameChoiceAsValueColumnName = value;
         }
      });
      this.addAttrParser(new StringParser<WeightedSubListGenerator>(true, true, "sameChoiceAsList", "list", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            WeightedSubListGenerator.this.sameChoiceAsListName = value;
         }
      });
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
         return WeightedSubListGenerator.this.sameChoiceAsWl.getWeightSize(0);
      }
   }
}
