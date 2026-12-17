package pdgf.generator;

import java.io.IOException;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.text.PseudoTextGenerator;

public class RandomSentence extends Generator {
   public static final String NODE_PARSER_size = "size";
   public static final String NODE_PARSER_size_desc = "maximum length of sentence to generate.";
   private static final int SPREAD_MIN = 4;
   private static final int SPREAD_MAX = 16;
   private static final int SPREAD = 12;
   private static PseudoTextGenerator ptg = null;
   private StringBuilder text = new StringBuilder();
   private int size;

   public RandomSentence() throws IOException, ConfigurationException {
      super(
         "Generates an text based on a pseudo text grammar. The length of the string is varied with a random from [0.4 x .. 1.6 x] (where x == 'size') rounded up to the next integer. The output of the pseudo text grammar is truncated at the selected length."
      );
      ptg = PseudoTextGenerator.instance();
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      this.text.setLength(0);
      int len = (int)this.getSize() * (4 + rng.nextInt(13));
      len = len % 10 == 0 ? len / 10 : len / 10 + 1;

      while (this.text.length() < len) {
         ptg.newSentence(this.text, rng);
      }

      currentFieldValue.setValue(this.text.substring(0, len));
   }

   public long getSize() {
      return this.size;
   }

   public void setSize(int value) {
      this.size = value;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "size", "maximum length of sentence to generate.", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            RandomSentence.this.setSize((int)theParsedValue);
         }
      });
   }
}
