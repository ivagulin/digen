package pdgf.util.io.generator;

import java.text.DecimalFormat;
import java.text.FieldPosition;
import pdgf.util.caching.AppendableCache;

class FastDoubleToString {
   public static final char[] INFINITY = new char[]{'I', 'n', 'f', 'i', 'n', 'i', 't', 'y'};
   public static final char[] NaN = new char[]{'N', 'a', 'N'};
   public static final char[][] ZEROS = new char[][]{
      new char[0],
      {'0'},
      {'0', '0'},
      {'0', '0', '0'},
      {'0', '0', '0', '0'},
      {'0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'},
      {'0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0', '0'}
   };
   public static final char[] NEGATIVE_INFINITY = new char[]{'-', 'I', 'n', 'f', 'i', 'n', 'i', 't', 'y'};
   public static final char[] POSITIVE_INFINITY = new char[]{'I', 'n', 'f', 'i', 'n', 'i', 't', 'y'};
   public static final char[] DOUBLE_ZERO = new char[]{'0', '.', '0'};
   public static final char[] DOUBLE_ZERO2 = new char[]{'0', '.', '0', '0'};
   public static final char[] DOUBLE_ZERO0 = new char[]{'0', '.'};
   public static final char[] DOT_ZERO = new char[]{'.', '0'};
   private static final char[] charForDigit = new char[]{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9'};
   private static final long DoubleSignMask = Long.MIN_VALUE;
   private static final long DoubleExpMask = 9218868437227405312L;
   private static final long DoubleFractMask = 4503599627370495L;
   private static final int DoubleExpShift = 52;
   private static final int DoubleExpBias = 1023;
   private static final double[] d_tenthPowers = new double[]{
      10.0E-324,
      10.0E-323,
      1.0E-321,
      1.0E-320,
      1.0E-319,
      1.0E-318,
      1.0E-317,
      1.0E-316,
      1.0E-315,
      1.0E-314,
      1.0E-313,
      1.0E-312,
      1.0E-311,
      1.0E-310,
      1.0E-309,
      1.0E-308,
      1.0E-307,
      1.0E-306,
      1.0E-305,
      1.0E-304,
      1.0E-303,
      1.0E-302,
      1.0E-301,
      1.0E-300,
      1.0E-299,
      1.0E-298,
      1.0E-297,
      1.0E-296,
      1.0E-295,
      1.0E-294,
      1.0E-293,
      1.0E-292,
      1.0E-291,
      1.0E-290,
      1.0E-289,
      1.0E-288,
      1.0E-287,
      1.0E-286,
      1.0E-285,
      1.0E-284,
      1.0E-283,
      1.0E-282,
      1.0E-281,
      1.0E-280,
      1.0E-279,
      1.0E-278,
      1.0E-277,
      1.0E-276,
      1.0E-275,
      1.0E-274,
      1.0E-273,
      1.0E-272,
      1.0E-271,
      1.0E-270,
      1.0E-269,
      1.0E-268,
      1.0E-267,
      1.0E-266,
      1.0E-265,
      1.0E-264,
      1.0E-263,
      1.0E-262,
      1.0E-261,
      1.0E-260,
      1.0E-259,
      1.0E-258,
      1.0E-257,
      1.0E-256,
      1.0E-255,
      1.0E-254,
      1.0E-253,
      1.0E-252,
      1.0E-251,
      1.0E-250,
      1.0E-249,
      1.0E-248,
      1.0E-247,
      1.0E-246,
      1.0E-245,
      1.0E-244,
      1.0E-243,
      1.0E-242,
      1.0E-241,
      1.0E-240,
      1.0E-239,
      1.0E-238,
      1.0E-237,
      1.0E-236,
      1.0E-235,
      1.0E-234,
      1.0E-233,
      1.0E-232,
      1.0E-231,
      1.0E-230,
      1.0E-229,
      1.0E-228,
      1.0E-227,
      1.0E-226,
      1.0E-225,
      1.0E-224,
      1.0E-223,
      1.0E-222,
      1.0E-221,
      1.0E-220,
      1.0E-219,
      1.0E-218,
      1.0E-217,
      1.0E-216,
      1.0E-215,
      1.0E-214,
      1.0E-213,
      1.0E-212,
      1.0E-211,
      1.0E-210,
      1.0E-209,
      1.0E-208,
      1.0E-207,
      1.0E-206,
      1.0E-205,
      1.0E-204,
      1.0E-203,
      1.0E-202,
      1.0E-201,
      1.0E-200,
      1.0E-199,
      1.0E-198,
      1.0E-197,
      1.0E-196,
      1.0E-195,
      1.0E-194,
      1.0E-193,
      1.0E-192,
      1.0E-191,
      1.0E-190,
      1.0E-189,
      1.0E-188,
      1.0E-187,
      1.0E-186,
      1.0E-185,
      1.0E-184,
      1.0E-183,
      1.0E-182,
      1.0E-181,
      1.0E-180,
      1.0E-179,
      1.0E-178,
      1.0E-177,
      1.0E-176,
      1.0E-175,
      1.0E-174,
      1.0E-173,
      1.0E-172,
      1.0E-171,
      1.0E-170,
      1.0E-169,
      1.0E-168,
      1.0E-167,
      1.0E-166,
      1.0E-165,
      1.0E-164,
      1.0E-163,
      1.0E-162,
      1.0E-161,
      1.0E-160,
      1.0E-159,
      1.0E-158,
      1.0E-157,
      1.0E-156,
      1.0E-155,
      1.0E-154,
      1.0E-153,
      1.0E-152,
      1.0E-151,
      1.0E-150,
      1.0E-149,
      1.0E-148,
      1.0E-147,
      1.0E-146,
      1.0E-145,
      1.0E-144,
      1.0E-143,
      1.0E-142,
      1.0E-141,
      1.0E-140,
      1.0E-139,
      1.0E-138,
      1.0E-137,
      1.0E-136,
      1.0E-135,
      1.0E-134,
      1.0E-133,
      1.0E-132,
      1.0E-131,
      1.0E-130,
      1.0E-129,
      1.0E-128,
      1.0E-127,
      1.0E-126,
      1.0E-125,
      1.0E-124,
      1.0E-123,
      1.0E-122,
      1.0E-121,
      1.0E-120,
      1.0E-119,
      1.0E-118,
      1.0E-117,
      1.0E-116,
      1.0E-115,
      1.0E-114,
      1.0E-113,
      1.0E-112,
      1.0E-111,
      1.0E-110,
      1.0E-109,
      1.0E-108,
      1.0E-107,
      1.0E-106,
      1.0E-105,
      1.0E-104,
      1.0E-103,
      1.0E-102,
      1.0E-101,
      1.0E-100,
      1.0E-99,
      1.0E-98,
      1.0E-97,
      1.0E-96,
      1.0E-95,
      1.0E-94,
      1.0E-93,
      1.0E-92,
      1.0E-91,
      1.0E-90,
      1.0E-89,
      1.0E-88,
      1.0E-87,
      1.0E-86,
      1.0E-85,
      1.0E-84,
      1.0E-83,
      1.0E-82,
      1.0E-81,
      1.0E-80,
      1.0E-79,
      1.0E-78,
      1.0E-77,
      1.0E-76,
      1.0E-75,
      1.0E-74,
      1.0E-73,
      1.0E-72,
      1.0E-71,
      1.0E-70,
      1.0E-69,
      1.0E-68,
      1.0E-67,
      1.0E-66,
      1.0E-65,
      1.0E-64,
      1.0E-63,
      1.0E-62,
      1.0E-61,
      1.0E-60,
      1.0E-59,
      1.0E-58,
      1.0E-57,
      1.0E-56,
      1.0E-55,
      1.0E-54,
      1.0E-53,
      1.0E-52,
      1.0E-51,
      1.0E-50,
      1.0E-49,
      1.0E-48,
      1.0E-47,
      1.0E-46,
      1.0E-45,
      1.0E-44,
      1.0E-43,
      1.0E-42,
      1.0E-41,
      1.0E-40,
      1.0E-39,
      1.0E-38,
      1.0E-37,
      1.0E-36,
      1.0E-35,
      1.0E-34,
      1.0E-33,
      1.0E-32,
      1.0E-31,
      1.0E-30,
      1.0E-29,
      1.0E-28,
      1.0E-27,
      1.0E-26,
      1.0E-25,
      1.0E-24,
      1.0E-23,
      1.0E-22,
      1.0E-21,
      1.0E-20,
      1.0E-19,
      1.0E-18,
      1.0E-17,
      1.0E-16,
      1.0E-15,
      1.0E-14,
      1.0E-13,
      1.0E-12,
      1.0E-11,
      1.0E-10,
      1.0E-9,
      1.0E-8,
      1.0E-7,
      1.0E-6,
      1.0E-5,
      1.0E-4,
      0.001,
      0.01,
      0.1,
      1.0,
      10.0,
      100.0,
      1000.0,
      10000.0,
      100000.0,
      1000000.0,
      1.0E7,
      1.0E8,
      1.0E9,
      1.0E10,
      1.0E11,
      1.0E12,
      1.0E13,
      1.0E14,
      1.0E15,
      1.0E16,
      1.0E17,
      1.0E18,
      1.0E19,
      1.0E20,
      1.0E21,
      1.0E22,
      1.0E23,
      1.0E24,
      1.0E25,
      1.0E26,
      1.0E27,
      1.0E28,
      1.0E29,
      1.0E30,
      1.0E31,
      1.0E32,
      1.0E33,
      1.0E34,
      1.0E35,
      1.0E36,
      1.0E37,
      1.0E38,
      1.0E39,
      1.0E40,
      1.0E41,
      1.0E42,
      1.0E43,
      1.0E44,
      1.0E45,
      1.0E46,
      1.0E47,
      1.0E48,
      1.0E49,
      1.0E50,
      1.0E51,
      1.0E52,
      1.0E53,
      1.0E54,
      1.0E55,
      1.0E56,
      1.0E57,
      1.0E58,
      1.0E59,
      1.0E60,
      1.0E61,
      1.0E62,
      1.0E63,
      1.0E64,
      1.0E65,
      1.0E66,
      1.0E67,
      1.0E68,
      1.0E69,
      1.0E70,
      1.0E71,
      1.0E72,
      1.0E73,
      1.0E74,
      1.0E75,
      1.0E76,
      1.0E77,
      1.0E78,
      1.0E79,
      1.0E80,
      1.0E81,
      1.0E82,
      1.0E83,
      1.0E84,
      1.0E85,
      1.0E86,
      1.0E87,
      1.0E88,
      1.0E89,
      1.0E90,
      1.0E91,
      1.0E92,
      1.0E93,
      1.0E94,
      1.0E95,
      1.0E96,
      1.0E97,
      1.0E98,
      1.0E99,
      1.0E100,
      1.0E101,
      1.0E102,
      1.0E103,
      1.0E104,
      1.0E105,
      1.0E106,
      1.0E107,
      1.0E108,
      1.0E109,
      1.0E110,
      1.0E111,
      1.0E112,
      1.0E113,
      1.0E114,
      1.0E115,
      1.0E116,
      1.0E117,
      1.0E118,
      1.0E119,
      1.0E120,
      1.0E121,
      1.0E122,
      1.0E123,
      1.0E124,
      1.0E125,
      1.0E126,
      1.0E127,
      1.0E128,
      1.0E129,
      1.0E130,
      1.0E131,
      1.0E132,
      1.0E133,
      1.0E134,
      1.0E135,
      1.0E136,
      1.0E137,
      1.0E138,
      1.0E139,
      1.0E140,
      1.0E141,
      1.0E142,
      1.0E143,
      1.0E144,
      1.0E145,
      1.0E146,
      1.0E147,
      1.0E148,
      1.0E149,
      1.0E150,
      1.0E151,
      1.0E152,
      1.0E153,
      1.0E154,
      1.0E155,
      1.0E156,
      1.0E157,
      1.0E158,
      1.0E159,
      1.0E160,
      1.0E161,
      1.0E162,
      1.0E163,
      1.0E164,
      1.0E165,
      1.0E166,
      1.0E167,
      1.0E168,
      1.0E169,
      1.0E170,
      1.0E171,
      1.0E172,
      1.0E173,
      1.0E174,
      1.0E175,
      1.0E176,
      1.0E177,
      1.0E178,
      1.0E179,
      1.0E180,
      1.0E181,
      1.0E182,
      1.0E183,
      1.0E184,
      1.0E185,
      1.0E186,
      1.0E187,
      1.0E188,
      1.0E189,
      1.0E190,
      1.0E191,
      1.0E192,
      1.0E193,
      1.0E194,
      1.0E195,
      1.0E196,
      1.0E197,
      1.0E198,
      1.0E199,
      1.0E200,
      1.0E201,
      1.0E202,
      1.0E203,
      1.0E204,
      1.0E205,
      1.0E206,
      1.0E207,
      1.0E208,
      1.0E209,
      1.0E210,
      1.0E211,
      1.0E212,
      1.0E213,
      1.0E214,
      1.0E215,
      1.0E216,
      1.0E217,
      1.0E218,
      1.0E219,
      1.0E220,
      1.0E221,
      1.0E222,
      1.0E223,
      1.0E224,
      1.0E225,
      1.0E226,
      1.0E227,
      1.0E228,
      1.0E229,
      1.0E230,
      1.0E231,
      1.0E232,
      1.0E233,
      1.0E234,
      1.0E235,
      1.0E236,
      1.0E237,
      1.0E238,
      1.0E239,
      1.0E240,
      1.0E241,
      1.0E242,
      1.0E243,
      1.0E244,
      1.0E245,
      1.0E246,
      1.0E247,
      1.0E248,
      1.0E249,
      1.0E250,
      1.0E251,
      1.0E252,
      1.0E253,
      1.0E254,
      1.0E255,
      1.0E256,
      1.0E257,
      1.0E258,
      1.0E259,
      1.0E260,
      1.0E261,
      1.0E262,
      1.0E263,
      1.0E264,
      1.0E265,
      1.0E266,
      1.0E267,
      1.0E268,
      1.0E269,
      1.0E270,
      1.0E271,
      1.0E272,
      1.0E273,
      1.0E274,
      1.0E275,
      1.0E276,
      1.0E277,
      1.0E278,
      1.0E279,
      1.0E280,
      1.0E281,
      1.0E282,
      1.0E283,
      1.0E284,
      1.0E285,
      1.0E286,
      1.0E287,
      1.0E288,
      1.0E289,
      1.0E290,
      1.0E291,
      1.0E292,
      1.0E293,
      1.0E294,
      1.0E295,
      1.0E296,
      1.0E297,
      1.0E298,
      1.0E299,
      1.0E300,
      1.0E301,
      1.0E302,
      1.0E303,
      1.0E304,
      1.0E305,
      1.0E306,
      1.0E307,
      1.0E308
   };
   static long[] l_tenthPowers = new long[]{
      1L,
      10L,
      100L,
      1000L,
      10000L,
      100000L,
      1000000L,
      10000000L,
      100000000L,
      1000000000L,
      10000000000L,
      100000000000L,
      1000000000000L,
      10000000000000L,
      100000000000000L,
      1000000000000000L,
      10000000000000000L,
      100000000000000000L,
      1000000000000000000L
   };

   public static void append(StringBuilder s, double d) {
      if (d == Double.NEGATIVE_INFINITY) {
         s.append(NEGATIVE_INFINITY);
      } else if (d == Double.POSITIVE_INFINITY) {
         s.append(POSITIVE_INFINITY);
      } else if (d != d) {
         s.append(NaN);
      } else if (d == 0.0) {
         if ((Double.doubleToLongBits(d) & Long.MIN_VALUE) != 0L) {
            s.append('-');
         }

         s.append(DOUBLE_ZERO);
      } else {
         if (d < 0.0) {
            s.append('-');
            d = -d;
         }

         if (d >= 0.001 && d < 0.01) {
            long i = (long)(d * 1.0E20);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            s.append(DOUBLE_ZERO2);
            appendFractDigits(s, i, -1);
         } else if (d >= 0.01 && d < 0.1) {
            long i = (long)(d * 1.0E19);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            s.append(DOUBLE_ZERO);
            appendFractDigits(s, i, -1);
         } else if (d >= 0.1 && d < 1.0) {
            long i = (long)(d * 1.0E18);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            s.append(DOUBLE_ZERO0);
            appendFractDigits(s, i, -1);
         } else if (d >= 1.0 && d < 10.0) {
            long i = (long)(d * 1.0E17);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 1);
         } else if (d >= 10.0 && d < 100.0) {
            long i = (long)(d * 1.0E16);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 2);
         } else if (d >= 100.0 && d < 1000.0) {
            long i = (long)(d * 1.0E15);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 3);
         } else if (d >= 1000.0 && d < 10000.0) {
            long i = (long)(d * 1.0E14);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 4);
         } else if (d >= 10000.0 && d < 100000.0) {
            long i = (long)(d * 1.0E13);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 5);
         } else if (d >= 100000.0 && d < 1000000.0) {
            long i = (long)(d * 1.0E12);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 6);
         } else if (d >= 1000000.0 && d < 1.0E7) {
            long i = (long)(d * 1.0E11);
            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 7);
         } else {
            int magnitude = magnitude(d);
            long i;
            if (magnitude < -305) {
               i = (long)(d * 1.0E18 / d_tenthPowers[magnitude + 324]);
            } else {
               i = (long)(d / d_tenthPowers[magnitude + 323 - 17]);
            }

            i = i % 100L >= 50L ? i / 100L + 1L : i / 100L;
            appendFractDigits(s, i, 1);
            s.append('E');
            append(s, magnitude);
         }
      }
   }

   public static void append(StringBuilder s, int i) {
      if (i < 0) {
         if (i == Integer.MIN_VALUE) {
            s.append("-2147483648");
         }

         s.append('-');
         i = -i;
      }

      if (i < 10) {
         s.append(charForDigit[i]);
      } else if (i < 100) {
         s.append(charForDigit[i / 10]);
         s.append(charForDigit[i % 10]);
      } else if (i < 1000) {
         s.append(charForDigit[i / 100]);
         int c;
         s.append(charForDigit[(c = i % 100) / 10]);
         s.append(charForDigit[c % 10]);
      } else if (i < 10000) {
         s.append(charForDigit[i / 1000]);
         int c;
         s.append(charForDigit[(c = i % 1000) / 100]);
         int var5;
         s.append(charForDigit[(var5 = c % 100) / 10]);
         s.append(charForDigit[var5 % 10]);
      } else if (i < 100000) {
         s.append(charForDigit[i / 10000]);
         int c;
         s.append(charForDigit[(c = i % 10000) / 1000]);
         int var7;
         s.append(charForDigit[(var7 = c % 1000) / 100]);
         s.append(charForDigit[(c = var7 % 100) / 10]);
         s.append(charForDigit[c % 10]);
      } else if (i < 1000000) {
         s.append(charForDigit[i / 100000]);
         int c;
         s.append(charForDigit[(c = i % 100000) / 10000]);
         int var10;
         s.append(charForDigit[(var10 = c % 10000) / 1000]);
         s.append(charForDigit[(c = var10 % 1000) / 100]);
         int var12;
         s.append(charForDigit[(var12 = c % 100) / 10]);
         s.append(charForDigit[var12 % 10]);
      } else if (i < 10000000) {
         s.append(charForDigit[i / 1000000]);
         int c;
         s.append(charForDigit[(c = i % 1000000) / 100000]);
         int var14;
         s.append(charForDigit[(var14 = c % 100000) / 10000]);
         s.append(charForDigit[(c = var14 % 10000) / 1000]);
         int var16;
         s.append(charForDigit[(var16 = c % 1000) / 100]);
         s.append(charForDigit[(c = var16 % 100) / 10]);
         s.append(charForDigit[c % 10]);
      } else if (i < 100000000) {
         s.append(charForDigit[i / 10000000]);
         int c;
         s.append(charForDigit[(c = i % 10000000) / 1000000]);
         int var19;
         s.append(charForDigit[(var19 = c % 1000000) / 100000]);
         s.append(charForDigit[(c = var19 % 100000) / 10000]);
         int var21;
         s.append(charForDigit[(var21 = c % 10000) / 1000]);
         s.append(charForDigit[(c = var21 % 1000) / 100]);
         int var23;
         s.append(charForDigit[(var23 = c % 100) / 10]);
         s.append(charForDigit[var23 % 10]);
      } else if (i < 1000000000) {
         s.append(charForDigit[i / 100000000]);
         int c;
         s.append(charForDigit[(c = i % 100000000) / 10000000]);
         int var25;
         s.append(charForDigit[(var25 = c % 10000000) / 1000000]);
         s.append(charForDigit[(c = var25 % 1000000) / 100000]);
         int var27;
         s.append(charForDigit[(var27 = c % 100000) / 10000]);
         s.append(charForDigit[(c = var27 % 10000) / 1000]);
         int var29;
         s.append(charForDigit[(var29 = c % 1000) / 100]);
         s.append(charForDigit[(c = var29 % 100) / 10]);
         s.append(charForDigit[c % 10]);
      } else {
         s.append(charForDigit[i / 1000000000]);
         int c;
         s.append(charForDigit[(c = i % 1000000000) / 100000000]);
         int var32;
         s.append(charForDigit[(var32 = c % 100000000) / 10000000]);
         s.append(charForDigit[(c = var32 % 10000000) / 1000000]);
         int var34;
         s.append(charForDigit[(var34 = c % 1000000) / 100000]);
         s.append(charForDigit[(c = var34 % 100000) / 10000]);
         int var36;
         s.append(charForDigit[(var36 = c % 10000) / 1000]);
         s.append(charForDigit[(c = var36 % 1000) / 100]);
         int var38;
         s.append(charForDigit[(var38 = c % 100) / 10]);
         s.append(charForDigit[var38 % 10]);
      }
   }

   private static void appendFractDigits(StringBuilder s, long i, int decimalOffset) {
      for (long mag = tenthPower(i); i > 0L; mag /= 10L) {
         long c = i / mag;
         s.append(charForDigit[(int)c]);
         if (--decimalOffset == 0) {
            s.append('.');
         }

         c *= mag;
         if (c <= i) {
            i -= c;
         }
      }

      if (i != 0L) {
         s.append(charForDigit[(int)i]);
      } else if (decimalOffset > 0) {
         s.append(ZEROS[decimalOffset]);
         decimalOffset = 1;
      }

      if (--decimalOffset == 0) {
         s.append(DOT_ZERO);
      } else if (decimalOffset == -1) {
         s.append('0');
      }
   }

   public static void appendFormatted(
      StringBuilder s,
      double d,
      int numFractDigits,
      char decimalPoint,
      char thousandsSeparator,
      int numDigitsSeparated,
      char negativePrefix,
      char negativeSuffix
   ) {
      if (d == Double.NEGATIVE_INFINITY) {
         if (negativePrefix != '\uffff') {
            s.append(negativePrefix);
         }

         s.append(INFINITY);
         if (negativeSuffix != '\uffff') {
            s.append(negativeSuffix);
         }
      } else if (d == Double.POSITIVE_INFINITY) {
         s.append(INFINITY);
      } else if (d != d) {
         s.append(NaN);
      } else if (d == 0.0) {
         if ((Double.doubleToLongBits(d) & Long.MIN_VALUE) != 0L) {
            if (negativePrefix != '\uffff') {
               s.append(negativePrefix);
            }

            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
            if (negativeSuffix != '\uffff') {
               s.append(negativeSuffix);
            }
         } else {
            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
         }
      } else {
         boolean negative = false;
         if (d < 0.0) {
            if (negativeSuffix != '\uffff') {
               negative = true;
            }

            if (negativePrefix != '\uffff') {
               s.append(negativePrefix);
            }

            d = -d;
         }

         int magnitude = magnitude(d);
         if (magnitude + numFractDigits < 0) {
            appendNearlyZeroNumber(s, d, magnitude, numFractDigits, decimalPoint);
            if (negative) {
               s.append(negativeSuffix);
            }

            return;
         }

         long l;
         if (magnitude < -305) {
            l = (long)(d * 1.0E18 / d_tenthPowers[magnitude + 324]);
         } else {
            l = (long)(d / d_tenthPowers[magnitude + 323 - 17]);
         }

         long l_tenthPower = tenthPower(l);
         if (numFractDigits + magnitude + 1 < l_tenthPowers.length) {
            long digit = l / (l_tenthPower / l_tenthPowers[numFractDigits + magnitude + 1]) % 10L;
            if (digit >= 5L) {
               l += l_tenthPower / l_tenthPowers[numFractDigits + magnitude];
               long l_tenthPower_new = tenthPower(l);
               long c = l / l_tenthPower;
               if (c > 9L) {
                  l_tenthPower = l_tenthPower_new;
                  magnitude++;
               }
            }
         }

         appendAsDouble(s, l, l_tenthPower, magnitude, numFractDigits, decimalPoint, thousandsSeparator, numDigitsSeparated, negativePrefix, negativeSuffix);
         if (negative) {
            s.append(negativeSuffix);
         }
      }
   }

   public static void appendFormatted(
      AppendableCache s,
      double d,
      int numFractDigits,
      char decimalPoint,
      char thousandsSeparator,
      int numDigitsSeparated,
      char negativePrefix,
      char negativeSuffix
   ) {
      if (d == Double.NEGATIVE_INFINITY) {
         if (negativePrefix != '\uffff') {
            s.append(negativePrefix);
         }

         s.append(INFINITY);
         if (negativeSuffix != '\uffff') {
            s.append(negativeSuffix);
         }
      } else if (d == Double.POSITIVE_INFINITY) {
         s.append(INFINITY);
      } else if (d != d) {
         s.append(NaN);
      } else if (d == 0.0) {
         if ((Double.doubleToLongBits(d) & Long.MIN_VALUE) != 0L) {
            if (negativePrefix != '\uffff') {
               s.append(negativePrefix);
            }

            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
            if (negativeSuffix != '\uffff') {
               s.append(negativeSuffix);
            }
         } else {
            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
         }
      } else {
         boolean negative = false;
         if (d < 0.0) {
            if (negativeSuffix != '\uffff') {
               negative = true;
            }

            if (negativePrefix != '\uffff') {
               s.append(negativePrefix);
            }

            d = -d;
         }

         int magnitude = magnitude(d);
         if (magnitude + numFractDigits < 0) {
            appendNearlyZeroNumber(s, d, magnitude, numFractDigits, decimalPoint);
            if (negative) {
               s.append(negativeSuffix);
            }

            return;
         }

         long l;
         if (magnitude < -305) {
            l = (long)(d * 1.0E18 / d_tenthPowers[magnitude + 324]);
         } else {
            l = (long)(d / d_tenthPowers[magnitude + 323 - 17]);
         }

         long l_tenthPower = tenthPower(l);
         if (numFractDigits + magnitude + 1 < l_tenthPowers.length) {
            long digit = l / (l_tenthPower / l_tenthPowers[numFractDigits + magnitude + 1]) % 10L;
            if (digit >= 5L) {
               l += l_tenthPower / l_tenthPowers[numFractDigits + magnitude];
               long l_tenthPower_new = tenthPower(l);
               long c = l / l_tenthPower;
               if (c > 9L) {
                  l_tenthPower = l_tenthPower_new;
                  magnitude++;
               }
            }
         }

         appendAsDouble(s, l, l_tenthPower, magnitude, numFractDigits, decimalPoint, thousandsSeparator, numDigitsSeparated, negativePrefix, negativeSuffix);
         if (negative) {
            s.append(negativeSuffix);
         }
      }
   }

   private static void appendAsDouble(
      StringBuilder s,
      long l,
      long l_mag,
      int d_magnitude,
      int numFractDigits,
      char decimalPoint,
      char thousandsSeparator,
      int numDigitsSeparated,
      char negativePrefix,
      char negativeSuffix
   ) {
      if (d_magnitude < 0) {
         s.append('0').append(decimalPoint).append(ZEROS[-d_magnitude - 1]);
         numFractDigits += d_magnitude;

         while (numFractDigits-- >= 0) {
            long c = l / l_mag;
            s.append(charForDigit[(int)c]);
            c *= l_mag;
            if (c <= l) {
               l -= c;
            }

            l_mag /= 10L;
         }
      } else {
         while (d_magnitude-- >= 0) {
            if (l_mag == 0L) {
               s.append('0');
            } else {
               long c = l / l_mag;
               s.append(charForDigit[(int)c]);
               if (d_magnitude % numDigitsSeparated == numDigitsSeparated - 1) {
                  s.append(thousandsSeparator);
               }

               c *= l_mag;
               if (c <= l) {
                  l -= c;
               }

               l_mag /= 10L;
            }
         }

         s.append(decimalPoint);
         if (l_mag == 0L) {
            s.append(ZEROS[numFractDigits]);
         } else {
            while (numFractDigits-- > 0) {
               if (l_mag == 0L) {
                  s.append('0');
               } else {
                  long cx = l / l_mag;
                  s.append(charForDigit[(int)cx]);
                  cx *= l_mag;
                  if (cx <= l) {
                     l -= cx;
                  }

                  l_mag /= 10L;
               }
            }
         }
      }
   }

   private static void appendAsDouble(
      AppendableCache s,
      long l,
      long l_mag,
      int d_magnitude,
      int numFractDigits,
      char decimalPoint,
      char thousandsSeparator,
      int numDigitsSeparated,
      char negativePrefix,
      char negativeSuffix
   ) {
      if (d_magnitude < 0) {
         s.append('0').append(decimalPoint).append(ZEROS[-d_magnitude - 1]);
         numFractDigits += d_magnitude;

         while (numFractDigits-- >= 0) {
            long c = l / l_mag;
            s.append(charForDigit[(int)c]);
            c *= l_mag;
            if (c <= l) {
               l -= c;
            }

            l_mag /= 10L;
         }
      } else {
         while (d_magnitude-- >= 0) {
            if (l_mag == 0L) {
               s.append('0');
            } else {
               long c = l / l_mag;
               s.append(charForDigit[(int)c]);
               if (d_magnitude % numDigitsSeparated == numDigitsSeparated - 1) {
                  s.append(thousandsSeparator);
               }

               c *= l_mag;
               if (c <= l) {
                  l -= c;
               }

               l_mag /= 10L;
            }
         }

         s.append(decimalPoint);
         if (l_mag == 0L) {
            s.append(ZEROS[numFractDigits]);
         } else {
            while (numFractDigits-- > 0) {
               if (l_mag == 0L) {
                  s.append('0');
               } else {
                  long cx = l / l_mag;
                  s.append(charForDigit[(int)cx]);
                  cx *= l_mag;
                  if (cx <= l) {
                     l -= cx;
                  }

                  l_mag /= 10L;
               }
            }
         }
      }
   }

   private static void appendNearlyZeroNumber(StringBuilder s, double d, int d_magnitude, int numFractDigits, char decimalPoint) {
      if (d_magnitude + numFractDigits == -1) {
         int i;
         if (d_magnitude < -305) {
            i = (int)(d * 1.0E19 / d_tenthPowers[d_magnitude + 324 + 18]);
         } else {
            i = (int)(d / d_tenthPowers[d_magnitude + 323]);
         }

         if (i >= 5) {
            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits - 1]);
            s.append('1');
         } else {
            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
         }
      } else {
         s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
      }
   }

   private static void appendNearlyZeroNumber(AppendableCache s, double d, int d_magnitude, int numFractDigits, char decimalPoint) {
      if (d_magnitude + numFractDigits == -1) {
         int i;
         if (d_magnitude < -305) {
            i = (int)(d * 1.0E19 / d_tenthPowers[d_magnitude + 324 + 18]);
         } else {
            i = (int)(d / d_tenthPowers[d_magnitude + 323]);
         }

         if (i >= 5) {
            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits - 1]);
            s.append('1');
         } else {
            s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
         }
      } else {
         s.append('0').append(decimalPoint).append(ZEROS[numFractDigits]);
      }
   }

   private static long tenthPower(long i) {
      if (i < 10L) {
         return 1L;
      } else if (i < 100L) {
         return 10L;
      } else if (i < 1000L) {
         return 100L;
      } else if (i < 10000L) {
         return 1000L;
      } else if (i < 100000L) {
         return 10000L;
      } else if (i < 1000000L) {
         return 100000L;
      } else if (i < 10000000L) {
         return 1000000L;
      } else if (i < 100000000L) {
         return 10000000L;
      } else if (i < 1000000000L) {
         return 100000000L;
      } else if (i < 10000000000L) {
         return 1000000000L;
      } else if (i < 100000000000L) {
         return 10000000000L;
      } else if (i < 1000000000000L) {
         return 100000000000L;
      } else if (i < 10000000000000L) {
         return 1000000000000L;
      } else if (i < 100000000000000L) {
         return 10000000000000L;
      } else if (i < 1000000000000000L) {
         return 100000000000000L;
      } else if (i < 10000000000000000L) {
         return 1000000000000000L;
      } else if (i < 100000000000000000L) {
         return 10000000000000000L;
      } else {
         return i < 1000000000000000000L ? 100000000000000000L : 1000000000000000000L;
      }
   }

   private static int magnitude(double d) {
      long doubleToLongBits = Double.doubleToLongBits(d);
      int magnitude = (int)((((doubleToLongBits & 9218868437227405312L) >> 52) - 1023L) * 0.301029995663981);
      if (magnitude < -323) {
         magnitude = -323;
      } else if (magnitude > 308) {
         magnitude = 308;
      }

      if (d >= d_tenthPowers[magnitude + 323]) {
         while (magnitude < 309 && d >= d_tenthPowers[magnitude + 323]) {
            magnitude++;
         }

         return magnitude - 1;
      } else {
         while (magnitude > -324 && d < d_tenthPowers[magnitude + 323]) {
            magnitude--;
         }

         return magnitude;
      }
   }

   public static long getNthDigit(long l, int n) {
      return l / (tenthPower(l) / l_tenthPowers[n - 1]) % 10L;
   }

   public static void main(String[] args) {
      main1(args);
   }

   public static void main1(String[] args) {
      double[] ds = new double[]{
         100.0,
         234000.5677777778,
         2340000.56789,
         2.340000056789E7,
         2.3400000056789E8,
         567.89023,
         -1.234,
         0.2,
         0.03,
         0.00235,
         999.0,
         899.999544,
         -5.43E-4,
         -4.56E-5,
         -5.43E-5
      };
      int repeat = 100000;
      main_adj(repeat * 5, "doubles", ds, "");
      main_adj(repeat * 5, "doubles", ds, "");
   }

   private static void main_adj(int repeat, String name, double[] arr, String list) {
      FastDoubleToString fdts = new FastDoubleToString();
      System.out.println("The " + name);
      System.out.println("    " + list);
      System.out.println("are appended to a StringBuffer one by one " + repeat + " times.");
      StringBuilder s = new StringBuilder();
      Runtime.getRuntime().gc();
      System.out.println("\nStarting test 1");
      long time1 = System.currentTimeMillis();

      for (int i = repeat; i > 0; i--) {
         for (int j = arr.length - 1; j >= 0; j--) {
            append(s, arr[j]);
         }
      }

      time1 = System.currentTimeMillis() - time1;
      System.out.println("  The fdts.append(double)  took " + time1 + " milliseconds");
      s = new StringBuilder();
      Runtime.getRuntime().gc();
      time1 = System.currentTimeMillis();

      for (int i = repeat; i > 0; i--) {
         for (int j = arr.length - 1; j >= 0; j--) {
            appendFormatted(s, arr[j], 4, '.', ',', 3, '-', '\uffff');
         }
      }

      time1 = System.currentTimeMillis() - time1;
      System.out.println("  The fdts.format(double) append took " + time1 + " milliseconds");
      s = new StringBuilder();
      Runtime.getRuntime().gc();
      long time2 = System.currentTimeMillis();

      for (int i = repeat; i > 0; i--) {
         for (int j = arr.length - 1; j >= 0; j--) {
            s.append(arr[j]);
         }
      }

      time2 = System.currentTimeMillis() - time2;
      System.out.println("  The StringBuffer.append(double)  took " + time2 + " milliseconds");
      StringBuffer s1 = new StringBuffer();
      Runtime.getRuntime().gc();
      time2 = System.currentTimeMillis();
      DecimalFormat format = new DecimalFormat("#,##0.0000");
      FieldPosition f = new FieldPosition(0);

      for (int i = repeat; i > 0; i--) {
         for (int j = arr.length - 1; j >= 0; j--) {
            format.format(arr[j], s1, f);
         }
      }

      time2 = System.currentTimeMillis() - time2;
      System.out.println("  The DecimalFormat.format(double, buf,fp)  took " + time2 + " milliseconds");
      time2 = System.currentTimeMillis();

      for (int i = repeat; i > 0; i--) {
         for (int j = arr.length - 1; j >= 0; j--) {
            format.format(arr[j]);
         }
      }

      time2 = System.currentTimeMillis() - time2;
      System.out.println("  The DecimalFormat2.format()  took " + time2 + " milliseconds");
      Runtime.getRuntime().gc();
      System.out.println("\nStarting test 2 - format results");
      System.out.println("\nFastDoubleToString append()");
      s = new StringBuilder();

      for (int j = 0; j < arr.length; j++) {
         append(s, arr[j]);
         s.append(", ");
      }

      System.out.println("    " + s);
      System.out.println("FastDoubleToString appendFormatted()");
      s = new StringBuilder();

      for (int j = 0; j < arr.length; j++) {
         appendFormatted(s, arr[j], 4, '.', ',', 3, '-', '\uffff');
         s.append(", ");
      }

      System.out.println("    " + s);
      System.out.println("StringBuilder append()");
      s = new StringBuilder();

      for (int j = 0; j < arr.length; j++) {
         s.append(arr[j]).append(", ");
      }

      System.out.println("    " + s);
      System.out.println("DecimalFormat format()");
      s1 = new StringBuffer();

      for (int j = 0; j < arr.length; j++) {
         format.format(arr[j], s1, f).append(", ");
      }

      System.out.println("    " + s1);
      System.out.println();
   }
}
