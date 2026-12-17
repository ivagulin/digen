package pdgf.util.math;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.Constants;
import pdgf.util.org.apache.hadoop.hive.common.type.Decimal128;
import pdgf.util.org.apache.hadoop.hive.common.type.SignedInt128;

public class GrowingCrossProductInt128 extends GrowingCrossProduct {
   private static final BigInteger BIG_LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE);
   private final SignedInt128 partB;
   private final SignedInt128 partA;
   private final SignedInt128 partC;
   private final Decimal128 partD;
   private final Decimal128 partAD;
   private BigDecimal partD_BD;
   private BigInteger partC_BD;
   private BigInteger partB_BD;
   private BigInteger partA_BD;
   private BigDecimal partAD_BD;

   GrowingCrossProductInt128(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      super(start_left, start_right, growth_left, growth_right, generations);
      BigInteger a = BigInteger.valueOf(start_left);
      BigInteger b = BigInteger.valueOf(start_right);
      BigInteger A = BigInteger.valueOf(growth_left);
      BigInteger B = BigInteger.valueOf(growth_right);
      this.partA_BD = A.negate().multiply(b).subtract(a.multiply(B));
      this.partA = new SignedInt128(this.partA_BD);
      this.partB_BD = a.pow(2)
         .multiply(B.pow(2))
         .subtract(BigInteger.valueOf(2L).multiply(a).multiply(A).multiply(b).multiply(B))
         .add(A.pow(2).multiply(b.pow(2)));
      this.partB = new SignedInt128(this.partB_BD);
      this.partC_BD = BigInteger.valueOf(4L).multiply(A).multiply(B);
      this.partC = new SignedInt128(this.partC_BD);
      this.partD_BD = new BigDecimal(BigInteger.valueOf(2L).multiply(A).multiply(B));
      this.partD = new Decimal128(this.partD_BD.toPlainString(), (short)0);
      this.partAD_BD = new BigDecimal(this.partA_BD).divide(this.partD_BD, MathContext.DECIMAL64);
      this.partAD = new Decimal128(this.partAD_BD.toPlainString(), (short)0);
   }

   @Override
   public GrowingCrossProduct.Pair getPair(long id) {
      long left;
      long right;
      if (id < this.start_left * this.start_right) {
         left = id / this.start_right;
         right = id % this.start_right;
      } else {
         long generation = this.getGeneration(id);
         long sizePreviousGen = this.getTotalSize(generation - 1L);
         long leftPreviousGenSize = this.getLeftSize(generation - 1L);
         long rightPreviousGenSize = this.getRightSize(generation - 1L);
         long rightCurrentGenSize = rightPreviousGenSize + this.growth_right;
         long x = id - sizePreviousGen;
         long leftPartOffset = leftPreviousGenSize * this.growth_right;
         if (Constants.VALIDATE_MODE) {
            this.val_checkBoundsAndOverflow(id, sizePreviousGen, leftPreviousGenSize, rightPreviousGenSize, rightCurrentGenSize, x, leftPartOffset);
         }

         if (x < leftPartOffset) {
            left = x % leftPreviousGenSize;
            right = x / leftPreviousGenSize + rightPreviousGenSize;
         } else {
            x -= leftPartOffset;
            left = x / rightCurrentGenSize + leftPreviousGenSize;
            right = id % rightCurrentGenSize;
         }
      }

      if (Constants.VALIDATE_MODE) {
         this.val_checkUnderOverflow(id, left, right);
      }

      return new GrowingCrossProduct.Pair(left, right);
   }

   public void val_checkBoundsAndOverflow(
      long id, long sizePreviousGen, long leftPreviousGenSize, long rightPreviousGenSize, long rightCurrentGenSize, long x, long leftPartOffset
   ) {
      if (id < 0L || sizePreviousGen < 0L || leftPreviousGenSize < 0L || rightPreviousGenSize < 0L || rightCurrentGenSize < 0L || x < 0L || leftPartOffset < 0L
         )
       {
         throw new ArithmeticException(
            "Over-/underflow.\nid: "
               + id
               + "\nsizePreviousGen: "
               + sizePreviousGen
               + "\nleftPreviousGenSize: "
               + leftPreviousGenSize
               + "\nrightPreviousGenSize: "
               + rightPreviousGenSize
               + "\nrightCurrentGenSize: "
               + rightCurrentGenSize
               + "\nx: "
               + x
               + "\nleftPartOffset: "
               + leftPartOffset
               + "\n"
               + this
         );
      }
   }

   public void val_checkUnderOverflow(long id, long left, long right) {
      if (left < 0L || right < 0L) {
         throw new ArithmeticException("Over-/underflow. id: " + id + " Left: " + left + " right: " + right + " " + this);
      }
   }

   @Override
   public long getGeneration(long id) {
      if (id < this.start_left * this.start_right) {
         return 0L;
      } else {
         throw new RuntimeException("unfinished");
      }
   }

   public void val_checkGenerationCalculation(long g) {
      if (g < 0L || g > this.generations) {
         throw new ArithmeticException("calculation error! generation: " + g + " not within bounds [0," + this.generations + "] " + this);
      }
   }

   @Override
   public long getLeftSize(long generation) {
      return this.start_left + this.growth_left * generation;
   }

   @Override
   public long getRightSize(long generation) {
      return this.start_right + this.growth_right * generation;
   }

   @Override
   public long getTotalSize(long generation) {
      return (this.start_left + this.growth_left * generation) * (this.start_right + this.growth_right * generation);
   }

   protected static long getTotalSize_(long start_left, long start_right, long growth_left, long growth_right, long generation) {
      return (start_left + growth_left * generation) * (start_right + growth_right * generation);
   }

   protected static BigInteger getTotalSize_B(long start_left, long start_right, long growth_left, long growth_right, long generation) {
      BigInteger leftPart = BigInteger.valueOf(start_left).add(BigInteger.valueOf(growth_left)).multiply(BigInteger.valueOf(generation));
      BigInteger rightPart = BigInteger.valueOf(start_right).add(BigInteger.valueOf(growth_right)).multiply(BigInteger.valueOf(generation));
      return leftPart.multiply(rightPart);
   }

   static boolean checkOverflow(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      return getTotalSize_B(start_left, start_right, growth_left, growth_right, generations).compareTo(BIG_LONG_MAX) > 0;
   }

   @Override
   public String toString() {
      return super.toString()
         + "\npartA: "
         + this.partA
         + "\npartB: "
         + this.partB
         + "\npartC: "
         + this.partC
         + "\npartD: "
         + this.partD
         + "\npartAD:"
         + this.partAD;
   }

   public static void main(String[] args) {
      final BigDecimal mult = new BigDecimal(6917529027641081854L);
      ArrayList<Benchmarker<Object>> batch = new ArrayList<>();
      batch.add(new Benchmarker<Object>("sqrt no guess", "", 0.3) {
         @Override
         public Object calc(long i) {
            BigDecimal d = mult.multiply(new BigDecimal(Math.abs(i)));
            return GrowingCrossProductInt128.Util.sqrt(d, BigDecimal.ONE, RoundingMode.DOWN).longValue();
         }
      });
      batch.add(new Benchmarker<Object>("sqrt1 guess", "", 0.3) {
         @Override
         public Object calc(long i) {
            BigDecimal d = mult.multiply(new BigDecimal(Math.abs(i)));
            return GrowingCrossProductInt128.Util.sqrt(d, RoundingMode.DOWN).longValue();
         }
      });
      batch.add(new Benchmarker<Object>("sqrtNewtonRaphson", "", 0.3) {
         @Override
         public Object calc(long i) {
            BigDecimal d = mult.multiply(new BigDecimal(Math.abs(i)));
            return GrowingCrossProductInt128.Util.sqrtNewtonRaphson(d).longValue();
         }
      });
      batch.add(new Benchmarker<Object>("bigSqrt", "", 0.3) {
         MathContext nMC = new MathContext(64, RoundingMode.DOWN);

         @Override
         public Object calc(long i) {
            BigDecimal d = mult.multiply(new BigDecimal(Math.abs(i)));
            return GrowingCrossProductInt128.Util.bigSqrt(d, this.nMC).longValue();
         }
      });
      BenchmarkExecutor.printExampleValues(batch, 3L, 345634523452341234L, 123L, 89734531241234L);
      BenchmarkExecutor.start(batch, 3000L, 3);
   }

   public static class Util {
      protected static BigInteger BigIntegerZERO = BigInteger.ZERO;
      protected static BigInteger BigIntegerONE = BigInteger.ONE;
      protected static BigInteger BigIntegerTWO = BigInteger.valueOf(2L);
      protected static BigInteger BigIntegerTHREE = BigInteger.valueOf(3L);
      protected static BigInteger FactorialBreakpoint = BigInteger.valueOf(96L);
      protected static BigDecimal BigDecimalZERO = BigDecimal.ZERO;
      protected static BigDecimal BigDecimalONE = BigDecimal.ONE;
      protected static BigDecimal BigDecimalTWO = new BigDecimal(2);
      protected static BigDecimal BigDecimalFOUR = new BigDecimal(4);
      static BigDecimal TWO = new BigDecimal(2);
      static double SQRT_10 = 3.1622776601683795;
      private static final int SQRT_DIG_int = 64;
      private static final BigDecimal SQRT_DIG = new BigDecimal(64);
      private static final BigDecimal SQRT_PRE = new BigDecimal(2).pow(64);
      private static final BigDecimal DEFAULT_PRECISION = BigDecimalONE.divide(SQRT_PRE);

      public static BigInteger sqrt(BigInteger number) {
         return sqrt(number, guessSQRT(number));
      }

      private static BigInteger guessSQRT(BigInteger b) {
         return BigIntegerTWO.pow(b.bitLength() / 2);
      }

      private static BigDecimal guessSQRT(BigDecimal n) {
         BigInteger integerPart = n.toBigInteger();
         int length = integerPart.toString().length();
         if (length % 2 == 0) {
            length--;
         }

         length /= 2;
         return BigDecimalONE.movePointRight(length);
      }

      public static BigDecimal sqrt(BigDecimal number, RoundingMode rounding) {
         return sqrt(number, guessSQRT(number), rounding);
      }

      public static BigDecimal bigSqrt(BigDecimal squarD, MathContext rootMC) {
         int sign = squarD.signum();
         if (sign == -1) {
            throw new ArithmeticException("\nSquare root of a negative number: " + squarD);
         } else if (sign == 0) {
            return squarD.round(rootMC);
         } else {
            int prec = rootMC.getPrecision();
            if (prec == 0) {
               throw new IllegalArgumentException("\nMost roots won't have infinite precision = 0");
            } else {
               int BITS = 62;
               int nInit = 16;
               MathContext nMC = new MathContext(18, RoundingMode.HALF_DOWN);
               BigDecimal x = null;
               BigDecimal e = null;
               BigDecimal v = null;
               BigDecimal g = null;
               BigInteger bi = squarD.unscaledValue();
               int biLen = bi.bitLength();
               int shift = Math.max(0, biLen - BITS + (biLen % 2 == 0 ? 0 : 1));
               bi = bi.shiftRight(shift);
               double root = Math.sqrt(bi.doubleValue());
               BigDecimal halfBack = new BigDecimal(BigInteger.ONE.shiftLeft(shift / 2));
               int scale = squarD.scale();
               if (scale % 2 == 1) {
                  root *= SQRT_10;
               }

               scale = (int)Math.floor(scale / 2.0);
               x = new BigDecimal(root, nMC);
               x = x.multiply(halfBack, nMC);
               if (scale != 0) {
                  x = x.movePointLeft(scale);
               }

               if (prec < nInit) {
                  return x.round(rootMC);
               } else {
                  v = BigDecimal.ONE.divide(TWO.multiply(x), nMC);
                  ArrayList<Integer> nPrecs = new ArrayList<>();

                  assert nInit > 3 : "Never ending loop!";

                  for (int m = prec + 1; m > nInit; m = m / 2 + (m > 100 ? 1 : 2)) {
                     nPrecs.add(m);
                  }

                  for (int i = nPrecs.size() - 1; i > -1; i--) {
                     nMC = new MathContext(nPrecs.get(i), i % 2 == 1 ? RoundingMode.HALF_UP : RoundingMode.HALF_DOWN);
                     e = squarD.subtract(x.multiply(x, nMC), nMC);
                     if (i == 0) {
                        x = x.add(e.multiply(v, rootMC), rootMC);
                        break;
                     }

                     x = x.add(e.multiply(v, nMC));
                     g = BigDecimal.ONE.subtract(TWO.multiply(x).multiply(v, nMC));
                     v = v.add(g.multiply(v, nMC));
                  }

                  return x;
               }
            }
         }
      }

      protected static BigInteger sqrt(BigInteger number, BigInteger guess) {
         BigInteger result = BigIntegerZERO;
         BigInteger flipA = result;
         BigInteger flipB = result;

         for (boolean first = true; result.compareTo(guess) != 0; flipA = result) {
            if (!first) {
               guess = result;
            } else {
               first = false;
            }

            result = number.divide(guess).add(guess).divide(BigIntegerTWO);
            if (result.equals(flipB)) {
               return flipA;
            }

            flipB = flipA;
         }

         return result;
      }

      public static BigDecimal sqrt(BigDecimal number, BigDecimal guess, RoundingMode rounding) {
         BigDecimal result = BigDecimalZERO;
         BigDecimal flipA = result;
         BigDecimal flipB = result;

         for (boolean first = true; result.compareTo(guess) != 0; flipA = result) {
            if (!first) {
               guess = result;
            } else {
               first = false;
            }

            result = number.divide(guess, rounding).add(guess).divide(BigDecimalTWO, rounding);
            if (result.equals(flipB)) {
               return flipA;
            }

            flipB = flipA;
         }

         return result;
      }

      private static BigDecimal sqrtNewtonRaphson(BigDecimal c, BigDecimal xn, BigDecimal precision) {
         BigDecimal fx = xn.pow(2).add(c.negate());
         BigDecimal fpx = xn.multiply(BigDecimalTWO);
         BigDecimal xn1 = fx.divide(fpx, 128, RoundingMode.HALF_DOWN);
         xn1 = xn.add(xn1.negate());
         BigDecimal currentSquare = xn1.pow(2);
         BigDecimal currentPrecision = currentSquare.subtract(c);
         currentPrecision = currentPrecision.abs();
         return currentPrecision.compareTo(precision) <= -1 ? xn1 : sqrtNewtonRaphson(c, xn1, precision);
      }

      public static BigDecimal sqrtNewtonRaphson(BigDecimal c) {
         return sqrtNewtonRaphson(c, BigDecimalONE, DEFAULT_PRECISION);
      }

      public static BigDecimal sqrtEasy(BigDecimal value) {
         return new BigDecimal(Math.sqrt(value.doubleValue()));
      }

      public static BigDecimal sqrtEasy2(BigDecimal value) {
         BigDecimal x = new BigDecimal(Math.sqrt(value.doubleValue()));
         return x.add(new BigDecimal(value.subtract(x.multiply(x)).doubleValue() / (x.doubleValue() * 2.0)));
      }

      public static BigDecimal sqrt2(BigDecimal number) {
         BigDecimal temp1 = null;
         BigDecimal temp2 = null;
         int extraPrecision = number.precision();
         MathContext mc = new MathContext(extraPrecision, RoundingMode.HALF_UP);
         double num = number.doubleValue();
         if (mc.getPrecision() == 0) {
            throw new IllegalArgumentException("\nRoots need a MathContext precision > 0");
         } else if (num < 0.0) {
            throw new ArithmeticException("\nCannot calculate the square root of a negative number");
         } else if (num == 0.0) {
            return number.round(mc);
         } else {
            if (mc.getPrecision() < 50) {
               extraPrecision += 10;
            }

            int startPrecision = 1;
            BigDecimal iteration1;
            BigDecimal iteration2;
            if (num == Double.POSITIVE_INFINITY) {
               BigInteger bi = number.unscaledValue();
               int biLen = bi.bitLength();
               int biSqrtLen = biLen / 2;
               bi = bi.shiftRight(biSqrtLen);
               iteration1 = new BigDecimal(bi);
               MathContext mm = new MathContext(5, RoundingMode.HALF_DOWN);
               extraPrecision += 10;
               iteration2 = BigDecimal.ONE.divide(BigDecimalTWO.multiply(iteration1, mm), mm);
            } else {
               double s = Math.sqrt(num);
               iteration1 = new BigDecimal(Double.valueOf(s).toString());
               iteration2 = new BigDecimal(Double.valueOf(0.5 / s).toString());
               startPrecision = 64;
            }

            int digits = mc.getPrecision() + extraPrecision;
            MathContext n = new MathContext(startPrecision, mc.getRoundingMode());
            return sqrtProcedure(n, digits, number, iteration1, iteration2, temp1, temp2);
         }
      }

      private static BigDecimal sqrtProcedure(
         MathContext mc, int digits, BigDecimal numberToBeSquareRooted, BigDecimal iteration1, BigDecimal iteration2, BigDecimal temp1, BigDecimal temp2
      ) {
         temp1 = BigDecimal.ONE.subtract(BigDecimalTWO.multiply(iteration1, mc).multiply(iteration2, mc), mc);
         iteration2 = iteration2.add(temp1.multiply(iteration2, mc), mc);
         temp2 = numberToBeSquareRooted.subtract(iteration1.multiply(iteration1, mc), mc);
         iteration1 = iteration1.add(temp2.multiply(iteration2, mc), mc);
         int m = mc.getPrecision();
         if (m < 2) {
            m++;
         } else {
            m = m * 2 - 1;
         }

         if (m < 2 * digits) {
            mc = new MathContext(m, mc.getRoundingMode());
            sqrtProcedure(mc, digits, numberToBeSquareRooted, iteration1, iteration2, temp1, temp2);
         }

         return iteration1;
      }
   }
}
