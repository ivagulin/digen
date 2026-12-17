package pdgf.generator;

import java.math.BigInteger;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Random;
import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.org.apache.hadoop.hive.common.type.UnsignedInt128;
import pdgf.util.random.PdgfDefaultRandom;

public class RandomAString extends Generator {
   public static final int DEFAULT_MIN = 0;
   public static final String NODE_PARSER_min = "min";
   public static final String NODE_PARSER_min_desc = "minimum number of characters to generate (inclusive). Default: 0";
   public static final String NODE_PARSER_max = "max";
   public static final String NODE_PARSER_max_desc = "maximum number of characters to generate (inclusive) ";
   public static final String NODE_PARSER_characters = "characters";
   public static final String NODE_PARSER_noRng = "disableRng";
   public static final String GENERATOR_RandomAString_desc = "Generates random string with a random size between [min, max] using either the default character set: a-zA-Z0-9 or a custom set as specified with the 'characters' parameter";
   private boolean disabledRng = false;
   private int min = Integer.MIN_VALUE;
   private int max = Integer.MIN_VALUE;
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
   private int range;
   private char[] buffer;

   public RandomAString() throws ConfigurationException {
      super(
         "Generates random string with a random size between [min, max] using either the default character set: a-zA-Z0-9 or a custom set as specified with the 'characters' parameter"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.CHARACTER_SET == null) {
         this.CHARACTER_SET = DEFAULT_CHARACTER_SET;
      }

      if (this.min == Integer.MIN_VALUE) {
         this.min = 0;
      }

      this.charsetLen = this.CHARACTER_SET.length;
      this.range = this.max - this.min + 1;
      this.buffer = new char[this.max];
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      char[] charSource = this.CHARACTER_SET;
      int charSourceLen = this.charsetLen;
      int stringLength = this.getRandomSample(this.min, this.max, rng);
      char[] result = this.buffer;
      if (charSourceLen < 128) {
         getRandString(rng, charSource, charSourceLen, stringLength, result);
      } else {
         getRandStringSimple(rng, charSource, charSourceLen, stringLength, result);
      }

      currentFieldValue.setValue(new String(result, 0, stringLength));
   }

   private static void getRandStringSimple(AbstractPDGFRandom rng, char[] charSource, int charSourceLen, int stringLength, char[] result) {
      for (int i = 0; i < stringLength; i++) {
         result[i] = charSource[rng.nextInt(charSourceLen)];
      }
   }

   public static void getRandStringOld(AbstractPDGFRandom rng, char[] charSource, int charSourceLen, int stringLength, char[] result) {
      byte[] randVals = new byte[stringLength];
      rng.nextBytes(randVals);

      for (int i = 0; i < stringLength; i++) {
         result[i] = charSource[(randVals[i] & 127) % charSourceLen];
      }
   }

   public static void getRandString(AbstractPDGFRandom rng, char[] charSource, int charSourceLen, int stringLength, char[] result) {
      int numGot = 0;
      int iter = result.length / 8;
      int remaining = result.length % 8;

      for (int i = 0; i < iter; i++) {
         long rnd = rng.nextLong();
         int rnd_part = (int)(rnd & -1L);
         result[numGot] = charSource[(rnd_part & 127) % charSourceLen];
         result[numGot + 1] = charSource[(rnd_part >> 8 & 127) % charSourceLen];
         result[numGot + 2] = charSource[(rnd_part >> 16 & 127) % charSourceLen];
         result[numGot + 3] = charSource[(rnd_part >> 24 & 127) % charSourceLen];
         rnd_part = (int)(rnd >>> 32);
         result[numGot + 4] = charSource[(rnd_part & 127) % charSourceLen];
         result[numGot + 5] = charSource[(rnd_part >> 8 & 127) % charSourceLen];
         result[numGot + 6] = charSource[(rnd_part >> 16 & 127) % charSourceLen];
         result[numGot + 7] = charSource[(rnd_part >> 24 & 127) % charSourceLen];
         numGot += 8;
      }

      if (remaining > 0) {
         long rnd = rng.nextLong();
         int rnd_lo = (int)(rnd & -1L);
         int rnd_hi = (int)(rnd >>> 32);
         switch (remaining) {
            case 7:
               result[numGot++] = charSource[(rnd_lo >> 8 & 127) % charSourceLen];
            case 6:
               result[numGot++] = charSource[(rnd_lo >> 16 & 127) % charSourceLen];
            case 5:
               result[numGot++] = charSource[(rnd_lo >> 24 & 127) % charSourceLen];
            case 4:
               result[numGot++] = charSource[(rnd_hi & 127) % charSourceLen];
            case 3:
               result[numGot++] = charSource[(rnd_hi >> 8 & 127) % charSourceLen];
            case 2:
               result[numGot++] = charSource[(rnd_hi >> 16 & 127) % charSourceLen];
            case 1:
               result[numGot++] = charSource[(rnd_hi >> 24 & 127) % charSourceLen];
         }
      }
   }

