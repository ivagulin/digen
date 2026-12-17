package pdgf.generator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.TreeSet;
import pdgf.common.NumberUtils;
import pdgf.common.PDGFProperties;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.math.BijectivePermutation;
import pdgf.util.random.PdgfDefaultRandom;

public class RandomUniqeStringGenerator extends Generator {
   public static final int DEFAULT_MIN = 0;
   public static final String NODE_PARSER_length = "length";
   public static final String NODE_PARSER_length_desc = "length of string to generate";
   public static final String NODE_PARSER_characters = "characters";
   public static final String GENERATOR_RandomAString_desc = "Generates random unique string with a specified length using either the default character set: a-zA-Z0-9 or a custom set as specified with the 'characters' parameter. The difference between this generator and the '"
      + ConvertNumberToStringGenerator.class.getName()
      + "' is: "
      + ConvertNumberToStringGenerator.class.getName()
      + " generates a unique string for each number. But number 0 would produce AAAAA and number 1 would produce AAAAB, and so on. Where this generator would produce e.g. ST4GA for 0 and 8GHS3 for 1.";
   private int length = Integer.MIN_VALUE;
   public static final String ValidateID_prop_name = RandomUniqeStringGenerator.class.getSimpleName() + ".validateID";
   public static final String ValidateID_debug = RandomUniqeStringGenerator.class.getSimpleName() + ".debug";
   public static final boolean validateID = PDGFProperties.getSystemProperty(ValidateID_prop_name, true);
   public static final boolean DEBUG = PDGFProperties.getSystemProperty(ValidateID_debug, false);
   public static final char[] DEFAULT_CHARACTER_SET = new char[]{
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
      'Z',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9'
   };
   private char[] CHARACTER_SET = null;
   int charsetLen;
   private char[] buffer;
   private long maxValidID;
   private long uniqueSeed;
   private RandomUniqeStringGenerator.UniqueRandStringStrategy uniqueRandomStringStrategy;

