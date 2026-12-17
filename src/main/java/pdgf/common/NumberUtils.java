package pdgf.common;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.concurrent.TimeUnit;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.BenchmarkResult;
import pdgf.common.util.benchmarker.Benchmarker;

public class NumberUtils {
   public static final Long LONG_ZERO = new Long(0L);
   public static final Long LONG_ONE = new Long(1L);
   public static final Long LONG_MINUS_ONE = new Long(-1L);
   public static final Integer INTEGER_ZERO = new Integer(0);
   public static final Integer INTEGER_ONE = new Integer(1);
   public static final Integer INTEGER_MINUS_ONE = new Integer(-1);
   public static final Short SHORT_ZERO = new Short((short)0);
   public static final Short SHORT_ONE = new Short((short)1);
   public static final Short SHORT_MINUS_ONE = new Short((short)-1);
   public static final Byte BYTE_ZERO = new Byte((byte)0);
   public static final Byte BYTE_ONE = new Byte((byte)1);
   public static final Byte BYTE_MINUS_ONE = new Byte((byte)-1);
   public static final Double DOUBLE_ZERO = new Double(0.0);
   public static final Double DOUBLE_ONE = new Double(1.0);
   public static final Double DOUBLE_MINUS_ONE = new Double(-1.0);
   public static final Float FLOAT_ZERO = new Float(0.0F);
   public static final Float FLOAT_ONE = new Float(1.0F);
   public static final Float FLOAT_MINUS_ONE = new Float(-1.0F);
   public static final int INT_NOT_SET = Integer.MIN_VALUE;
   public static final long LONG_NOT_SET = -2147483648L;
   public static final double DOUBLE_NOT_SET = Double.NaN;
   public static final long TIMES_Million = 1000000L;
   private static final long TIMES_1000 = 1000L;
   private static final long TIMES_3600 = 3600L;
   private static final long TIMES_60 = 60L;
   private static final long BYTES_Kibi_MULTIPLIER = 1024L;
   private static final long BYTES_Mibi_MULTIPLIER = 1048576L;
   private static final long BYTES_Gibi_MULTIPLIER = 1073741824L;
   private static final double BYTES_Kibi_MULTIPLIER_d = 1024.0;
   private static final double BYTES_Mibi_MULTIPLIER_d = 1048576.0;
   private static final double BYTES_Gibi_MULTIPLIER_d = 1.0737418E9F;
   private static boolean si = false;
   private static final String prefixes = si ? "kMGTPE" : "KMGTPE";
   private static final long MAX_INT_PRIME = 2147483647L;
   private static final BigInteger BL_PRIME = new BigInteger("9223372036854775783");
   private static final long PERMUTATION_LONG_MAX = (long)Math.floor(Math.sqrt(4.611686E18F));
   private static final int RIGHT_int_MASK = 65535;
   private static final long RIGHT_long_MASK = 4294967295L;
   public static final double DEFAULT_DOUBLE_COMPARE_PRECICION = 1.0E-5;
   private static final long MULTMIN_RADIX_TEN = -922337203685477580L;
   private static final long N_MULTMAX_RADIX_TEN = -922337203685477580L;
   static final char[] DigitTens = new char[]{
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
      '9'
   };
   static final char[] DigitOnes = new char[]{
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
   private static final char[] longToNumberWithDecimalPlaces_padding = "-0.0000000000000000000000000000000000000000000000000000000000000000".toCharArray();

   public static String formatTime(long s) {
      return formatTime(s, TimeUnit.MILLISECONDS);
   }

   public static String formatTime(long s, TimeUnit precision) {
      long sec = s / 1000L;
      switch (precision) {
         case DAYS:
            return String.format("%ddays", sec / 3600L / 24L);
         case HOURS:
            return String.format("%dh:%02dm:%02ds:%03dms", sec / 3600L, sec % 3600L / 60L, sec % 60L, s % 1000L);
         case MINUTES:
            return String.format("%dh:%02dm", sec / 3600L, sec % 3600L / 60L);
         case SECONDS:
            return String.format("%dh:%02dm:%02ds", sec / 3600L, sec % 3600L / 60L, sec % 60L);
         case MILLISECONDS:
         default:
            return String.format("%dh:%02dm:%02ds:%03dms", sec / 3600L, sec % 3600L / 60L, sec % 60L, s % 1000L);
      }
   }

   public static String formatNanoTime(long s) {
      int nano = (int)(s % 1000000L);
      long x = TimeUnit.NANOSECONDS.toMillis(s);
      int milli = (int)(x % 1000L);
      x = TimeUnit.NANOSECONDS.toSeconds(s);
      int seconds = (int)(x % 60L);
      x = TimeUnit.NANOSECONDS.toMinutes(s);
      int minutes = (int)(x % 60L);
      x = TimeUnit.NANOSECONDS.toHours(s);
      int hours = (int)x;
      return String.format("%dh:%02dm:%02ds.%03dms.%06dns", hours, minutes, seconds, milli, nano);
   }

   public static String formatBytesPerMillisecond(long proccessingTime, long lastOutputSize) {
      if (proccessingTime >= 1L && lastOutputSize >= 1L) {
         long speed = lastOutputSize * 1000L / proccessingTime;
         return formatBytes(speed) + "/s";
      } else {
         return "0 B/s";
      }
   }

   public static String formatBytes(long bytes) {
      int unit = si ? 1000 : 1024;
      if (bytes < unit) {
         return bytes + " B";
      } else {
         int exp = (int)(Math.log(bytes) / Math.log(unit));
         String prefix = prefixes.charAt(exp - 1) + (si ? "" : "i");
         return String.format("%.1f %sB", bytes / Math.pow(unit, exp), prefix);
      }
   }

   public static int toInt(String str) {
      return toInt(str, 0);
   }

   public static int toInt(String str, int defaultValue) {
      if (str == null) {
         return defaultValue;
      } else {
         try {
            return Integer.parseInt(str);
         } catch (NumberFormatException var3) {
            return defaultValue;
         }
      }
   }

   public static long toLong(String str) {
      return toLong(str, 0L);
   }

   public static long toLong(String str, long defaultValue) {
      if (str == null) {
         return defaultValue;
      } else {
         try {
            return Long.parseLong(str);
         } catch (NumberFormatException var4) {
            return defaultValue;
         }
      }
   }

   public static float toFloat(String str) {
      return toFloat(str, 0.0F);
   }

   public static float toFloat(String str, float defaultValue) {
      if (str == null) {
         return defaultValue;
      } else {
         try {
            return Float.parseFloat(str);
         } catch (NumberFormatException var3) {
            return defaultValue;
         }
      }
   }

   public static double toDouble(String str) {
      return toDouble(str, 0.0);
   }

   public static double toDouble(String str, double defaultValue) {
      if (str == null) {
         return defaultValue;
      } else {
         try {
            return Double.parseDouble(str);
         } catch (NumberFormatException var4) {
            return defaultValue;
         }
      }
   }

   public static byte toByte(String str) {
      return toByte(str, (byte)0);
   }

   public static byte toByte(String str, byte defaultValue) {
      if (str == null) {
         return defaultValue;
      } else {
         try {
            return Byte.parseByte(str);
         } catch (NumberFormatException var3) {
            return defaultValue;
         }
      }
   }

   public static short toShort(String str) {
      return toShort(str, (short)0);
   }

   public static short toShort(String str, short defaultValue) {
      if (str == null) {
         return defaultValue;
      } else {
         try {
            return Short.parseShort(str);
         } catch (NumberFormatException var3) {
            return defaultValue;
         }
      }
   }

   public static Number createNumber(String str, boolean returnNull) throws NumberFormatException {
      if (str == null) {
         return null;
      } else if (isBlank(str)) {
         if (returnNull) {
            return null;
         } else {
            throw new NumberFormatException("A blank string is not a valid number");
         }
      } else if (str.startsWith("--")) {
         return null;
      } else if (!str.startsWith("0x") && !str.startsWith("-0x")) {
         char lastChar = str.charAt(str.length() - 1);
         int decPos = str.indexOf(46);
         int expPos = str.indexOf(101) + str.indexOf(69) + 1;
         String mant;
         String dec;
         if (decPos > -1) {
            if (expPos > -1) {
               if (expPos < decPos || expPos > str.length()) {
                  if (returnNull) {
                     return null;
                  } else {
                     throw new NumberFormatException(str + " is not a valid number.");
                  }
               }

               dec = str.substring(decPos + 1, expPos);
            } else {
               dec = str.substring(decPos + 1);
            }

            mant = str.substring(0, decPos);
         } else {
            if (expPos > -1) {
               if (expPos > str.length()) {
                  if (returnNull) {
                     return null;
                  }

                  throw new NumberFormatException(str + " is not a valid number.");
               }

               mant = str.substring(0, expPos);
            } else {
               mant = str;
            }

            dec = null;
         }

         if (!Character.isDigit(lastChar) && lastChar != '.') {
            String exp;
            if (expPos > -1 && expPos < str.length() - 1) {
               exp = str.substring(expPos + 1, str.length() - 1);
            } else {
               exp = null;
            }

            label243: {
               String numeric = str.substring(0, str.length() - 1);
               boolean allZeros = isAllZeros(mant) && isAllZeros(exp);
               switch (lastChar) {
                  case 'D':
                  case 'd':
                     break;
                  case 'F':
                  case 'f':
                     try {
                        Float f = createFloat(numeric);
                        if (f.isInfinite() || f == 0.0F && !allZeros) {
                           break;
                        }

                        return f;
                     } catch (NumberFormatException var16) {
                        break;
                     }
                  case 'L':
                  case 'l':
                     if (dec != null || exp != null || (numeric.charAt(0) != '-' || !isDigits(numeric.substring(1))) && !isDigits(numeric)) {
                        if (returnNull) {
                           return null;
                        }

                        throw new NumberFormatException(str + " is not a valid number.");
                     }

                     try {
                        return createLong(numeric);
                     } catch (NumberFormatException var12) {
                        return createBigInteger(numeric);
                     }
                  default:
                     break label243;
               }

               try {
                  Double d = createDouble(numeric);
                  if (!d.isInfinite() && (d.floatValue() != 0.0 || allZeros)) {
                     return d;
                  }
               } catch (NumberFormatException var15) {
               }

               try {
                  return createBigDecimal(numeric, returnNull);
               } catch (NumberFormatException var14) {
               }
            }

            if (returnNull) {
               return null;
            } else {
               throw new NumberFormatException(str + " is not a valid number.");
            }
         } else {
            String expx;
            if (expPos > -1 && expPos < str.length() - 1) {
               expx = str.substring(expPos + 1, str.length());
            } else {
               expx = null;
            }

            if (dec == null && expx == null) {
               try {
                  return createInteger(str);
               } catch (NumberFormatException var13) {
                  try {
                     return createLong(str);
                  } catch (NumberFormatException var11) {
                     return createBigInteger(str);
                  }
               }
            } else {
               boolean allZeros = isAllZeros(mant) && isAllZeros(expx);

               try {
                  Float f = createFloat(str);
                  if (!f.isInfinite() && (f != 0.0F || allZeros)) {
                     return f;
                  }
               } catch (NumberFormatException var18) {
               }

               try {
                  Double d = createDouble(str);
                  if (!d.isInfinite() && (d != 0.0 || allZeros)) {
                     return d;
                  }
               } catch (NumberFormatException var17) {
               }

               return createBigDecimal(str, returnNull);
            }
         }
      } else {
         return createInteger(str);
      }
   }

   public static boolean isBlank(String str) {
      int strLen;
      if (str != null && (strLen = str.length()) != 0) {
         for (int i = 0; i < strLen; i++) {
            if (!Character.isWhitespace(str.charAt(i))) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean isEmpty(String str) {
      return str == null || str.length() == 0;
   }

   private static boolean isAllZeros(String str) {
      if (str == null) {
         return true;
      } else {
         for (int i = str.length() - 1; i >= 0; i--) {
            if (str.charAt(i) != '0') {
               return false;
            }
         }

         return str.length() > 0;
      }
   }

   public static Float createFloat(String str) {
      return str == null ? null : Float.valueOf(str);
   }

   public static Double createDouble(String str) {
      return str == null ? null : Double.valueOf(str);
   }

   public static Integer createInteger(String str) {
      return str == null ? null : Integer.decode(str);
   }

   public static Long createLong(String str) {
      return str == null ? null : Long.valueOf(str);
   }

   public static BigInteger createBigInteger(String str) {
      return str == null ? null : new BigInteger(str);
   }

   public static BigDecimal createBigDecimal(String str, boolean returnNull) {
      if (str == null) {
         return null;
      } else if (isBlank(str)) {
         if (returnNull) {
            return null;
         } else {
            throw new NumberFormatException("A blank string is not a valid number");
         }
      } else {
         return new BigDecimal(str);
      }
   }

   public static long min(long... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         long min = array[0];

         for (int i = 1; i < array.length; i++) {
            if (array[i] < min) {
               min = array[i];
            }
         }

         return min;
      }
   }

   public static int min(int... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         int min = array[0];

         for (int j = 1; j < array.length; j++) {
            if (array[j] < min) {
               min = array[j];
            }
         }

         return min;
      }
   }

   public static short min(short... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         short min = array[0];

         for (int i = 1; i < array.length; i++) {
            if (array[i] < min) {
               min = array[i];
            }
         }

         return min;
      }
   }

   public static byte min(byte... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         byte min = array[0];

         for (int i = 1; i < array.length; i++) {
            if (array[i] < min) {
               min = array[i];
            }
         }

         return min;
      }
   }