   public static void getRandString2(AbstractPDGFRandom rng, char[] charSource, int charSourceLen, int stringLength, char[] result) {
      int numGot = 0;

      while (true) {
         long rnd = rng.nextLong();
         int tmp = (int)rnd;

         for (int i = 0; i < 8; i++) {
            if (numGot == stringLength) {
               return;
            }

            result[numGot++] = charSource[(tmp & 127) % charSourceLen];
            tmp = (int)(rnd >>= 8);
         }
      }
   }

   public static void getRandString3(AbstractPDGFRandom rng, char[] charSource, int charSourceLen, int stringLength, char[] result) {
      int partsPerLong = (int)(Math.log(9.223372E18F) / Math.log(charSourceLen));
      int pos = result.length - 1;

      do {
         long rnd = Math.abs(rng.nextLong());

         int parts;
         for (parts = partsPerLong; rnd > 0L && pos >= 0; rnd /= charSourceLen) {
            parts--;
            result[pos--] = charSource[(int)(rnd % charSourceLen)];
         }

         while (parts-- >= 0 && pos >= 0) {
            result[pos--] = charSource[0];
         }
      } while (pos >= 0);
   }

   public static void getRandString4(AbstractPDGFRandom rng, char[] charSource, int charSourceLen, int stringLength, char[] result) {
      int pos = result.length - 1;

      do {
         long rnd = Math.abs(rng.nextLong()) % 1000L;

         while (rnd > 0L && pos >= 0) {
            result[pos--] = charSource[(int)(rnd % charSourceLen)];
            rnd /= charSourceLen;
         }
      } while (pos >= 0);
   }

   public static void ASCIIString(AbstractPDGFRandom rng, byte[] charSource, int charSourceLen, int stringLength, byte[] result) {
      int interval = 95;
      rng.nextBytes(result);

      for (int i = 0; i < stringLength; i++) {
         if (result[i] < 0) {
            result[i] = (byte)(-result[i] % interval + 32);
         } else {
            result[i] = (byte)(result[i] % interval + 32);
         }
      }
   }

   public static void ASCIIString2(AbstractPDGFRandom rng, byte[] charSource, int charSourceLen, int stringLength, byte[] result) {
      int interval = 95;
      rng.nextBytes(result);

      for (int i = 0; i < stringLength; i++) {
         result[i] = (byte)((result[i] & 127) % interval + 32);
      }
   }

   public static void ASCIIString3(AbstractPDGFRandom rng, byte[] charSource, int charSourceLen, int stringLength, byte[] result) {
      rng.nextBytes(result);

      for (int i = 0; i < stringLength; i++) {
         if (result[i] < 0) {
            result[i] = charSource[-result[i] % charSourceLen];
         } else {
            result[i] = charSource[result[i] % charSourceLen];
         }
      }
   }

   public static void ASCIIString4(AbstractPDGFRandom rng, byte[] charSource, int charSourceLen, int stringLength, byte[] result) {
      rng.nextBytes(result);

      for (int i = 0; i < stringLength; i++) {
         int idx = (result[i] & 127) % charSourceLen;
         result[i] = charSource[idx];
      }
   }

   public static String numberToCharacters(long generatedNumber, int size, char[] charset, long seed) {
      char[] result = new char[size];
      int charsetLen = charset.length;
      int pos = size - 1;

      while (generatedNumber > 0L && pos >= 0) {
         int idx = (int)(generatedNumber % charsetLen);
         result[pos--] = charset[getPermutedIndex(seed, idx, pos + 1, charsetLen)];
         generatedNumber /= charsetLen;
      }

      while (pos >= 0) {
         result[pos--] = charset[getPermutedIndex(seed, 0L, pos + 1, charsetLen)];
      }

      return new String(result, 0, size);
   }

   public static int getPermutedIndex(long seed, long num, long level, long length) {
      long b = seed * (level + 1L);
      long tmp = b + num;
      return (int)(tmp % length);
   }

