package pdgf.generator;

import java.util.ArrayList;
import java.util.List;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.io.generator.NamedArrayList;
import pdgf.util.io.generator.Writeable;

public class ExtendedFormulaGenerator extends FormulaGenerator {
   private static final String ATTR_PARSER_LIST_NAME = "listName";
   private static final String ATTR_PARSER_LIST_NAME_DESC = "name of list. List will be of type "
      + NamedArrayList.class.getName()
      + " extends "
      + NamedArrayList.class.getSuperclass().getName()
      + " and has a getName() method which you can use in your custom output.";
   private String listName = null;
   private boolean listPresent = false;

   public ExtendedFormulaGenerator() throws ConfigurationException {
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      super.initialize(workers);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws CycleException, Exception {
      double[] operands = null;
      int numberOfSubGens = this.numberOfSubGens;
      List<Object> generatedValues = new ArrayList<>();
      List<Integer> listOperandIndex = new ArrayList<>();
      if (numberOfSubGens > 0) {
         operands = new double[numberOfSubGens];

         for (int i = 0; i < numberOfSubGens; i++) {
            this.runSubGenerator(i, rng, gc, currentFieldValue);
            Object generatedValue = currentFieldValue.getPlainValue();
            generatedValues.add(generatedValue);
            if (generatedValue instanceof List) {
               this.listPresent = true;
               listOperandIndex.add(i);
            }

            operands[i] = this.toNumber(generatedValue, i);
         }
      }

      if (this.listPresent) {
         NamedArrayList<Object> resultList = new NamedArrayList<>(this.listName);
         int listSize = ((List)generatedValues.get(listOperandIndex.get(0))).size();

         for (int i = 1; i < listOperandIndex.size(); i++) {
            if (((List)generatedValues.get(listOperandIndex.get(i))).size() != listSize) {
               this.error("List sizes must match");
            }
         }

         for (int j = 0; j < listSize; j++) {
            for (int ix = 0; ix < listOperandIndex.size(); ix++) {
               int currentIndex = listOperandIndex.get(ix);
               List currentList = (List)generatedValues.get(currentIndex);
               Object currentItemFromList = currentList.get(j);
               double currentValue = 0.0;
               if (currentItemFromList instanceof Number) {
                  currentValue = ((Number)currentItemFromList).doubleValue();
               } else if (currentItemFromList == null) {
                  this.error("Cannot process null value");
               } else {
                  this.error("Only numbers are supported");
               }

               operands[currentIndex] = currentValue;
            }

            double result = this.formulaEvaluator.getValue(rng, this, gc, operands, this.properties);
            this.setResult(result, currentFieldValue);
            Object resultWritable = currentFieldValue.getPlainValue();
            if (resultWritable instanceof Writeable) {
               resultList.add(((Writeable)resultWritable).clone());
            } else {
               resultWritable = resultWritable == null ? null : resultWritable.toString();
               resultList.add(resultWritable);
            }
         }

         currentFieldValue.setBothValues(resultList);
      } else {
         double result = this.formulaEvaluator.getValue(rng, this, gc, operands, this.properties);
         this.setResult(result, currentFieldValue);
      }
   }

   @Override
   protected double toNumber(Object generatedValue, int i) {
      return generatedValue instanceof List ? Double.NaN : super.toNumber(generatedValue, i);
   }

   @Override
   protected void _initStage0_configParsers() throws ConfigurationException {
      super._initStage0_configParsers();
      this.addAttrParser(new StringParser(false, true, "listName", ATTR_PARSER_LIST_NAME_DESC, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            ExtendedFormulaGenerator.this.listName = value;
         }
      });
   }
}