   public static double min(double... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         double min = array[0];

         for (int i = 1; i < array.length; i++) {
            if (Double.isNaN(array[i])) {
               return Double.NaN;
            }

            if (array[i] < min) {
               min = array[i];
            }
         }

         return min;
      }
   }

   public static float min(float... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         float min = array[0];

         for (int i = 1; i < array.length; i++) {
            if (Float.isNaN(array[i])) {
               return Float.NaN;
            }

            if (array[i] < min) {
               min = array[i];
            }
         }

         return min;
      }
   }

   public static long max(long... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         long max = array[0];

         for (int j = 1; j < array.length; j++) {
            if (array[j] > max) {
               max = array[j];
            }
         }

         return max;
      }
   }

   public static int max(int... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         int max = array[0];

         for (int j = 1; j < array.length; j++) {
            if (array[j] > max) {
               max = array[j];
            }
         }

         return max;
      }
   }

   public static short max(short... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         short max = array[0];

         for (int i = 1; i < array.length; i++) {
            if (array[i] > max) {
               max = array[i];
            }
         }

         return max;
      }
   }

   public static byte max(byte... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         byte max = array[0];

         for (int i = 1; i < array.length; i++) {
            if (array[i] > max) {
               max = array[i];
            }
         }

         return max;
      }
   }

   public static double max(double... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         double max = array[0];

         for (int j = 1; j < array.length; j++) {
            if (Double.isNaN(array[j])) {
               return Double.NaN;
            }

            if (array[j] > max) {
               max = array[j];
            }
         }

         return max;
      }
   }

   public static float max(float... array) {
      if (array == null) {
         throw new IllegalArgumentException("The Array must not be null");
      } else if (array.length == 0) {
         throw new IllegalArgumentException("Array cannot be empty.");
      } else {
         float max = array[0];

         for (int j = 1; j < array.length; j++) {
            if (Float.isNaN(array[j])) {
               return Float.NaN;
            }

            if (array[j] > max) {
               max = array[j];
            }
         }

         return max;
      }
   }

   public static long min(long a, long b, long c) {
      if (b < a) {
         a = b;
      }

      if (c < a) {
         a = c;
      }

      return a;
   }

   public static int min(int a, int b, int c) {
      if (b < a) {
         a = b;
      }

      if (c < a) {
         a = c;
      }

      return a;
   }

   public static short min(short a, short b, short c) {
      if (b < a) {
         a = b;
      }

      if (c < a) {
         a = c;
      }

      return a;
   }

   public static byte min(byte a, byte b, byte c) {
      if (b < a) {
         a = b;
      }

      if (c < a) {
         a = c;
      }

      return a;
   }

   public static double min(double a, double b, double c) {
      return Math.min(Math.min(a, b), c);
   }

   public static float min(float a, float b, float c) {
      return Math.min(Math.min(a, b), c);
   }

   public static long max(long a, long b, long c) {
      if (b > a) {
         a = b;
      }

      if (c > a) {
         a = c;
      }

      return a;
   }

   public static int max(int a, int b, int c) {
      if (b > a) {
         a = b;
      }

      if (c > a) {
         a = c;
      }

      return a;
   }

   public static short max(short a, short b, short c) {
      if (b > a) {
         a = b;
      }

      if (c > a) {
         a = c;
      }

      return a;
   }

   public static byte max(byte a, byte b, byte c) {
      if (b > a) {
         a = b;
      }

      if (c > a) {
         a = c;
      }

      return a;
   }

   public static double max(double a, double b, double c) {
      return Math.max(Math.max(a, b), c);
   }

   public static float max(float a, float b, float c) {
      return Math.max(Math.max(a, b), c);
   }

   public static int compare(double lhs, double rhs) {
      if (lhs < rhs) {
         return -1;
      } else if (lhs > rhs) {
         return 1;
      } else {
         long lhsBits = Double.doubleToLongBits(lhs);
         long rhsBits = Double.doubleToLongBits(rhs);
         if (lhsBits == rhsBits) {
            return 0;
         } else {
            return lhsBits < rhsBits ? -1 : 1;
         }
      }
   }

   public static int compare(long x, long y) {
      return x < y ? -1 : (x == y ? 0 : 1);
   }

   public static int compare(int x, int y) {
      return x < y ? -1 : (x == y ? 0 : 1);
   }

   public static int compare(float lhs, float rhs) {
      if (lhs < rhs) {
         return -1;
      } else if (lhs > rhs) {
         return 1;
      } else {
         int lhsBits = Float.floatToIntBits(lhs);
         int rhsBits = Float.floatToIntBits(rhs);
         if (lhsBits == rhsBits) {
            return 0;
         } else {
            return lhsBits < rhsBits ? -1 : 1;
         }
      }
   }

   public static boolean isDigits(String str) {
      if (isEmpty(str)) {
         return false;
      } else {
         for (int i = 0; i < str.length(); i++) {
            if (!Character.isDigit(str.charAt(i))) {
               return false;
            }
         }

         return true;
      }
   }

   public static boolean isNumber(String str) {
      if (isEmpty(str)) {
         return false;
      } else {
         char[] chars = str.toCharArray();
         int sz = chars.length;
         boolean hasExp = false;
         boolean hasDecPoint = false;
         boolean allowSigns = false;
         boolean foundDigit = false;
         int start = chars[0] == '-' ? 1 : 0;
         if (sz > start + 1 && chars[start] == '0' && chars[start + 1] == 'x') {
            int i = start + 2;
            if (i == sz) {
               return false;
            } else {
               while (i < chars.length) {
                  if ((chars[i] < '0' || chars[i] > '9') && (chars[i] < 'a' || chars[i] > 'f') && (chars[i] < 'A' || chars[i] > 'F')) {
                     return false;
                  }

                  i++;
               }

               return true;
            }
         } else {
            sz--;

            int i;
            for (i = start; i < sz || i < sz + 1 && allowSigns && !foundDigit; i++) {
               if (chars[i] >= '0' && chars[i] <= '9') {
                  foundDigit = true;
                  allowSigns = false;
               } else if (chars[i] == '.') {
                  if (hasDecPoint || hasExp) {
                     return false;
                  }

                  hasDecPoint = true;
               } else if (chars[i] != 'e' && chars[i] != 'E') {
                  if (chars[i] != '+' && chars[i] != '-') {
                     return false;
                  }

                  if (!allowSigns) {
                     return false;
                  }

                  allowSigns = false;
                  foundDigit = false;
               } else {
                  if (hasExp) {
                     return false;
                  }

                  if (!foundDigit) {
                     return false;
                  }

                  hasExp = true;
                  allowSigns = true;
               }
            }

            if (i < chars.length) {
               if (chars[i] >= '0' && chars[i] <= '9') {
                  return true;
               } else if (chars[i] == 'e' || chars[i] == 'E') {
                  return false;
               } else if (chars[i] == '.') {
                  return !hasDecPoint && !hasExp ? foundDigit : false;
               } else if (allowSigns || chars[i] != 'd' && chars[i] != 'D' && chars[i] != 'f' && chars[i] != 'F') {
                  return chars[i] != 'l' && chars[i] != 'L' ? false : foundDigit && !hasExp;
               } else {
                  return foundDigit;
               }
            } else {
               return !allowSigns && foundDigit;
            }
         }
      }
   }

   public static long getSimplePermutation(long value, long maxValue, long seed) {
      if (maxValue < PERMUTATION_LONG_MAX) {
         return (seed + value) * 2147483647L % maxValue;
      } else {
         BigInteger biValue = BigInteger.valueOf(value);
         BigInteger bimaxValue = BigInteger.valueOf(maxValue);
         BigInteger biSeed = BigInteger.valueOf(seed);
         BigInteger solution = BL_PRIME.multiply(biValue.add(biSeed)).remainder(bimaxValue);
         return solution.longValue();
      }
   }

   public static int getIntegetDigit(int number, int pos) {
      number /= pow(10, pos);
      return number % 10;
   }

   public static double roundDoubleFast(double num, int precision, int mode) {
      switch (mode) {
         case 0:
            return roundDoubleFastUp(num, precision);
         case 1:
            return roundDoubleFastDown(num, precision);
         case 2:
            return roundDoubleFastCeil(num, precision);
         case 3:
            return roundDoubleFastFloor(num, precision);
         case 4:
            return roundDoubleFastHalfUp(num, precision);
         case 5:
            return roundDoubleFastHafDown(num, precision);
         case 6:
            return roundDoubleFastHalfEven(num, precision);
         case 7:
         default:
            throw new IllegalArgumentException("Unsupported fast rounding method:" + mode);
      }
   }

   public static double roundDoubleFast(double num, int precision, RoundingMode mode) {
      switch (mode) {
         case UP:
            return roundDoubleFastUp(num, precision);
         case DOWN:
            return roundDoubleFastDown(num, precision);
         case HALF_EVEN:
            return roundDoubleFastHalfEven(num, precision);
         case HALF_UP:
            return roundDoubleFastHalfUp(num, precision);
         case FLOOR:
            return roundDoubleFastFloor(num, precision);
         case CEILING:
            return roundDoubleFastCeil(num, precision);
         case HALF_DOWN:
            return roundDoubleFastHafDown(num, precision);
         case UNNECESSARY:
         default:
            throw new IllegalArgumentException("Unsupported fast rounding method:" + mode);
      }
   }

   public static long doubleToScaledLongFast(double num, int precision, RoundingMode mode) {
      switch (mode) {
         case UP:
            return doubleToScaledLongFastUp(num, precision);
         case DOWN:
            return doubleToScaledLongFastDown(num, precision);
         case HALF_EVEN:
            return doubleToScaledLongFastHalfEven(num, precision);
         case HALF_UP:
            return doubleToScaledLongFastHalfUp(num, precision);
         case FLOOR:
            return doubleToScaledLongFastFloor(num, precision);
         case CEILING:
            return doubleToScaledLongFastCeil(num, precision);
         case HALF_DOWN:
            return doubleToScaledLongFastHafDown(num, precision);
         case UNNECESSARY:
         default:
            throw new IllegalArgumentException("Unsupported fast rounding method:" + mode);
      }
   }

   public static double roundDoubleFastHalfUp(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      double result = Math.round((neg ? -num : num) * pow) / pow;
      return neg ? -result : result;
   }

   public static double roundDoubleFastDown(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      double result = Math.floor((neg ? -num : num) * pow) / pow;
      return neg ? -result : result;
   }

   public static double roundDoubleFastUp(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      double result = Math.ceil((neg ? -num : num) * pow) / pow;
      return neg ? -result : result;
   }

   public static double roundDoubleFastFloor(double num, int precision) {
      double pow = pow(10L, precision);
      return Math.floor(num * pow) / pow;
   }

   public static double roundDoubleFastCeil(double num, int precision) {
      double pow = pow(10L, precision);
      return Math.ceil(num * pow) / pow;
   }

   public static double roundDoubleFastHafDown(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      double scaled = neg ? -num * pow : num * pow;
      double floored = Math.floor(scaled);
      double result;
      if (scaled - floored > 0.5) {
         result = (floored + 1.0) / pow;
      } else {
         result = floored / pow;
      }

      return neg ? -result : result;
   }

   public static double roundDoubleFastHalfEven(double num, int precision) {
      boolean neg = num < 0.0;
      double pow = pow(10L, precision);
      double scaled = neg ? -num * pow : num * pow;
      double result;
      if (((long)scaled & 1L) == 0L) {
         double floored = Math.floor(scaled);
         if (scaled - floored > 0.5) {
            result = (floored + 1.0) / pow;
         } else {
            result = floored / pow;
         }
      } else {
         result = Math.round(scaled) / pow;
      }

      return neg ? -result : result;
   }

   public static long doubleToScaledLongFastHalfUp(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      long result = Math.round((neg ? -num : num) * pow);
      return neg ? -result : result;
   }

   public static long doubleToScaledLongFastDown(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      long result = (long)Math.floor((neg ? -num : num) * pow);
      return neg ? -result : result;
   }

   public static long doubleToScaledLongFastUp(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      long result = (long)Math.ceil((neg ? -num : num) * pow);
      return neg ? -result : result;
   }

   public static long doubleToScaledLongFastFloor(double num, int precision) {
      double pow = pow(10L, precision);
      return (long)Math.floor(num * pow);
   }

   public static long doubleToScaledLongFastCeil(double num, int precision) {
      double pow = pow(10L, precision);
      return (long)Math.ceil(num * pow);
   }

   public static long doubleToScaledLongFastHafDown(double num, int precision) {
      double pow = pow(10L, precision);
      boolean neg = num < 0.0;
      double scaled = neg ? -num * pow : num * pow;
      double floored = Math.floor(scaled);
      long result;
      if (scaled - floored > 0.5) {
         result = (long)(floored + 1.0);
      } else {
         result = (long)floored;
      }

      return neg ? -result : result;
   }

   public static long doubleToScaledLongFastHalfEven(double num, int precision) {
      boolean neg = num < 0.0;
      double pow = pow(10L, precision);
      double scaled = neg ? -num * pow : num * pow;
      long result;
      if (((long)scaled & 1L) == 0L) {
         double floored = Math.floor(scaled);
         if (scaled - floored > 0.5) {
            result = (long)(floored + 1.0);
         } else {
            result = (long)floored;
         }
      } else {
         result = Math.round(scaled);
      }

      return neg ? -result : result;
   }

   public static double roundDouble(double value, int places, RoundingMode mode) {
      return new BigDecimal(value).setScale(places, mode).doubleValue();
   }

   public static double sq(double x) {
      return x * x;
   }

   public static int pow(int k, int e) {
      if (e < 0) {
         throwNegativeExponentException(e);
      }

      int result = 1;

      for (int k2p = k; e != 0; e >>= 1) {
         if ((e & 1) != 0) {
            result *= k2p;
         }

         k2p *= k2p;
      }

      return result;
   }

   private static void throwNegativeExponentException(long e) {
      throw new IllegalArgumentException("Exponent e is negaitve: " + e);
   }

   public static int pow(int k, long e) {
      if (e < 0L) {
         throwNegativeExponentException(e);
      }

      int result = 1;

      for (int k2p = k; e != 0L; e >>= 1) {
         if ((e & 1L) != 0L) {
            result *= k2p;
         }

         k2p *= k2p;
      }

      return result;
   }

   public static long pow(long k, int e) {
      if (e < 0) {
         throwNegativeExponentException(e);
      }

      long result = 1L;

      for (long k2p = k; e != 0; e >>= 1) {
         if ((e & 1) != 0) {
            result *= k2p;
         }

         k2p *= k2p;
      }

      return result;
   }

   public static double pow(double k, double e) {
      return Math.pow(k, e);
   }

   public static long pow(long k, long e) {
      if (e < 0L) {
         throwNegativeExponentException(e);
      }

      long result = 1L;

      for (long k2p = k; e != 0L; e >>= 1) {
         if ((e & 1L) != 0L) {
            result *= k2p;
         }

         k2p *= k2p;
      }

      return result;
   }

   public static boolean isPowOf2(int n) {
      return (n & -n) == n;
   }

   public static boolean isPowOf2(long n) {
      return (n & -n) == n;
   }

   public static int ceilingNextPowerOfTwo(int x) {
      return 1 << 32 - Integer.numberOfLeadingZeros(x - 1);
   }

   public static long sq(long x) {
      return x * x;
   }

   public static int sq(int x) {
      return x * x;
   }

   public static int pack(short left, short right) {
      return left << 16 | right & 65535;
   }

   public static long pack(int left, int right) {
      return (long)left << 32 | right & 4294967295L;
   }

   public static short unpackLeft(int packed) {
      return (short)(packed >>> 16);
   }

   public static short unpackRight(int packed) {
      return (short)(packed & 65535);
   }

   public static int unpackLeft(long packed) {
      return (int)(packed >>> 32);
   }

   public static int unpackRight(long packed) {
      return (int)(packed & 4294967295L);
   }

   public static boolean compareDoubleWithPrecision(double a, double b) {
      return Math.abs(a - b) < 1.0E-5;
   }

   public static boolean compareDoubleWithPrecision(double a, double b, double precicion) {
      return Math.abs(a - b) < precicion;
   }

   public static char[] longToChars(long i) {
      if (i == Long.MIN_VALUE) {
         return "-9223372036854775808".toCharArray();
      } else {
         int size = longStringSize(i);
         char[] buf = new char[size];
         getLongChars(i, size, buf);
         return buf;
      }
   }

   public static int longToChars(long i, int start, char[] buf) {
      if (i == Long.MIN_VALUE) {
         "-9223372036854775808".getChars(0, 20, buf, start);
         return start + 20;
      } else {
         int size = longStringSize(i);
         getLongChars(i, start + size, buf);
         return size;
      }
   }

   private static void getLongChars(long i, int index, char[] buf) {
      int charPos = index;
      char sign = 0;
      if (i < 0L) {
         sign = '-';
         i = -i;
      }

      while (i > 2147483647L) {
         long q = i / 100L;
         int r = (int)(i - ((q << 6) + (q << 5) + (q << 2)));
         i = q;
         buf[--charPos] = DigitOnes[r];
         buf[--charPos] = DigitTens[r];
      }

      int i2 = (int)i;

      while (i2 >= 65536) {
         int q2 = i2 / 100;
         int r = i2 - ((q2 << 6) + (q2 << 5) + (q2 << 2));
         i2 = q2;
         buf[--charPos] = DigitOnes[r];
         buf[--charPos] = DigitTens[r];
      }

      int q2;
      do {
         q2 = i2 * 52429 >>> 19;
         int r = i2 - ((q2 << 3) + (q2 << 1));
         buf[--charPos] = digits[r];
         i2 = q2;
      } while (q2 != 0);

      if (sign != 0) {
         buf[--charPos] = sign;
      }
   }

   public static int longStringSize(long x) {
      int negativ = 0;
      if (x < 0L) {
         x = -x;
         negativ = 1;
      }

      long p = 10L;

      for (int i = 1; i < 19; i++) {
         if (x < p) {
            return i + negativ;
         }

         p = 10L * p;
      }

      return 19 + negativ;
   }

   private static char[] longToNumberWithDecimalPlaces_old(long longValue, int decimalPlaces) {
      char[] value = longToChars(longValue);
      if (decimalPlaces <= 0) {
         return value;
      } else {
         int decimalPointPosition = value.length - decimalPlaces;
         int copyStart = value[0] == '-' ? 1 : 0;
         char[] formatedValue;
         if (decimalPointPosition < 1 || decimalPointPosition < 2 && copyStart == 1) {
            int pos = 0;
            formatedValue = new char[value.length - (decimalPointPosition - copyStart) + 2];
            if (copyStart == 1) {
               formatedValue[pos++] = '-';
            }

            formatedValue[pos++] = '0';
            formatedValue[pos++] = '.';

            for (int i = 0; i < -(decimalPointPosition - copyStart); i++) {
               formatedValue[pos++] = '0';
            }

            System.arraycopy(value, copyStart, formatedValue, pos, value.length - copyStart);
         } else {
            formatedValue = new char[value.length + 1];
            System.arraycopy(value, 0, formatedValue, 0, decimalPointPosition);
            formatedValue[decimalPointPosition] = '.';
            System.arraycopy(value, decimalPointPosition, formatedValue, decimalPointPosition + 1, value.length - decimalPointPosition);
         }

         return formatedValue;
      }
   }

   public static char[] longToNumberWithDecimalPlaces(long longValue, int decimalPlaces) {
      if (decimalPlaces <= 0) {
         return longToChars(longValue);
      } else {
         int longStrSize = longValue == Long.MIN_VALUE ? 20 : longStringSize(longValue);
         int sign = longValue < 0L ? 1 : 0;
         int pointPos = longStrSize - decimalPlaces - sign;
         char[] formatedValue;
         if (pointPos < 1) {
            int padding = -pointPos + 2 + sign;
            int finalSize = longStrSize + -pointPos + 2;
            formatedValue = new char[finalSize];
            if (longStrSize == 20) {
               "9223372036854775808".getChars(0, 19, formatedValue, padding);
            } else {
               getLongChars(longValue, finalSize, formatedValue);
            }

            System.arraycopy(longToNumberWithDecimalPlaces_padding, 1 - sign, formatedValue, 0, padding);
         } else {
            int finalSize = longStrSize + 1;
            formatedValue = new char[finalSize];
            if (longStrSize == 20) {
               "-9223372036854775808".getChars(0, longStrSize, formatedValue, 0);
            } else {
               getLongChars(longValue, finalSize - 1, formatedValue);
            }

            int offset = finalSize - decimalPlaces - 1;
            System.arraycopy(formatedValue, offset, formatedValue, offset + 1, decimalPlaces);
            formatedValue[offset] = '.';
         }

         return formatedValue;
      }
   }

   private static void getLongChars(long i, int index, StringBuilder buf) {
      int charPos = index;
      char sign = 0;
      if (i < 0L) {
         sign = '-';
         i = -i;
      }

      while (i > 2147483647L) {
         long q = i / 100L;
         int r = (int)(i - ((q << 6) + (q << 5) + (q << 2)));
         i = q;
         buf.setCharAt(--charPos, DigitOnes[r]);
         buf.setCharAt(--charPos, DigitTens[r]);
      }

      int i2 = (int)i;

      while (i2 >= 65536) {
         int q2 = i2 / 100;
         int r = i2 - ((q2 << 6) + (q2 << 5) + (q2 << 2));
         i2 = q2;
         buf.setCharAt(--charPos, DigitOnes[r]);
         buf.setCharAt(--charPos, DigitTens[r]);
      }

      int q2;
      do {
         q2 = i2 * 52429 >>> 19;
         int r = i2 - ((q2 << 3) + (q2 << 1));
         buf.setCharAt(--charPos, digits[r]);
         i2 = q2;
      } while (q2 != 0);

      if (sign != 0) {
         buf.setCharAt(--charPos, digits[sign]);
      }
   }

   private static int longToChars(long i, StringBuilder sb) {
      int start = sb.length();
      if (i == Long.MIN_VALUE) {
         sb.append("-9223372036854775808");
      }

      int size = start + longStringSize(i);
      sb.setLength(size);
      getLongChars(i, size, sb);
      return size;
   }

   private static void longToNumberWithDecimalPlaces(long longValue, int decimalPlaces, StringBuilder sb) {
      if (decimalPlaces == 0) {
         longToChars(longValue, sb);
      } else {
         char[] value = longToChars(longValue);
         int decimalPointPosition = value.length - decimalPlaces;
         int copyStart = value[0] == '-' ? 1 : 0;
         if (decimalPointPosition < 1 || decimalPointPosition < 2 && copyStart == 1) {
            if (copyStart == 1) {
               sb.append('-');
            }

            sb.append('0');
            sb.append('.');

            for (int i = 0; i < -(decimalPointPosition - copyStart); i++) {
               sb.append('0');
            }

            sb.append(value, copyStart, value.length - copyStart);
         } else {
            sb.append(value, 0, decimalPointPosition);
            sb.append('.');
            sb.append(value, decimalPointPosition, value.length - decimalPointPosition);
         }
      }
   }

   private static char[] fastdts(double d, int p) {
      long scaled = (long)(d * pow(10, p) + 0.5);
      return longToNumberWithDecimalPlaces(scaled, p);
   }

   private static void fastdts(double d, int p, StringBuilder sb) {
      long scaled = (long)(d * pow(10, p) + 0.5);
      longToNumberWithDecimalPlaces(scaled, p, sb);
   }

   public static void main(String[] args) {
      long[] nums = new long[]{0L, 1L, 123L, -123L, 12345L, -12345L, Long.MAX_VALUE, Long.MIN_VALUE};
      int[] decimalPlaces = new int[]{-1, 0, 1, 3, 5};

      for (int i = 0; i < decimalPlaces.length; i++) {
         for (int j = 0; j < nums.length; j++) {
            String a = "'" + String.valueOf(longToNumberWithDecimalPlaces(nums[j], decimalPlaces[i])) + "'";
            String b = "'" + String.valueOf(longToNumberWithDecimalPlaces_old(nums[j], decimalPlaces[i])) + "'";
            System.out.printf("%s : %24s  %24s\n", a.equals(b), a, b);
         }
      }

      ArrayList<Benchmarker<Integer>> batch = new ArrayList<>();
      long[] maxVals = new long[]{256L, 65536L, 4611686018427387904L};
      int[] decPlaces = new int[]{0, 1, 3, 6};

      for (int j = 0; j < decPlaces.length; j++) {
         for (int i = 0; i < maxVals.length; i++) {
            final long curMax = maxVals[i] - 1L;
            final int cuDecPlaces = decPlaces[j];
            batch.add(new Benchmarker<Integer>("longToNumberWithDecimalPlaces(" + curMax + "," + cuDecPlaces + ")", "", 0.3) {
               public Integer calc(long i) {
                  long val = i & curMax;
                  return NumberUtils.longToNumberWithDecimalPlaces(val, cuDecPlaces).length;
               }
            });
            batch.add(new Benchmarker<Integer>("longToNumberWithDecimalPlaces_old(" + curMax + "," + cuDecPlaces + ")", "", 0.3) {
               public Integer calc(long i) {
                  long val = i & curMax;
                  return NumberUtils.longToNumberWithDecimalPlaces_old(val, cuDecPlaces).length;
               }
            });
         }
      }

      BenchmarkResult[] results = BenchmarkExecutor.start(batch, 3000L, 3);
      Arrays.sort(results, new Comparator<BenchmarkResult>() {
         public int compare(BenchmarkResult o1, BenchmarkResult o2) {
            return NumberUtils.compare(o1.getIDX(), o2.getIDX());
         }
      });
      System.out.println("\n");
      BenchmarkExecutor.printResults(results);
      System.exit(0);
      double[] doubles = new double[]{1.55, 1.550001, 1.549999, 1.25, 1.16, 1.11, 1.1, -1.0, -1.11, -1.16, -1.25, -1.55};
      System.out.print("\t\t\t");

      for (RoundingMode mode : RoundingMode.values()) {
         if (mode != RoundingMode.UNNECESSARY) {
            System.out.print(mode + "\t\t\t\t");
         }
      }

      System.out.println();
      int places = 1;
      DecimalFormat nf = new DecimalFormat("0.0");

      for (double d : doubles) {
         System.out.print("roundDouble(" + d + ")\t ");

         for (RoundingMode modex : RoundingMode.values()) {
            nf.setRoundingMode(modex);
            if (modex != RoundingMode.UNNECESSARY) {
               double d1 = roundDoubleFast(d, places, modex);
               double d2 = roundDouble(d, places, modex);
               String d3 = nf.format(d);
               System.out.print(d1 + "\t" + d2 + "\t" + d3 + "\t" + (d1 == d2) + "\t");
            }
         }

         System.out.println();
      }

      benchmarkRoundingModes();
      System.exit(0);
      StringBuilder sb = new StringBuilder();
      longToNumberWithDecimalPlaces(1234567L, 3, sb);
      System.out.println(sb);
      System.out.println("'" + new String(longToNumberWithDecimalPlaces(1234567L, 3)) + "'");
      System.out.println("'" + new String(longToNumberWithDecimalPlaces(-1234567L, 3)) + "'");
      System.out.println("'" + new String(longToNumberWithDecimalPlaces(567L, 3)) + "'");
      System.out.println("'" + new String(longToNumberWithDecimalPlaces(67L, 3)) + "'");
      System.out.println("'" + new String(longToNumberWithDecimalPlaces(567L, 0)) + "'");
      System.out.println("'" + new String(fastdts(123.45673452345, 3)) + "'");
      System.out.println("'" + new String(fastdts(-123.422567, 3)) + "'");
      System.out.println("'" + new String(fastdts(0.5, 3)) + "'");
      System.out.println("'" + new String(fastdts(0.067, 3)) + "'");
      System.out.println("'" + new String(fastdts(0.00567, 3)) + "'");
   }

   private static void benchmarkRoundingModes() {
   }
}
