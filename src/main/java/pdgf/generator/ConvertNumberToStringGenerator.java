package pdgf.generator;

import java.util.ArrayList;
import java.util.Arrays;
import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.BenchmarkResult;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class ConvertNumberToStringGenerator extends Generator {
   private static final char[] DEFAULT_CHARACTER_SET = new char[]{
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      'g',
      'h',
      'i',
      'j',
      'k',
      'l',
      'm',
      'n',
      'o',
      'p',
      'q',
      'r',
      's',
      't',
      'u',
      'v',
      'w',
      'x',
      'y',
      'z',
      'v',
      'A',
      'B',
      'C',
      'D',
      'E',
      'F',
      'G',
      'H',
      'I',
      'J',
      'K',
      'L',
      'M',
      'N',
      'O',
      'P',
      'Q',
      'R',
      'S',
      'T',
      'U',
      'V',
      'W',
      'X',
      'Y',
      'Z'
   };
   private static final String NODE_PARSER_size = "size";
   private static final String NODE_PARSER_size_desc = "length of String to be generated from the number. Example: input number  '123456789' will result int : '"
      + numberToCharacters(123456789L, 15, DEFAULT_CHARACTER_SET)
      + "' using the default character set 'a-zA-Z' and '"
      + "size"
      + "'=15.";
   public static final String NODE_PARSER_characters_desc = "Sets characters this generator uses for generating a random string. Default:"
      + String.valueOf(DEFAULT_CHARACTER_SET);
   public static final String NODE_PARSER_characters = "characters";
   private static final String ConvertNumberToStringGenerator_desc = "This generator converts a number like '123456789' into a character representation of specified 'size'. e.g. '123456789' will result in '"
      + numberToCharacters(123456789L, 15, DEFAULT_CHARACTER_SET)
      + "' using the default character set 'a-zA-Z' and '"
      + "size"
      + "'=15.";
   private char[] characterSetToUse = null;
   private int size;
   private boolean isPow2;
   private int twoDigitsDivisor;
   private char[] digitOnes;
   private char[] digitTens;

   public ConvertNumberToStringGenerator() throws ConfigurationException {
      super(ConvertNumberToStringGenerator_desc);
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.characterSetToUse == null) {
         this.characterSetToUse = DEFAULT_CHARACTER_SET;
      }

      this.isPow2 = NumberUtils.isPowOf2(this.characterSetToUse.length);
      this.twoDigitsDivisor = this.characterSetToUse.length * this.characterSetToUse.length;
      this.digitOnes = new char[this.twoDigitsDivisor];
      this.digitTens = new char[this.twoDigitsDivisor];

      for (int i = 0; i < this.twoDigitsDivisor; i++) {
         this.digitTens[i] = this.characterSetToUse[i / this.characterSetToUse.length];
         this.digitOnes[i] = this.characterSetToUse[i % this.characterSetToUse.length];
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws CycleException, Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      Object val = currentFieldValue.getPlainValue();
      long generatedNumber;
      if (val instanceof Number) {
         generatedNumber = ((Number)val).longValue();
      } else {
         generatedNumber = Long.parseLong(val.toString());
      }

      String res = numberToCharacters(generatedNumber, this.size, this.characterSetToUse);
      currentFieldValue.setValue(res);
   }

   public static void main(String[] args) throws ConfigurationException, XmlException {
      char[] chars = DEFAULT_CHARACTER_SET;
      int outer_iterations = 3;
      int inner_iterations = 3;
      int single_bench_runntime = 3000;
      int[] stringSizes = new int[]{5, 15, 30};
      BenchmarkResult[][][] results = new BenchmarkResult[3][][];

      for (int iter = 0; iter < 3; iter++) {
         BenchmarkResult[][] sizeResults = new BenchmarkResult[stringSizes.length][];
         results[iter] = sizeResults;

         for (int currentSizeIdx = 0; currentSizeIdx < stringSizes.length; currentSizeIdx++) {
            results[iter] = sizeResults;
            int stringSize = stringSizes[currentSizeIdx];
            ArrayList<Benchmarker<String>> batch = getBenchmarkBatch(chars, stringSize);
            if (iter == 0 && currentSizeIdx == 0) {
               String totalRunntime = NumberUtils.formatTime(BenchmarkExecutor.estimatedBatchRunntime(batch.size(), 3000L, 3) * 3L * stringSizes.length);
               System.out
                  .printf(
                     "##############################################\nStarting benchmark series of %d outer iterations with %d inner iterations for %d test cases.\nTest case parameters: %s\nComparing %d distinct algorithms with a target single runtime of %dms.\nWhole Benchmark run will take ~%s\n###################################################\n",
                     3,
                     3,
                     stringSizes.length,
                     Arrays.toString(stringSizes),
                     batch.size(),
                     3000,
                     totalRunntime
                  );
            }

            System.out.println(Arrays.toString(chars));
            System.out.println(numberToCharacters(Long.MAX_VALUE, stringSize, chars));
            BenchmarkExecutor.printExampleValues(batch, 1L, 100L, 1000L, 100000L, 2147483647L, Long.MAX_VALUE);
            System.out
               .printf(
                  "Executing benchmark. Outer iteration: %d/%d stringSizeParam %d/%d: %s\n================================\n",
                  iter + 1,
                  3,
                  currentSizeIdx + 1,
                  stringSizes.length,
                  stringSize
               );
            sizeResults[currentSizeIdx] = BenchmarkExecutor.start(batch, 3000L, 3);
         }
      }

      BenchmarkResult[][] aggrResults = new BenchmarkResult[stringSizes.length][results[0][0].length];

      for (int stringSizeIDX = 0; stringSizeIDX < aggrResults.length; stringSizeIDX++) {
         for (int benchmarkID = 0; benchmarkID < aggrResults[stringSizeIDX].length; benchmarkID++) {
            BenchmarkResult sum = null;

            for (int benchIteration = 0; benchIteration < results.length; benchIteration++) {
               if (sum == null) {
                  sum = new BenchmarkResult(results[benchIteration][stringSizeIDX][benchmarkID]);
               } else {
                  sum.setValue(sum.getValue() + results[benchIteration][stringSizeIDX][benchmarkID].getValue());
               }
            }

            sum.setValue(sum.getValue() / results.length);
            aggrResults[stringSizeIDX][benchmarkID] = sum;
         }

         System.out.println("\nAggregated results for string size: " + stringSizes[stringSizeIDX] + "\n=====================================");
         BenchmarkExecutor.printResults(aggrResults[stringSizeIDX]);
      }

      BenchmarkResult[] avgOverAll = new BenchmarkResult[aggrResults[0].length];

      for (int batchID = 0; batchID < aggrResults[0].length; batchID++) {
         BenchmarkResult sum = null;

         for (int sumID = 0; sumID < aggrResults.length; sumID++) {
            if (sum == null) {
               sum = new BenchmarkResult(aggrResults[sumID][batchID]);
            } else {
               sum.setValue(sum.getValue() + aggrResults[sumID][batchID].getValue());
            }
         }

         sum.setValue(sum.getValue() / results.length);
         avgOverAll[batchID] = sum;
      }

      System.out.println("\nAggregated results for ALL string sizes\n=====================================");
      BenchmarkExecutor.printResults(avgOverAll);
   }

   private static ArrayList<Benchmarker<String>> getBenchmarkBatch(final char[] chars, final int stringSize) throws ConfigurationException, XmlException {
      final ConvertNumberToStringGenerator g = new ConvertNumberToStringGenerator();
      g.characterSetToUse = chars;
      g.size = stringSize;
      g.initialize(1);
      ArrayList<Benchmarker<String>> batch = new ArrayList<>();
      batch.add(new Benchmarker<String>("numberToCharacters", "", 0.3) {
         public String calc(long i) {
            return ConvertNumberToStringGenerator.numberToCharacters(i, stringSize, chars);
         }
      });
      batch.add(new Benchmarker<String>("numberToCharacters2digit2", "", 0.3) {
         ConvertNumberToStringGenerator gg = g;

         public String calc(long i) {
            return this.gg.numberToCharactersTwoDigits2(i);
         }
      });
      batch.add(new Benchmarker<String>("numberToCharacters2digit22", "", 0.3) {
         ConvertNumberToStringGenerator gg = g;

         public String calc(long i) {
            return this.gg.numberToCharactersTwoDigits22(i);
         }
      });
      batch.add(new Benchmarker<String>("numberToCharacters2digit23", "", 0.3) {
         ConvertNumberToStringGenerator gg = g;

         public String calc(long i) {
            return this.gg.numberToCharactersTwoDigits23(i);
         }
      });
      batch.add(new Benchmarker<String>("numberToCharacters2digit6", "", 0.3) {
         ConvertNumberToStringGenerator gg = g;

         public String calc(long i) {
            return this.gg.numberToCharactersTwoDigits6(i);
         }
      });
      BenchmarkExecutor.setSink(new Benchmarker.StringSink(), batch);
      return batch;
   }

   public static String numberToCharacters(long generatedNumber, int size, char[] charset) {
      char[] result = new char[size];
      numberToCharacters(generatedNumber, charset, result);
      return new String(result, 0, size);
   }

   public static void numberToCharacters(long generatedNumber, char[] charset, char[] result) {
      int charsetLen = charset.length;
      int pos = result.length - 1;

      while (generatedNumber > 0L && pos >= 0) {
         result[pos--] = charset[(int)(generatedNumber % charsetLen)];
         generatedNumber /= charsetLen;
      }

      while (pos >= 0) {
         result[pos--] = charset[0];
      }
   }

   public String numberToCharacters11(long generatedNumber) {
      char[] result = new char[this.size];
      int charsetLen = this.characterSetToUse.length;

      for (int i = result.length - 1; i >= 0; i--) {
         if (generatedNumber > 0L) {
            result[i] = this.characterSetToUse[(int)(generatedNumber % charsetLen)];
            generatedNumber /= charsetLen;
         } else {
            result[i] = this.characterSetToUse[0];
         }
      }

      return new String(result, 0, this.size);
   }

   public String numberToCharactersTwoDigits(long generatedNumber) {
      char[] result = new char[this.size];
      int pos = result.length - 1;

      while (generatedNumber > 0L && pos >= 1) {
         int r = (int)(generatedNumber % this.twoDigitsDivisor);
         generatedNumber /= this.twoDigitsDivisor;
         result[pos--] = this.digitOnes[r];
         result[pos--] = this.digitTens[r];
      }

      if (pos >= 0) {
         if (generatedNumber > 0L) {
            result[pos--] = this.digitOnes[(int)generatedNumber % this.twoDigitsDivisor];
         }

         while (pos >= 0) {
            result[pos--] = this.digitOnes[0];
         }
      }

      return new String(result, 0, this.size);
   }

   public String numberToCharactersTwoDigits2(long generatedNumber) {
      char[] result = new char[this.size];
      int pos = result.length - 1;

      while (generatedNumber > 0L && pos >= 1) {
         int r = (int)(generatedNumber % this.twoDigitsDivisor);
         generatedNumber /= this.twoDigitsDivisor;
         result[pos--] = this.digitOnes[r];
         result[pos--] = this.digitTens[r];
      }

      if (pos >= 0 && generatedNumber > 0L) {
         result[pos--] = this.digitOnes[(int)generatedNumber % this.twoDigitsDivisor];
      }

      while (pos >= 0) {
         result[pos--] = this.digitOnes[0];
      }

      return new String(result, 0, this.size);
   }

   public String numberToCharactersTwoDigits23(long generatedNumber) {
      char[] result = new char[this.size];
      int pos = result.length - 1;

      while (generatedNumber > 0L && pos >= 1) {
         long tmp = generatedNumber / this.twoDigitsDivisor;
         int r = (int)(generatedNumber - tmp * this.twoDigitsDivisor);
         generatedNumber = tmp;
         result[pos--] = this.digitOnes[r];
         result[pos--] = this.digitTens[r];
      }

      if (pos >= 0 && generatedNumber > 0L) {
         result[pos--] = this.digitOnes[(int)generatedNumber % this.twoDigitsDivisor];
      }

      while (pos >= 0) {
         result[pos--] = this.digitOnes[0];
      }

      return new String(result, 0, this.size);
   }

   public String numberToCharactersTwoDigits22(long generatedNumber) {
      char[] result = new char[this.size];
      int i = result.length - 1;

      while (i >= 0) {
         if (generatedNumber > 0L) {
            if (i >= 1) {
               int r = (int)(generatedNumber % this.twoDigitsDivisor);
               generatedNumber /= this.twoDigitsDivisor;
               result[i--] = this.digitOnes[r];
               result[i--] = this.digitTens[r];
            } else {
               result[i--] = this.digitOnes[(int)generatedNumber % this.twoDigitsDivisor];
            }
         } else {
            result[i--] = this.digitOnes[0];
         }
      }

      return new String(result, 0, this.size);
   }

   public String numberToCharactersTwoDigits6(long generatedNumber) {
      char[] result = new char[this.size];
      int pos = result.length;

      while (generatedNumber > 0L && pos > 3) {
         int r = (int)(generatedNumber % this.twoDigitsDivisor);
         generatedNumber /= this.twoDigitsDivisor;
         result[--pos] = this.digitOnes[r];
         result[--pos] = this.digitTens[r];
         r = (int)(generatedNumber % this.twoDigitsDivisor);
         generatedNumber /= this.twoDigitsDivisor;
         result[--pos] = this.digitOnes[r];
         result[--pos] = this.digitTens[r];
      }

      if (pos > 0) {
         for (int charsetLen = this.characterSetToUse.length; generatedNumber > 0L && pos > 0; generatedNumber /= charsetLen) {
            result[--pos] = this.digitOnes[(int)generatedNumber % this.characterSetToUse.length];
         }

         while (pos > 0) {
            result[--pos] = this.digitOnes[0];
         }
      }

      return new String(result, 0, this.size);
   }

   public static String numberToCharactersPow2(long generatedNumber, int size, char[] charset) {
      int mask = charset.length - 1;
      int shif = Integer.bitCount(mask);
      char[] result = new char[size];
      int pos = size - 1;

      while (generatedNumber > 0L && pos >= 0) {
         result[pos--] = charset[(int)(generatedNumber & mask)];
         generatedNumber >>>= shif;
      }

      while (pos >= 0) {
         result[pos--] = charset[0];
      }

      return new String(result, 0, size);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "size", NODE_PARSER_size_desc, this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            ConvertNumberToStringGenerator.this.size = (int)theParsedValue;
         }
      });
      this.addNodeParser(new ConvertNumberToStringGenerator.CharactersNodeParser(false, true, this));
   }

   private class CharactersNodeParser extends AbstractParser<Generator> {
      public CharactersNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "characters", parent, ConvertNumberToStringGenerator.NODE_PARSER_characters_desc);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         ConvertNumberToStringGenerator.this.characterSetToUse = node.getTextContent().toCharArray();
      }
   }
}
