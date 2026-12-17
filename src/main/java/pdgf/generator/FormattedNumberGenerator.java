package pdgf.generator;

import java.util.ArrayList;
import java.util.Formatter;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class FormattedNumberGenerator extends Generator {
   private final String NODE_PARSER_format = "format";
   String formatString = "";
   private char[] formatStringCharArray;
   private int numberOfDigits;
   private Integer[] tmpNumberArray;
   private StringBuilder buf = new StringBuilder();
   private int[] positions;
   private final Formatter formatter = new Formatter(this.buf);

   public FormattedNumberGenerator() throws ConfigurationException {
      super(
         "Generates a number and formats it according to the format string. Use " + SimpleFormatNumberGenerator.class.getName() + " if only \"%d\" is required"
      );
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      this.formatStringCharArray = this.formatString.toCharArray();
      this.numberOfDigits = 0;
      ArrayList<Integer> tmppos = new ArrayList<>();

      for (int i = 0; i < this.formatStringCharArray.length; i++) {
         if (this.formatStringCharArray[i] == '%') {
            this.numberOfDigits++;
            tmppos.add(i);
         }
      }

      tmppos.add(this.formatStringCharArray.length);
      this.positions = new int[tmppos.size()];
      int ix = 0;

      for (int integer : tmppos) {
         this.positions[ix++] = integer;
      }

      this.tmpNumberArray = new Integer[this.numberOfDigits];
   }

   private String fastFormat(long number) {
      for (int i = this.numberOfDigits - 1; i >= 0; i--) {
         this.tmpNumberArray[i] = (int)number % 10;
         number /= 10L;
      }

      this.buf.setLength(0);
      int j = 0;
      int offset = 0;
      int len = this.positions[j++] - offset;
      this.buf.append(this.formatStringCharArray, offset, len);

      for (int i = this.numberOfDigits - 1; i >= 0; i--) {
         this.buf.append(this.tmpNumberArray[this.numberOfDigits - i - 1]);
         offset += len + 2;
         len = this.positions[j++] - offset;
         if (len > 0 && offset < this.formatStringCharArray.length) {
            this.buf.append(this.formatStringCharArray, offset, len);
         }
      }

      offset += len + 2;
      if (offset < this.formatStringCharArray.length) {
         this.buf.append(this.formatStringCharArray, offset, this.formatStringCharArray.length - offset);
      }

      return this.buf.toString();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      long generatedNumber = 0L;
      Object val = currentFieldValue.getPlainValue();
      if (val instanceof Number) {
         generatedNumber = ((Number)val).longValue();
      } else {
         this.error("plainValue of subgenerator was not a number!");
      }

      Integer[] tmpNumberArray = this.tmpNumberArray;

      for (int i = this.numberOfDigits - 1; i >= 0; i--) {
         tmpNumberArray[i] = (int)(generatedNumber % 10L);
         generatedNumber /= 10L;
      }

      this.buf.setLength(0);
      this.formatter.format(this.formatString, tmpNumberArray);
      currentFieldValue.setValue(this.buf.toString());
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new FormattedNumberGenerator.FormatNodeParser(true, true, this));
   }

   private class FormatNodeParser extends AbstractParser<Generator> {
      public FormatNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "format", parent, "Date or time format");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         if ((
               node == null
                  || (FormattedNumberGenerator.this.formatString = node.getTextContent()) == null
                  || FormattedNumberGenerator.this.formatString.isEmpty()
            )
            && this.isRequired()) {
            this.error(node, " must not be empty.");
         }
      }
   }
}
