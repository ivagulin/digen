package pdgf.generator;

import java.util.List;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.NamedArrayList;
import pdgf.util.io.generator.Writeable;

public class BuildListGenerator extends Generator {
   public static final String ATTR_PARSER_FLATEN_SUB_LISTS = "flattenSubList";
   public static final String ATTR_PARSER_FLATEN_SUB_LISTS_DESC = "if a sub-generator contains a list. Add its elements instead of the list itself";
   public static final String ATTR_PARSER_LIST_NAME = "listName";
   public static final String ATTR_PARSER_LIST_NAME_DESC = "name of list. List will be of type "
      + NamedArrayList.class.getName()
      + " extends "
      + NamedArrayList.class.getSuperclass().getName()
      + " and has a getName() method which you can use in your custom output.";
   private String listName = null;
   private int numberOfSubgenerators;
   private boolean flattenSubLists = false;

   public BuildListGenerator() throws ConfigurationException {
      super(
         "Aggregates Sub-Generator values into a List. Has the option to unify multiple Sub-Generator into one(See attribute: flattenSubList). This generator returns: List<Object>. Beware: Most \"default\" output plugins are not aware of 'Lists' and just call toString() on the list!"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.numberOfSubgenerators = this.getNumberOfSubGenerators();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      NamedArrayList<Object> resultArray = new NamedArrayList<>(this.listName);

      for (int i = 0; i < this.numberOfSubgenerators; i++) {
         this.runSubGenerator(i, rng, gc, currentFieldValue);
         Object value = currentFieldValue.getValue();
         if (this.flattenSubLists && value instanceof List) {
            resultArray.addAll((List)value);
         } else {
            if (value instanceof Writeable) {
               value = ((Writeable)value).clone();
            } else if (!(value instanceof Number)) {
               value = value == null ? null : value.toString();
            }

            resultArray.add(value, this.getSubGenerators()[i].getElementID());
         }
      }

      currentFieldValue.setBothValues(resultArray);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(1, Integer.MAX_VALUE);
      this.addAttrParser(new BooleanParser(false, true, "flattenSubList", "flattenSubList", this) {
         @Override
         public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
            BuildListGenerator.this.flattenSubLists = true;
         }
      });
      this.addAttrParser(new StringParser(false, true, "listName", ATTR_PARSER_LIST_NAME_DESC, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            BuildListGenerator.this.listName = value;
         }
      });
   }
}
