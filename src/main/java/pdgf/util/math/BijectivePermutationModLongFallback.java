package pdgf.util.math;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;
import pdgf.common.Timer;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.random.PdgfDefaultRandom;

public class BijectivePermutationModLongFallback extends BijectivePermutation {
   private final long bL;
   private final long cL;
   private final long b_invL;
   private final long pL;
   private final long p_mult;
   private final long p_rem;
   private final long b_mult;
   private final long l20;
   private long b_mulOverflowThreshold;
   private long b_inv_mulOverflowThreshold;

   protected BijectivePermutationModLongFallback(BijectivePermutationParameter parameterObject) {
      super(parameterObject, parameterObject.max);
      this.pL = parameterObject.p.longValue();
      this.bL = parameterObject.b.longValue();
      this.b_invL = parameterObject.b_inv.longValue();
      this.cL = parameterObject.c.longValue();
      this.p_mult = this.pL / 2147483648L;
      this.p_rem = this.pL - 2147483648L * this.p_mult;
      this.b_mult = this.bL / this.p_mult;
      this.b_mulOverflowThreshold = Long.MAX_VALUE / this.bL;
      this.b_inv_mulOverflowThreshold = Long.MAX_VALUE / this.b_invL;
      long l20 = 2147483648L * (this.bL - this.b_mult * this.p_mult) - this.b_mult * this.p_rem;
      if (l20 < 0L) {
         l20 = (l20 + 1L) % this.pL + this.pL - 1L;
      }

      this.l20 = l20;
   }

