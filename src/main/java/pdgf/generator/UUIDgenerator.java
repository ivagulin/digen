package pdgf.generator;

import java.util.ArrayList;
import java.util.UUID;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.random.PdgfDefaultRandom;

public class UUIDgenerator extends Generator {
   private char[] cachedBuffer = new char[36];
   public static final int UUID_STRING_LEN = 36;
   static final char[] digits = new char[]{
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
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
      'z'
   };
   static final char[] digitsONE = new char[]{
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f',
      '0',
      '1',
      '2',
      '3',
      '4',
      '5',
      '6',
      '7',
      '8',
      '9',
      'a',
      'b',
      'c',
      'd',
      'e',
      'f'
   };
   static final char[] digitsTEN = new char[]{
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '0',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '1',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '2',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '3',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '4',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '5',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '6',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '7',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '8',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      '9',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'a',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'b',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'c',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'd',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'e',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f',
      'f'
   };

   public UUIDgenerator() throws ConfigurationException {
      super(
         "Generates a random 'universally unique identifier' (UUID) in version 4,  variant 2 (Leach-Salz). A UUID represents a 128-bit value. For more information: http://de.wikipedia.org/wiki/Universally_Unique_Identifier#.28Pseudo.29zuf.C3.A4llig_generierte_UUIDs_.28Version_4.29"
      );
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      __randomUUID(rng, this.cachedBuffer);
      currentFieldValue.setValue(new String(this.cachedBuffer, 0, 36));
   }

   public static String randomUUID(AbstractPDGFRandom r) {
      char[] buf = new char[36];
      __randomUUID(r, buf);
      return new String(buf, 0, 36);
   }

   public static String toUUID(long mostSigBits, long leastSigBits) {
      char[] buf = new char[36];
      __toUUID(mostSigBits, leastSigBits, buf);
      return new String(buf, 0, 36);
   }

   private static void __randomUUID(AbstractPDGFRandom r, char[] buf) {
      long msl = r.nextLong();
      long lsl = r.nextLong();
      msl &= -61441L;
      msl |= 16384L;
      lsl &= 4611686018427387903L;
      lsl |= Long.MIN_VALUE;
      __toUUID(msl, lsl, buf);
   }

   private static void __toUUID(long mostSigBits, long leastSigBits, char[] chars) {
      int charPos = 36;
      charPos = __digits(leastSigBits, 12, chars, charPos);
      chars[--charPos] = '-';
      charPos = __digits(leastSigBits >> 48, 4, chars, charPos);
      chars[--charPos] = '-';
      charPos = __digits(mostSigBits, 4, chars, charPos);
      chars[--charPos] = '-';
      charPos = __digits(mostSigBits >> 16, 4, chars, charPos);
      chars[--charPos] = '-';
      charPos = __digits(mostSigBits >> 32, 8, chars, charPos);
   }

   private static int __digits(long val, int digits, char[] chars, int charPos) {
      long hi = 1L << digits * 4;
      return __toHex3(hi | val & hi - 1L, digits, chars, charPos);
   }

   private static int __toHex(long i, int numDigits, char[] buf, int charPos) {
      int shift = 4;
      int radix = 1 << shift;
      long mask = radix - 1;

      do {
         buf[--charPos] = digits[(int)(i & mask)];
         i >>>= shift;
      } while (i != 0L && --numDigits > 0);

      return charPos;
   }

   private static int __toHex2(long i, int numDigits, char[] buf, int charPos) {
      int shift = 4;
      int radix = 16;
      long mask = 15L;

      do {
         buf[--charPos] = digits[(int)(i & 15L)];
         i >>>= 4;
      } while (i != 0L && --numDigits > 0);

      return charPos;
   }

   private static int __toHex3(long i, int numDigits, char[] buf, int charPos) {
      int shift = 8;
      int radix = 256;
      long mask = 255L;

      do {
         int pos = (int)(i & 255L);
         buf[--charPos] = digitsONE[pos];
         buf[--charPos] = digitsTEN[pos];
         i >>>= 8;
         numDigits -= 2;
      } while (i != 0L && numDigits > 0);

      return charPos;
   }

   private static void preCalcLookupTable() {
      int radix = 16;
      String one = "";
      String ten = "";

      for (int i = 0; i < 16; i++) {
         for (int j = 0; j < 16; j++) {
            one = one + "'" + digits[j] + "', ";
            ten = ten + "'" + digits[i] + "', ";
         }
      }

      System.out.println("final static char [] digitsONE = {" + one.substring(0, one.length() - 2) + "};");
      System.out.println("final static char [] digitsTEN = {" + ten.substring(0, ten.length() - 2) + "};");
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   public static void main(String[] args) throws ConfigurationException, XmlException {
      final PdgfDefaultRandom r = new PdgfDefaultRandom(1234124214L);

      for (int i = 0; i < 10; i++) {
         long hi = r.nextLong();
         long lo = r.nextLong();
         System.out.println("my UUID   : " + toUUID(hi, lo));
         System.out.println("Java UUID : " + new UUID(hi, lo));
      }

      System.out.println("\nRandom uuid");

      for (int i = 0; i < 10; i++) {
         System.out.println("my rnd UUID   : " + randomUUID(r));
         System.out.println("Java rnd UUID : " + UUID.randomUUID());
      }

      ArrayList<Benchmarker<String>> batch = new ArrayList<>();
      batch.add(new Benchmarker<String>("my toUUID(long,long)", " custom toUUID(long,long) implementation", 0.3) {
         public String calc(long i) {
            return UUIDgenerator.toUUID(i, i);
         }
      });
      batch.add(new Benchmarker<String>("java new UUID((long,long)", " java new UUID((long,long) implementation", 0.3) {
         public String calc(long i) {
            return new UUID(i, i).toString();
         }
      });
      batch.add(new Benchmarker<String>("my randomUUID(Random r)", " custom randomUUID(Random r) implementation", 0.3) {
         private final AbstractPDGFRandom rnd = r;

         public String calc(long i) {
            return UUIDgenerator.randomUUID(this.rnd);
         }
      });
      batch.add(new Benchmarker<String>("java UUID.randomUUID().", " java UUID.randomUUID() implementation", 0.3) {
         public String calc(long i) {
            return UUID.randomUUID().toString();
         }
      });
      BenchmarkExecutor.start(batch, 3000L, 3);
   }
}