   public static void main(String[] args) {
      int[] sizes = new int[]{50, 25, 10};

      for (int j = 0; j < sizes.length; j++) {
         ArrayList<Benchmarker<String>> batch = getBatch(sizes[j]);
         System.out.println("examples for size:" + sizes[j]);
         BenchmarkExecutor.printExampleValues(batch, 1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L, Long.MAX_VALUE);
      }

      for (int j = 0; j < sizes.length; j++) {
         ArrayList<Benchmarker<String>> batch = getBatch(sizes[j]);
         System.out.println("benchmark for size:" + sizes[j]);
         BenchmarkExecutor.start(batch, 3000L, 3);
      }
   }

   public static void uniqueNumToChars(char[] result, long maxChars, long number, long seed, char[] chars) {
      long max = chars.length;
      long permutedCharID = 2147483646L;
      long permutationSeed = seed;

      for (int pos = 0; pos < result.length; pos++) {
         permutationSeed = SeedingStrategy.getGenericSeed(permutationSeed, pos, permutedCharID);
         permutedCharID = getPerm(permutationSeed + number, max);
         result[pos] = chars[(int)permutedCharID];
         number /= maxChars;
      }
   }

   private static long getPerm(long number, long max) {
      return (number % max + max) % max;
   }

   private static ArrayList<Benchmarker<String>> getBatch(int size) {
      ArrayList<Benchmarker<String>> batch = new ArrayList<>();
      final char[] buf = new char[size];
      final Charset ASCII_CS = Charset.forName("US-ASCII");
      final byte[] byteBuf = new byte[size];
      final byte[] byteChars = new byte[DEFAULT_CHARACTER_SET.length];

      for (int i = 0; i < byteChars.length; i++) {
         if (DEFAULT_CHARACTER_SET[i] >= 127) {
            throw new IllegalArgumentException(i + ": Un-mappable char:" + DEFAULT_CHARACTER_SET[i]);
         }

         byteChars[i] = (byte)DEFAULT_CHARACTER_SET[i];
      }

      System.out.println("from ascii:" + new String(byteChars, ASCII_CS));
      batch.add(
         new Benchmarker<String>("getRandStringSimple()", "", 0.3) {
            private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
            private char[] buffer = buf;

            public String calc(long i) {
               char[] bufx = this.buffer;
               RandomAString.getRandStringSimple(
                  this.rng, RandomAString.DEFAULT_CHARACTER_SET, RandomAString.DEFAULT_CHARACTER_SET.length, this.buffer.length, bufx
               );
               return String.valueOf(bufx);
            }
         }
      );
      batch.add(new Benchmarker<String>("getRandString()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private char[] buffer = buf;

         public String calc(long i) {
            char[] buf = this.buffer;
            RandomAString.getRandString(this.rng, RandomAString.DEFAULT_CHARACTER_SET, RandomAString.DEFAULT_CHARACTER_SET.length, this.buffer.length, buf);
            return String.valueOf(buf);
         }
      });
      batch.add(new Benchmarker<String>("getRandString2()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private char[] buffer = buf;

         public String calc(long i) {
            char[] buf = this.buffer;
            RandomAString.getRandString2(this.rng, RandomAString.DEFAULT_CHARACTER_SET, RandomAString.DEFAULT_CHARACTER_SET.length, this.buffer.length, buf);
            return String.valueOf(buf);
         }
      });
      batch.add(new Benchmarker<String>("getRandString3()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private char[] buffer = buf;

         public String calc(long i) {
            char[] buf = this.buffer;
            RandomAString.getRandString3(this.rng, RandomAString.DEFAULT_CHARACTER_SET, RandomAString.DEFAULT_CHARACTER_SET.length, this.buffer.length, buf);
            return String.valueOf(buf);
         }
      });
      batch.add(new Benchmarker<String>("getRandString4()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private char[] buffer = buf;

         public String calc(long i) {
            char[] buf = this.buffer;
            RandomAString.getRandString4(this.rng, RandomAString.DEFAULT_CHARACTER_SET, RandomAString.DEFAULT_CHARACTER_SET.length, this.buffer.length, buf);
            return String.valueOf(buf);
         }
      });
      batch.add(new Benchmarker<String>("getRandString_old()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private char[] buffer = buf;

         public String calc(long i) {
            char[] buf = this.buffer;
            RandomAString.getRandStringOld(this.rng, RandomAString.DEFAULT_CHARACTER_SET, RandomAString.DEFAULT_CHARACTER_SET.length, this.buffer.length, buf);
            return String.valueOf(buf);
         }
      });
      batch.add(new Benchmarker<String>("getASCIISTRING1()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private byte[] buffer = byteBuf;

         public String calc(long i) {
            byte[] byteBuf = this.buffer;
            RandomAString.ASCIIString(this.rng, byteChars, byteChars.length, byteBuf.length, byteBuf);
            return new String(byteBuf, ASCII_CS);
         }
      });
      batch.add(new Benchmarker<String>("getASCIISTRING2()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private byte[] buffer = byteBuf;

         public String calc(long i) {
            byte[] byteBuf = this.buffer;
            RandomAString.ASCIIString2(this.rng, byteChars, byteChars.length, byteBuf.length, byteBuf);
            return new String(byteBuf, ASCII_CS);
         }
      });
      batch.add(new Benchmarker<String>("getASCIISTRING3()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private byte[] buffer = byteBuf;

         public String calc(long i) {
            byte[] byteBuf = this.buffer;
            RandomAString.ASCIIString3(this.rng, byteChars, byteChars.length, byteBuf.length, byteBuf);
            return new String(byteBuf, ASCII_CS);
         }
      });
      batch.add(new Benchmarker<String>("getASCIISTRING4()", "", 0.3) {
         private final PdgfDefaultRandom rng = new PdgfDefaultRandom(325235324545L);
         private byte[] buffer = byteBuf;

         public String calc(long i) {
            byte[] byteBuf = this.buffer;
            RandomAString.ASCIIString4(this.rng, byteChars, byteChars.length, byteBuf.length, byteBuf);
            return new String(byteBuf, ASCII_CS);
         }
      });
      return batch;
   }