   @Override
   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append(super.toString());
      sb.append("\nbl: ").append(this.bL).append(" b_invL: ").append(this.b_invL).append(" cL: ").append(this.cL).append(" pl: ").append(this.pL);
      return sb.toString();
   }

   @Override
   public long getPermutation(BigInteger x) {
      return this.getPermutation(x.longValue());
   }

   @Override
   public long getInversePermutation(BigInteger y) {
      return this.getInversePermutation(y.longValue());
   }

   @Override
   public final long getPermutation(long x) {
      if (x < this.b_mulOverflowThreshold) {
         long tmp = x * this.bL % this.pL;
         tmp = tmp - this.pL + this.cL;
         if (tmp < 0L) {
            tmp += this.pL;
         }

         return tmp;
      } else {
         return multModAdd(x, this.bL, this.cL, this.pL);
      }
   }

   @Override
   public long getInversePermutation(long y) {
      long tmp = y - this.cL;
      if (tmp < 0L) {
         tmp = (tmp + this.pL) % this.pL;
      }

      return tmp < this.b_inv_mulOverflowThreshold ? tmp * this.b_invL % this.pL : multMod(tmp, this.b_invL, this.pL);
   }

   private void validationError(long x) {
      throw new IllegalArgumentException("x is out of bounds. Allowed range: [0," + (this.pL - 1L) + "] x: " + x);
   }

   static long modSub(long a, long b, long p) {
      long result = a - b;
      if (result < 0L) {
         result = (result + p) % p;
      }

      return result;
   }

   static long modAdd(long a, long b, long p) {
      long result = a + b;
      if (result < 0L) {
         result -= p;
      }

      return result % p;
   }

   static long modMul_defect(long a, long b, long m) {
      long ret = 0L;
      if (a < b) {
         long tmp = b;
         b = a;
         a = tmp;
      }

      while (b > 0L) {
         while (a < m) {
            if ((b & 1L) > 0L) {
               ret += a;
            }

            a <<= 1;
            b >>= 1;
         }

         a -= m;

         while (ret >= m) {
            ret -= m;
         }

         if (a < b) {
            long tmp = b;
            b = a;
            a = tmp;
         }
      }

      return ret;
   }

   public long multModAdd_pre(long a) {
      long a_rem;
      long tmp;
      if (a < 2147483648L) {
         a_rem = a;
         tmp = 0L;
      } else {
         long a_mult = a / 2147483648L;
         a_rem = a - 2147483648L * a_mult;
         if (a_mult >= 2147483648L) {
            a_mult -= 2147483648L;
            tmp = this.l20;
         } else {
            tmp = 0L;
         }

         if (a_mult != 0L) {
            long pl_a_mult = this.pL / a_mult;
            long pL_a_rem = this.bL / pl_a_mult;
            tmp -= pL_a_rem * (this.pL - a_mult * pl_a_mult);
            if (tmp > 0L) {
               tmp -= this.pL;
            }

            tmp += a_mult * (this.bL - pL_a_rem * pl_a_mult);
            if (tmp < 0L) {
               tmp = (tmp + 1L) % this.pL + this.pL - 1L;
            }
         }

         long l12 = tmp / this.p_mult;
         tmp = 2147483648L * (tmp - l12 * this.p_mult) - l12 * this.p_rem;
         if (tmp < 0L) {
            tmp = (tmp + 1L) % this.pL + this.pL - 1L;
         }
      }

      if (a_rem != 0L) {
         long l7 = this.pL / a_rem;
         long l13 = this.bL / l7;
         tmp -= l13 * (this.pL - a_rem * l7);
         if (tmp > 0L) {
            tmp -= this.pL;
         }

         tmp += a_rem * (this.bL - l13 * l7);
         if (tmp < 0L) {
            tmp = (tmp + 1L) % this.pL + this.pL - 1L;
         }
      }

      tmp = tmp - this.pL + this.cL;
      if (tmp < 0L) {
         tmp += this.pL;
      }

      return tmp;
   }

   public static long multModAdd(long a, long b, long c, long m) {
      long l4;
      long l14;
      if (a < 2147483648L) {
         l4 = a;
         l14 = 0L;
      } else {
         long l5 = a / 2147483648L;
         l4 = a - 2147483648L * l5;
         long l8 = m / 2147483648L;
         long l9 = m - 2147483648L * l8;
         if (l5 >= 2147483648L) {
            l5 -= 2147483648L;
            long l10 = b / l8;
            l14 = 2147483648L * (b - l10 * l8) - l10 * l9;
            if (l14 < 0L) {
               l14 = (l14 + 1L) % m + m - 1L;
            }
         } else {
            l14 = 0L;
         }

         if (l5 != 0L) {
            long l6 = m / l5;
            long l11 = b / l6;
            l14 -= l11 * (m - l5 * l6);
            if (l14 > 0L) {
               l14 -= m;
            }

            l14 += l5 * (b - l11 * l6);
            if (l14 < 0L) {
               l14 = (l14 + 1L) % m + m - 1L;
            }
         }

         long l12 = l14 / l8;
         l14 = 2147483648L * (l14 - l12 * l8) - l12 * l9;
         if (l14 < 0L) {
            l14 = (l14 + 1L) % m + m - 1L;
         }
      }

      if (l4 != 0L) {
         long l7 = m / l4;
         long l13 = b / l7;
         l14 -= l13 * (m - l4 * l7);
         if (l14 > 0L) {
            l14 -= m;
         }

         l14 += l4 * (b - l13 * l7);
         if (l14 < 0L) {
            l14 = (l14 + 1L) % m + m - 1L;
         }
      }

      l14 = l14 - m + c;
      if (l14 < 0L) {
         l14 += m;
      }

      return l14;
   }

   public static long multMod(long a, long b, long m) {
      long l4;
      long l14;
      if (a < 2147483648L) {
         l4 = a;
         l14 = 0L;
      } else {
         long l5 = a / 2147483648L;
         l4 = a - 2147483648L * l5;
         long l8 = m / 2147483648L;
         long l9 = m - 2147483648L * l8;
         if (l5 >= 2147483648L) {
            l5 -= 2147483648L;
            long l10 = b / l8;
            l14 = 2147483648L * (b - l10 * l8) - l10 * l9;
            if (l14 < 0L) {
               l14 = (l14 + 1L) % m + m - 1L;
            }
         } else {
            l14 = 0L;
         }

         if (l5 != 0L) {
            long l6 = m / l5;
            long l11 = b / l6;
            l14 -= l11 * (m - l5 * l6);
            if (l14 > 0L) {
               l14 -= m;
            }

            l14 += l5 * (b - l11 * l6);
            if (l14 < 0L) {
               l14 = (l14 + 1L) % m + m - 1L;
            }
         }

         long l12 = l14 / l8;
         l14 = 2147483648L * (l14 - l12 * l8) - l12 * l9;
         if (l14 < 0L) {
            l14 = (l14 + 1L) % m + m - 1L;
         }
      }

      if (l4 != 0L) {
         long l7 = m / l4;
         long l13 = b / l7;
         l14 -= l13 * (m - l4 * l7);
         if (l14 > 0L) {
            l14 -= m;
         }

         l14 += l4 * (b - l13 * l7);
         if (l14 < 0L) {
            l14 = (l14 + 1L) % m + m - 1L;
         }
      }

      return l14;
   }

   public long subMultMod_pre(long a) {
      a -= this.cL;
      if (a < 0L) {
         a = (a + this.pL) % this.pL;
      }

      long a_rem;
      long tmp;
      if (a < 2147483648L) {
         a_rem = a;
         tmp = 0L;
      } else {
         long a_mult = a / 2147483648L;
         a_rem = a - 2147483648L * a_mult;
         if (a_mult >= 2147483648L) {
            a_mult -= 2147483648L;
            tmp = this.l20;
         } else {
            tmp = 0L;
         }

         if (a_mult != 0L) {
            long pl_a_mult = this.pL / a_mult;
            long pL_a_rem = this.bL / pl_a_mult;
            tmp -= pL_a_rem * (this.pL - a_mult * pl_a_mult);
            if (tmp > 0L) {
               tmp -= this.pL;
            }

            tmp += a_mult * (this.bL - pL_a_rem * pl_a_mult);
            if (tmp < 0L) {
               tmp = (tmp + 1L) % this.pL + this.pL - 1L;
            }
         }

         long l12 = tmp / this.p_mult;
         tmp = 2147483648L * (tmp - l12 * this.p_mult) - l12 * this.p_rem;
         if (tmp < 0L) {
            tmp = (tmp + 1L) % this.pL + this.pL - 1L;
         }
      }

      if (a_rem != 0L) {
         long l7 = this.pL / a_rem;
         long l13 = this.bL / l7;
         tmp -= l13 * (this.pL - a_rem * l7);
         if (tmp > 0L) {
            tmp -= this.pL;
         }

         tmp += a_rem * (this.bL - l13 * l7);
         if (tmp < 0L) {
            tmp = (tmp + 1L) % this.pL + this.pL - 1L;
         }
      }

      return tmp;
   }

   public static long subMultMod(long a, long b, long c, long m) {
      a -= c;
      if (a < 0L) {
         a = (a + m) % m;
      }

      long l4;
      long l14;
      if (a < 2147483648L) {
         l4 = a;
         l14 = 0L;
      } else {
         long l5 = a / 2147483648L;
         l4 = a - 2147483648L * l5;
         long l8 = m / 2147483648L;
         long l9 = m - 2147483648L * l8;
         if (l5 >= 2147483648L) {
            l5 -= 2147483648L;
            long l10 = b / l8;
            l14 = 2147483648L * (b - l10 * l8) - l10 * l9;
            if (l14 < 0L) {
               l14 = (l14 + 1L) % m + m - 1L;
            }
         } else {
            l14 = 0L;
         }

         if (l5 != 0L) {
            long l6 = m / l5;
            long l11 = b / l6;
            l14 -= l11 * (m - l5 * l6);
            if (l14 > 0L) {
               l14 -= m;
            }

            l14 += l5 * (b - l11 * l6);
            if (l14 < 0L) {
               l14 = (l14 + 1L) % m + m - 1L;
            }
         }

         long l12 = l14 / l8;
         l14 = 2147483648L * (l14 - l12 * l8) - l12 * l9;
         if (l14 < 0L) {
            l14 = (l14 + 1L) % m + m - 1L;
         }
      }

      if (l4 != 0L) {
         long l7 = m / l4;
         long l13 = b / l7;
         l14 -= l13 * (m - l4 * l7);
         if (l14 > 0L) {
            l14 -= m;
         }

         l14 += l4 * (b - l13 * l7);
         if (l14 < 0L) {
            l14 = (l14 + 1L) % m + m - 1L;
         }
      }

      if (l14 > m) {
         throw new ArithmeticException();
      } else {
         return l14;
      }
   }

   public static void main(String[] args) {
      PdgfDefaultRandom rng = new PdgfDefaultRandom();
      BigInteger pB = BigInteger.valueOf(9223372036854775802L);
      BigInteger bB = BigInteger.valueOf(Math.abs(rng.nextLong()));
      BigInteger cB = BigInteger.valueOf(Math.abs(rng.nextLong()));
      BigIntTupel tuple = getElementAndInverseElementModP(rng, bB.longValue(), pB);
      BijectivePermutationParameter params = new BijectivePermutationParameter(pB.longValue(), pB, tuple.b, tuple.b_inv, cB);
      System.out.println(params);
      BijectivePermutationBigInt big = new BijectivePermutationBigInt(params);
      new BijectivePermutationModLongFallback(params);
      System.out.println(big);
      Benchmarker[] batch = createSpeedTestBatch(params);
      BenchmarkExecutor.start(batch, 3000L, 4);
      System.out.println("starting correctness test (1min)");
   }

   private static Benchmarker[] createSpeedTestBatch(final BijectivePermutationParameter params) {
      ArrayList<Benchmarker<Object>> batch = new ArrayList<>();
      batch.add(new Benchmarker<Object>(BijectivePermutationBigInt.class.getName() + ".perm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationBigInt(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationBigInt.class.getName() + ".invPerm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationBigInt(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLongFallback.class.getName() + ".perm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLongFallback(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLongFallback.class.getName() + ".invPerm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLongFallback(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLongFallback.class.getName() + ".perm(y) small y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLongFallback(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = 10L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLongFallback.class.getName() + ".perm(y) big y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLongFallback(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = Long.MAX_VALUE - 1001L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLongFallback.class.getName() + ".invPerm(y) small y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLongFallback(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = 1L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLongFallback.class.getName() + ".invPerm(y) big y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLongFallback(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = Long.MAX_VALUE - 1001L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLong.class.getName() + ".perm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLong.class.getName() + ".invPerm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLong.class.getName() + ".perm(y) small y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = 10L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLong.class.getName() + ".perm(y) big y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = Long.MAX_VALUE - 1001L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLong.class.getName() + ".invPerm(y) small y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = 1L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationModLong.class.getName() + ".invPerm(y) big y", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationModLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();
         long max = Long.MAX_VALUE - 1001L;

         @Override
         public Object calc(long i) {
            long y = this.max + (long)(this.rng.nextDouble() * 1000.0);
            return this.perm.getInversePermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationLong.class.getName() + ".perm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getPermutation(y);
         }
      });
      batch.add(new Benchmarker<Object>(BijectivePermutationLong.class.getName() + ".invPerm(y)", "", 0.3) {
         BijectivePermutation perm = new BijectivePermutationLong(params);
         PdgfDefaultRandom rng = new PdgfDefaultRandom();

         @Override
         public Object calc(long i) {
            long y = (long)(this.rng.nextDouble() * 9.223372E18F);
            return this.perm.getInversePermutation(y);
         }
      });
      return batch.toArray(new Benchmarker[batch.size()]);
   }

   private static void correctnessTest(PdgfDefaultRandom rng, BijectivePermutationBigInt big, BijectivePermutationModLongFallback mod) {
      Timer t = new Timer(TimeUnit.MINUTES.toMillis(1L), "");
      t.start();
      int r = 0;

      while (t.isRunning()) {
         for (int i = 0; i < 10000; i++) {
            long y = Math.abs(rng.nextLong());
            long permBig = big.getPermutation(y);
            long invBig = big.getInversePermutation(y);
            long validate = big.getInversePermutation(permBig);
            if (y != validate) {
               System.out.println("ERR: Big invPerm(perm(y))=y missmatch. y: " + y + " perm(y): " + permBig + " invPerm(perm(y): " + validate);
            }

            validate = big.getPermutation(invBig);
            if (y != validate) {
               System.out.println("ERR: Big Perm(invPerm(y))=y missmatch. y: " + y + " invPerm(y): " + invBig + " perm(invPerm(y): " + validate);
            }

            long permMod = mod.getPermutation(y);
            long invMod = mod.getInversePermutation(y);
            validate = mod.getInversePermutation(permMod);
            if (y != validate) {
               System.out.println("ERR: MOD invPerm(perm(y))=y missmatch. y: " + y + " perm(y): " + permBig + " invPerm(perm(y): " + validate);
            }

            validate = mod.getPermutation(invMod);
            if (y != validate) {
               System.out.println("ERR: MOD Perm(invPerm(y))=y missmatch. y: " + y + " invPerm(y): " + invBig + " perm(invPerm(y): " + validate);
            }

            if (permBig != permMod) {
               System.out.println("ERR: MOD big.perm(y)!=mod.perm(y) y: " + y + " big.perm(y): " + permBig + " mod.perm(y): " + permMod);
            }

            if (invBig != invMod) {
               System.out.println("ERR: MOD big.invPerm(y)!=mod.invPerm(y) y: " + y + " big.invPerm(y): " + invBig + " mod.invPerm(y): " + invMod);
            }
         }
      }
   }

   public static long modAddBig(long a, long b, long p) {
      return BigInteger.valueOf(a).add(BigInteger.valueOf(b)).mod(BigInteger.valueOf(p)).longValue();
   }

   @Override
   public boolean equals(Object obj) {
      if (obj == this) {
         return true;
      } else if (!(obj instanceof BijectivePermutationModLongFallback)) {
         return false;
      } else {
         BijectivePermutationModLongFallback o = (BijectivePermutationModLongFallback)obj;
         return o.pL == this.pL && o.bL == this.bL && o.cL == this.cL;
      }
   }

   @Override
   public int hashCode() {
      return (int)(this.pL ^ this.pL >>> 32) ^ (int)(this.bL ^ this.bL >>> 32) ^ (int)(this.cL ^ this.cL >>> 32);
   }
}