   public RandomUniqeStringGenerator() throws ConfigurationException {
      super(GENERATOR_RandomAString_desc);
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.uniqueSeed = this.getProject()
         .getSeedingStrategy()
         .getUpdateSeed(0, this.getParentField().getFieldID(), this.getParentField().getParent().getTableID());
      AbstractPDGFRandom permuationRNG = this.getNewElementRng(this.uniqueSeed);
      if (this.CHARACTER_SET == null) {
         this.CHARACTER_SET = DEFAULT_CHARACTER_SET;
      }

      this.charsetLen = this.CHARACTER_SET.length;
      this.buffer = new char[this.length];
      this.uniqueRandomStringStrategy = RandomUniqeStringGenerator.UniqueRandStringStrategy.instance(this.buffer.length, this.CHARACTER_SET, permuationRNG);
      this.maxValidID = this.uniqueRandomStringStrategy.getMaxValidID();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      char[] result = this.buffer;
      long idToUse;
      if (this.runSubGeneratorIfPresent(0, rng, gc, currentFieldValue)) {
         Object val = currentFieldValue.getPlainValue();
         if (val instanceof Number) {
            idToUse = ((Number)val).longValue();
         } else {
            idToUse = Long.parseLong(val.toString());
         }
      } else {
         idToUse = gc.getID();
      }

      if (validateID && idToUse > this.maxValidID) {
         this.throwInvalidIDException(idToUse);
      }

      this.uniqueRandomStringStrategy.nextValue(result, idToUse);
      currentFieldValue.setValue(new String(result));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "length", "length of string to generate", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            RandomUniqeStringGenerator.this.setLength((int)theParsedValue);
         }
      });
      this.addNodeParser(
         new StringParser(
            false,
            true,
            "characters",
            "Sets characters this generator uses for generating a random string. Default: " + Arrays.toString(DEFAULT_CHARACTER_SET),
            this
         ) {
            @Override
            public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
               RandomUniqeStringGenerator.this.CHARACTER_SET = value.toCharArray();
            }
         }
      );
   }

   private void throwInvalidIDException(long idToUse) {
      throw new GenerationException(
         "Current ID '"
            + idToUse
            + "' is out of range [0, "
            + this.maxValidID
            + "]. Uniqueness can only be assured within this range. Start with: -D"
            + ValidateID_prop_name
            + "=false to turn of this check."
      );
   }

   private void setLength(int theParsedValue) {
      this.length = theParsedValue;
   }

   public static void main(String[] args) {
      long seed = 5235243523L;
      char[] chars = "abcd".toCharArray();
      char[] result = new char[10];
      long maxID = Long.MAX_VALUE;
      System.out.println("input params:\n==================");
      System.out.println("Chars [" + chars.length + "]=" + Arrays.toString(chars));
      System.out.println("result len: " + result.length);
      System.out
         .println("Combinations: chars.len^result.len=" + chars.length + "^" + result.length + "+ =" + NumberUtils.pow((long)chars.length, result.length));
      System.out.println("maxID: 9223372036854775807");
      long maxValidChars = Math.min((long)chars.length, (long)Math.pow(9.223372E18F, 1.0 / result.length));
      long maxValidID = NumberUtils.pow(maxValidChars, result.length);
      System.out.println("\ncomputed boundaries:\n==================");
      System.out.println("maxChars(d) (maxID^(1/resultLen)): " + Math.pow(9.223372E18F, 1.0 / result.length));
      System.out.println("maxChars    (maxID^(1/resultLen)): " + maxValidChars);
      System.out.println("maxValidID     :" + maxValidChars + "^" + result.length + "=" + maxValidID);
      System.out.println("next maxValidID:" + (maxValidChars + 1L) + "^" + result.length + "=" + Math.pow(maxValidChars + 1L, result.length));

      for (int i = 0; i < Math.max(0L, Math.min(100L, maxValidID - 10L)); i++) {
         RandomUniqeStringGenerator.PermutationsExceedLongUniqueRandStringStrategy.uniqueNumToChars(result, i, chars, maxValidChars, maxValidID, 5235243523L);
         String finalres = String.valueOf(result);
         System.out.println(i + ":" + finalres);
      }

      System.out.println("...");

      for (long i = Math.max(0L, maxValidID - 10L); i < maxValidID; i++) {
         RandomUniqeStringGenerator.PermutationsExceedLongUniqueRandStringStrategy.uniqueNumToChars(result, i, chars, maxValidChars, maxValidID, 5235243523L);
         System.out.println(i + ":" + result);
      }

      System.out.println("Duplicate test 0.." + maxValidID + " in progress ....");
      TreeSet<String> foo = new TreeSet<>();
      boolean errors = false;

      for (int i = 0; i < maxValidID; i++) {
         RandomUniqeStringGenerator.PermutationsExceedLongUniqueRandStringStrategy.uniqueNumToChars(result, i, chars, maxValidChars, maxValidID, 5235243523L);
         String finalres = String.valueOf(result);
         if (!foo.add(finalres)) {
            errors = true;
            System.out.println("@@@@@DUPLICATE: " + i + " " + finalres);
         }
      }

      System.out.println("Duplicate test " + (errors ? "FAILED" : "PASSED"));
      System.out.println("\ncharacter distribution analysis:\n==================================");
      int[][] analysis = new int[result.length][chars.length];

      for (String s : foo) {
         for (int ix = 0; ix < analysis.length; ix++) {
            try {
               analysis[ix][s.charAt(ix) - 'a']++;
            } catch (Exception var18) {
               var18.printStackTrace();
               System.out.println("s[" + ix + "]" + s.charAt(ix) + " idx: " + (s.charAt(ix) - 'a'));
            }
         }
      }

      System.out.println("Occurrence count vs string position of alphabet characters: " + Arrays.toString(chars));

      for (int ix = 0; ix < analysis.length; ix++) {
         System.out.printf("%3s: ", ix);

         for (int j = 0; j < analysis[ix].length; j++) {
            System.out.printf("%s: %8s ", chars[j], analysis[ix][j]);
         }

         System.out.println();
      }

      System.out.println("done");
      doBenchmark(5235243523L, chars, result, maxValidChars);
   }

   private static void doBenchmark(final long seed, final char[] chars, final char[] result, final long maxValidChars) {
      ArrayList<Benchmarker<String>> batch2 = new ArrayList<>();
      batch2.add(new Benchmarker<String>("randomUnique", "") {
         final char[] result2 = result;
         final char[] chars2 = chars;
         final long maxValidChars2 = maxValidChars;
         final long seed2 = seed;
         final long max = NumberUtils.pow((long)this.chars2.length, (long)this.result2.length);

         public String calc(long i) {
            long x = i % this.max;
            RandomAString.uniqueNumToChars(this.result2, this.maxValidChars2, x, this.seed2, this.chars2);
            return String.valueOf(this.result2);
         }
      });
      RandomUniqeStringGenerator.UniqueRandStringStrategy[] rs = new RandomUniqeStringGenerator.UniqueRandStringStrategy[]{
         new RandomUniqeStringGenerator.SimplePermutationUniqueRandString(chars, result.length, new PdgfDefaultRandom(seed)),
         new RandomUniqeStringGenerator.PermutationsExceedLongUniqueRandStringStrategy(
            chars, RandomUniqeStringGenerator.UniqueRandStringStrategy.calcMaxChars(result.length), result.length, new PdgfDefaultRandom(seed)
         )
      };

      for (int i = 0; i < rs.length; i++) {
         final RandomUniqeStringGenerator.UniqueRandStringStrategy urs = rs[i];
         batch2.add(new Benchmarker<String>(urs.getClass().getSimpleName(), "") {
            final char[] result2 = result;
            final char[] chars2 = chars;
            final long max = NumberUtils.pow((long)this.chars2.length, (long)this.result2.length);
            final RandomUniqeStringGenerator.UniqueRandStringStrategy rs = urs;

            public String calc(long i) {
               long x = i % this.max;
               this.rs.nextValue(this.result2, x);
               return String.valueOf(this.result2);
            }
         });
      }

      BenchmarkExecutor.setSink(new Benchmarker.StringSink(), batch2);
      BenchmarkExecutor.printExampleValues(batch2, 1L, 2L, 3L, 4L, Long.MAX_VALUE);
      BenchmarkExecutor.start(batch2, 15000L, 3);
   }

   public static final class PermutationsExceedLongUniqueRandStringStrategy extends RandomUniqeStringGenerator.UniqueRandStringStrategy {
      private char[] CHARACTER_SET;
      private long seed;
      private int stringLen;
      private int maxValidChars;
      private long maxValidID;

      PermutationsExceedLongUniqueRandStringStrategy(char[] CHARACTER_SET, int maxValidChars, int stringLen, AbstractPDGFRandom rng) {
         this.CHARACTER_SET = CHARACTER_SET;
         this.stringLen = stringLen;
         this.maxValidChars = maxValidChars;
         this.seed = rng.nextLong();
         this.maxValidID = calcMaxID(maxValidChars, stringLen);
      }

      @Override
      public void nextValue(char[] result, long id) {
         uniqueNumToChars(result, id, this.CHARACTER_SET, this.maxValidChars, this.maxValidID, this.seed);
      }

      public static void uniqueNumToChars(char[] result, long id, char[] chars, long maxChars, long maxID, long seed) {
         long max = chars.length;
         long permutedCharID = 2147483646L;
         long permutationSeed = seed;
         long x = id;

         for (int pos = 0; pos < result.length; pos++) {
            permutationSeed = SeedingStrategy.getGenericSeed(permutationSeed, pos, permutedCharID);
            permutedCharID = getPerm(permutationSeed + x, max);
            result[pos] = chars[(int)permutedCharID];
            x /= maxChars;
         }
      }

      private static long getPerm(long number, long max) {
         return (number % max + max) % max;
      }

      @Override
      public long getMaxValidID() {
         return this.maxValidID;
      }
   }

   public static final class SimplePermutationUniqueRandString extends RandomUniqeStringGenerator.UniqueRandStringStrategy {
      private long maxValidID;
      private char[] CHARACTER_SET;
      private BijectivePermutation permutation;

      SimplePermutationUniqueRandString(char[] CHARACTER_SET, int stringLen, AbstractPDGFRandom permuationRNG) {
         this.CHARACTER_SET = CHARACTER_SET;
         this.maxValidID = calcMaxID(CHARACTER_SET.length, stringLen);
         this.permutation = BijectivePermutation.newInstance(this.maxValidID, permuationRNG);
      }

      @Override
      public void nextValue(char[] result, long id) {
         ConvertNumberToStringGenerator.numberToCharacters(this.permutation.getPermutation(id), this.CHARACTER_SET, result);
      }

      public static void uniqueNumToChars(char[] result, long id, BijectivePermutation permutation, char[] chars) {
         ConvertNumberToStringGenerator.numberToCharacters(permutation.getPermutation(id), chars, result);
      }

      @Override
      public long getMaxValidID() {
         return this.maxValidID;
      }
   }

   public abstract static class UniqueRandStringStrategy {
      public static RandomUniqeStringGenerator.UniqueRandStringStrategy instance(int stringLen, char[] characters, AbstractPDGFRandom rng) throws ConfigurationException {
         int maxValidChars = calcMaxChars(stringLen);
         if (maxValidChars < 2) {
            throw new ConfigurationException("Not possible to choose unique strings with the given parameters. Please reduce length.");
         } else {
            boolean useSimplePermutation = maxValidChars > characters.length;
            return (RandomUniqeStringGenerator.UniqueRandStringStrategy)(useSimplePermutation
               ? new RandomUniqeStringGenerator.SimplePermutationUniqueRandString(characters, stringLen, rng)
               : new RandomUniqeStringGenerator.PermutationsExceedLongUniqueRandStringStrategy(characters, maxValidChars, stringLen, rng));
         }
      }

      public abstract long getMaxValidID();

      public static int calcMaxChars(int stringLen) {
         return (int)Math.pow(9.223372E18F, 1.0 / stringLen);
      }

      public static long calcMaxID(int maxValidChars, int stringLen) {
         return NumberUtils.pow((long)maxValidChars, (long)stringLen);
      }

      public abstract void nextValue(char[] var1, long var2);
   }
}