   public void setRngDisabled(boolean disabledRng) {
      this.disabledRng = disabledRng;
   }

   public boolean getRngIsDisabled() {
      return this.disabledRng;
   }

   public void setMin(int value) {
      this.min = value;
   }

   public int getMin() {
      return this.min;
   }

   public void setMax(int value) {
      this.max = value;
   }

   public int getMax() {
      return this.max;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new LongParser(0L, 2147483647L, false, true, "min", "minimum number of characters to generate (inclusive). Default: 0", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            RandomAString.this.setMin((int)theParsedValue);
         }
      });
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "max", "maximum number of characters to generate (inclusive) ", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            RandomAString.this.setMax((int)theParsedValue);
         }
      });
      this.addNodeParser(new RandomAString.CharactersNodeParser(false, true, this));
      this.addNodeParser(new RandomAString.DisableRngNodeParser(false, true, this));
   }

   private class CharactersNodeParser extends AbstractParser<Generator> {
      public CharactersNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "characters", parent, "Sets characters this generator uses for generating a random string");
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         RandomAString.this.CHARACTER_SET = node.getTextContent().toCharArray();
      }
   }

   public abstract static class CombinationChooser {
      protected char[] chars;
      protected int charsLen;
      protected int len;

      public CombinationChooser(char[] chars, int len) {
         this.chars = chars;
         this.charsLen = chars.length;
         this.len = len;
      }

      public RandomAString.CombinationChooser instance(char[] possibilities, int length) {
         return length > maxLength(possibilities) ? null : new RandomAString.CombinationChooser.CombinationChooser_Long(possibilities, length);
      }

      public static int maxLength(char[] possibilities) {
         return (int)(Math.log(9.223372E18F) / Math.log(possibilities.length));
      }

      public abstract void getRandom(long var1, StringBuilder var3);

      public abstract void getRandom(Random var1, StringBuilder var2);

      protected BigInteger getRandomBigInteger(BigInteger max, Random r) {
         BigInteger bigInt_randNum;
         do {
            bigInt_randNum = new BigInteger(max.bitLength(), r);
         } while (bigInt_randNum.compareTo(max) >= 0);

         return bigInt_randNum;
      }

      public static class CombinationChooser_BigInteger extends RandomAString.CombinationChooser {
         private BigInteger bigInt_combinations;
         private BigInteger[] divisors;

         public CombinationChooser_BigInteger(char[] chars, int len) {
            super(chars, len);
            this.bigInt_combinations = BigInteger.valueOf(chars.length).pow(len);
            this.divisors = preCalcDivisors(this.bigInt_combinations, this.charsLen, len);
         }

         private static BigInteger[] preCalcDivisors(BigInteger combinations, int charsLen2, int len) {
            BigInteger charsLen = BigInteger.valueOf(charsLen2);
            BigInteger[] divisors = new BigInteger[len];
            divisors[0] = combinations.divide(charsLen);

            for (int i = 1; i < len; i++) {
               divisors[i] = divisors[i - 1].divide(charsLen);
            }

            return divisors;
         }

         @Override
         public void getRandom(long index, StringBuilder sb) {
            this.getRandom(BigInteger.valueOf(index), sb);
         }

         @Override
         public void getRandom(Random r, StringBuilder sb) {
            BigInteger rand = this.getRandomBigInteger(this.bigInt_combinations, r);
            this.getRandom(rand, sb);
         }

         public void getRandom(BigInteger index, StringBuilder sb) {
            BigInteger uint128_myNum = index.add(BigInteger.ZERO);

            for (int i = 0; i < this.len - 1; i++) {
               BigInteger uin128_div = this.divisors[i];
               BigInteger[] tmp = uint128_myNum.divideAndRemainder(uin128_div);
               sb.append(this.chars[(int)tmp[0].longValue()]);
               uint128_myNum = tmp[1];
            }

            sb.append(this.chars[(int)uint128_myNum.longValue()]);
         }
      }

      public static class CombinationChooser_Long extends RandomAString.CombinationChooser {
         private long combinations;
         private long[] divisors;

         public CombinationChooser_Long(char[] chars, int len) {
            super(chars, len);
            this.combinations = NumberUtils.pow((long)chars.length, (long)len);
            this.divisors = preCalcDivisors(this.combinations, this.charsLen, len);
         }

         private static long[] preCalcDivisors(long combinations, int charsLen, int len) {
            long[] divisors = new long[len];
            divisors[0] = combinations / charsLen;

            for (int i = 1; i < len; i++) {
               divisors[i] = divisors[i - 1] / charsLen;
            }

            return divisors;
         }

         @Override
         public void getRandom(Random r, StringBuilder sb) {
            long myNum = (long)(r.nextDouble() * this.combinations);
            this.getRandom(myNum, sb);
         }

         @Override
         public void getRandom(long index, StringBuilder sb) {
            long myNum = index;

            for (int i = 0; i < this.len - 1; i++) {
               long div = this.divisors[i];
               int pos = (int)(myNum / div);
               sb.append(this.chars[pos]);
               myNum -= pos * div;
            }

            sb.append(this.chars[(int)myNum]);
         }

         public long getMaxCombinationsPossibilities() {
            return this.combinations;
         }
      }

      public static class CombinationChooser_Uint128 extends RandomAString.CombinationChooser {
         private BigInteger bigInt_combinations;
         private UnsignedInt128 uint128_combinations;
         private UnsignedInt128[] uint128_divisors;

         public CombinationChooser_Uint128(char[] chars, int len) {
            super(chars, len);
            this.bigInt_combinations = BigInteger.valueOf(chars.length).pow(len);
            this.uint128_combinations = new UnsignedInt128(this.bigInt_combinations);
            this.uint128_divisors = preCalcDivisors(this.uint128_combinations, this.charsLen, len);
         }

         private static UnsignedInt128[] preCalcDivisors(UnsignedInt128 combinations, int charsLen, int len) {
            UnsignedInt128[] divisors = new UnsignedInt128[len];
            divisors[0] = combinations.divideConstructive(charsLen);

            for (int i = 1; i < len; i++) {
               divisors[i] = divisors[i - 1].divideConstructive(charsLen);
            }

            return divisors;
         }

         @Override
         public void getRandom(long index, StringBuilder sb) {
            this.getRandom(BigInteger.valueOf(index), sb);
         }

         @Override
         public void getRandom(Random r, StringBuilder sb) {
            BigInteger rand = this.getRandomBigInteger(this.bigInt_combinations, r);
            this.getRandom(rand, sb);
         }

         public void getRandom(BigInteger index, StringBuilder sb) {
            UnsignedInt128 uint128_myNum = new UnsignedInt128(index);

            for (int i = 0; i < this.len - 1; i++) {
               UnsignedInt128 uin128_div = this.uint128_divisors[i];
               UnsignedInt128 remainder = new UnsignedInt128();
               uint128_myNum.divideDestructive(uin128_div, remainder);
               sb.append(this.chars[(int)uint128_myNum.asLong()]);
               uint128_myNum = remainder;
            }

            sb.append(this.chars[(int)uint128_myNum.asLong()]);
         }
      }
   }

   private class DisableRngNodeParser extends AbstractParser<Generator> {
      public DisableRngNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "disableRng", parent, "If this is true, picked lines from file correlate with table line numbers");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String nodeText = null;
         if (node != null && (nodeText = node.getTextContent()) != null && !nodeText.isEmpty()) {
            RandomAString.this.setRngDisabled(Boolean.parseBoolean(nodeText));
         } else if (this.isRequired()) {
            this.error(node, " must not be empty.");
         }
      }
   }
}
