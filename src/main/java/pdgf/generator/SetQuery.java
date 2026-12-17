package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.IntWriteable;

public class SetQuery extends Generator {
   private int localColCardValue = -1;
   private static final int[] colCard = new int[]{500000, 250000, 100000, 40000, 10000, 1000, 100, 25, 10, 5, 4, 2};
   private final IntWriteable value = new IntWriteable();

   public SetQuery() throws ConfigurationException {
      super(
         "Generates fields K500K, K250K, K100K, K40K, K10K,  K1K, K100, K25 K10, K5, K4 and K2 of the set query benchmark. For KSEQ the IdGenerator is used  and for S fields the StaticValueGenerator. Does not support use of differnt distributions"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.localColCardValue = colCard[this.getParentField().getFieldID() - 1];
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      currentFieldValue.setValue(this.value.setValue(rng.nextInt(this.localColCardValue) + 1));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
   }
}
