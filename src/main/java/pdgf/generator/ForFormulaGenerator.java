package pdgf.generator;

import java.util.List;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.plugin.AbstractPDGFRandom;

public class ForFormulaGenerator extends FormulaGenerator {
   int curIndex;

   public ForFormulaGenerator() throws ConfigurationException {
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      super.initialize(workers);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws CycleException, Exception {
      this.curIndex = ((Number)currentFieldValue.getPlainValue()).intValue();
      super.nextValue(rng, gc, currentFieldValue);
   }

   @Override
   protected double toNumber(Object generatedValue, int i) {
      try {
         if (generatedValue instanceof List) {
            Object listItem = ((List)generatedValue).get(this.curIndex);
            return ((Number)listItem).doubleValue();
         }
      } catch (Exception var4) {
         throw this.getInvalidNumberError(this.curIndex, generatedValue, var4);
      }

      return super.toNumber(generatedValue, i);
   }
}
