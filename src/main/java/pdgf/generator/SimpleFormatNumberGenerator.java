package pdgf.generator;

import java.util.ArrayList;
import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class SimpleFormatNumberGenerator extends Generator {
   private final String NODE_PARSER_format = "format";
   String formatString = "";
   private char[] formatStringCharArray;
   private int numberOfDigits;
   private int[] tmpNumberArray;
   private StringBuilder buf = new StringBuilder();
   private int[] positions;

   public SimpleFormatNumberGenerator() throws ConfigurationException {
      super("No other format specifiers then %d are allowed! Generates a number and formats it according to the format string.");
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

      this.tmpNumberArray = new int[this.numberOfDigits];
   }

   public String format(long number) {
      return format(number, this.numberOfDigits, this.formatStringCharArray, this.positions, this.buf);
   }

   public String format_old(long number) {
      return format_old(number, this.numberOfDigits, this.formatStringCharArray, this.positions, this.buf);
   }

   public String formatNEW(long number) {
      return format_new(number, this.numberOfDigits, this.formatStringCharArray, this.positions, this.buf);
   }

   public static SimpleFormatNumberGenerator instance(String formatString) throws ConfigurationException {
      SimpleFormatNumberGenerator g = new SimpleFormatNumberGenerator();
      g.formatString = formatString;

      try {
         g.initialize(1);
         return g;
      } catch (XmlException var3) {
         throw new ConfigurationException(var3);
      }
   }

   public static void main(String[] args) throws ConfigurationException {
      String format = "CUSTOMER#%d#%d(%d%d%d)%d";
      Benchmarker<String>[] batch = createBatch("CUSTOMER#%d#%d(%d%d%d)%d");
      BenchmarkExecutor.printExampleValues(batch, 321L, 987654321L, 876543210987654321L);
      BenchmarkExecutor.start(batch, 3000L, 3);
   }

   private static Benchmarker<String>[] createBatch(final String format) throws ConfigurationException {
      ArrayList<Benchmarker<String>> batch = new ArrayList<>();
      batch.add(new Benchmarker<String>("NEW format()", "", 0.3) {
         SimpleFormatNumberGenerator sfn = SimpleFormatNumberGenerator.instance(format);

         public String calc(long i) {
            return this.sfn.formatNEW(i);
         }
      });
      batch.add(new Benchmarker<String>("format()", "", 0.3) {
         SimpleFormatNumberGenerator sfn = SimpleFormatNumberGenerator.instance(format);

         public String calc(long i) {
            return this.sfn.format(i);
         }
      });
      batch.add(new Benchmarker<String>("OLD format()", "", 0.3) {
         SimpleFormatNumberGenerator sfn = SimpleFormatNumberGenerator.instance(format);

         public String calc(long i) {
            return this.sfn.format_old(i);
         }
      });
      return batch.toArray(new Benchmarker[batch.size()]);
   }

   public static String format(long number, int numberOfDigits, char[] formatStringCharArray, int[] positions, StringBuilder buf) {
      buf.setLength(0);
      char[] digits = new char[numberOfDigits];

      for (int i = numberOfDigits - 1; i >= 0; i--) {
         digits[i] = (char)(48L + number % 10L);
         number /= 10L;
      }

      int j = 0;
      int offset = 0;
      int len = positions[j++] - offset;
      buf.append(formatStringCharArray, offset, len);

      for (int i = numberOfDigits - 1; i >= 0; i--) {
         buf.append(digits[numberOfDigits - i - 1]);
         offset += len + 2;
         len = positions[j++] - offset;
         if (len > 0 && offset < formatStringCharArray.length) {
            buf.append(formatStringCharArray, offset, len);
         }
      }

      offset += len + 2;
      if (offset < formatStringCharArray.length) {
         buf.append(formatStringCharArray, offset, formatStringCharArray.length - offset);
      }

      return buf.toString();
   }

   public static String format_new(long number, int numberOfDigits, char[] formatStringCharArray, int[] positions, StringBuilder buf) {
      buf.setLength(0);
      char[] digits = NumberUtils.longToChars(number);
      int j = 0;
      int offset = 0;
      int len = positions[j++] - offset;
      buf.append(formatStringCharArray, offset, len);

      for (int i = numberOfDigits - 1; i >= 0; i--) {
         buf.append(i >= digits.length ? '0' : digits[digits.length - i - 1]);
         offset += len + 2;
         len = positions[j++] - offset;
         if (len > 0 && offset < formatStringCharArray.length) {
            buf.append(formatStringCharArray, offset, len);
         }
      }

      offset += len + 2;
      if (offset < formatStringCharArray.length) {
         buf.append(formatStringCharArray, offset, formatStringCharArray.length - offset);
      }

      return buf.toString();
   }

   private static String format_old(long number, int numberOfDigits, char[] formatStringCharArray, int[] positions, StringBuilder buf) {
      buf.setLength(0);
      int[] tmpNumberArray = splitNumber(number, numberOfDigits);
      int j = 0;
      int offset = 0;
      int len = positions[j++] - offset;
      buf.append(formatStringCharArray, offset, len);

      for (int i = numberOfDigits - 1; i >= 0; i--) {
         buf.append(tmpNumberArray[numberOfDigits - i - 1]);
         offset += len + 2;
         len = positions[j++] - offset;
         if (len > 0 && offset < formatStringCharArray.length) {
            buf.append(formatStringCharArray, offset, len);
         }
      }

      offset += len + 2;
      if (offset < formatStringCharArray.length) {
         buf.append(formatStringCharArray, offset, formatStringCharArray.length - offset);
      }

      return buf.toString();
   }

   public static int[] splitNumber(long number, int numberOfDigits) {
      int[] tmpNumberArray = new int[numberOfDigits];

      for (int i = numberOfDigits - 1; i >= 0; i--) {
         tmpNumberArray[i] = (int)(number % 10L);
         number /= 10L;
      }

      return tmpNumberArray;
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      long generatedNumber = 0L;
      Object val = currentFieldValue.getPlainValue();
      if (val instanceof Number) {
         generatedNumber = ((Number)val).longValue();
      }

      currentFieldValue.setValue(this.format(generatedNumber));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new SimpleFormatNumberGenerator.FormatNodeParser(true, true, this));
   }

   private class FormatNodeParser extends AbstractParser<Generator> {
      public FormatNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "format", parent, "Date or time format");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         if ((
               node == null
                  || (SimpleFormatNumberGenerator.this.formatString = node.getTextContent()) == null
                  || SimpleFormatNumberGenerator.this.formatString.isEmpty()
            )
            && this.isRequired()) {
            this.error(node, " is required but is empty.");
         }
      }
   }
}
