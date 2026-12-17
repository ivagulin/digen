package pdgf.util.math;

import java.math.BigInteger;
import java.util.ArrayList;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.random.PdgfDefaultRandom;

public class BijectivePermutationLongPow2 extends BijectivePermutation {
   private final long b_invL;
   private final long bL;
   private final long cL;
   private final long pL;
   private final long pL_pow;

   protected BijectivePermutationLongPow2(BijectivePermutationParameter parameterObject) {
      super(parameterObject, parameterObject.max);
      this.pL = parameterObject.p.longValue();
      this.bL = parameterObject.b.longValue();
      this.b_invL = parameterObject.b_inv.longValue();
      this.cL = parameterObject.c.longValue();
      if (!NumberUtils.isPowOf2(this.pL)) {
         throw new IllegalArgumentException("Parameter pL=" + this.pL + " must be power of two, else this implementation will fail. " + parameterObject);
      } else {
         this.pL_pow = this.pL - 1L;
      }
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
   public long getPermutation(long x) {
      return x * this.bL + this.cL & this.pL_pow;
   }

   public void checkParameterBounds(long x) {
      if (x >= this.pL) {
         throw new IllegalArgumentException("x is out of bounds. Allowed range: [0," + (this.pL - 1L) + "] x: " + x);
      }
   }

   @Override
   public long getInversePermutation(BigInteger y) {
      return this.getInversePermutation(y.longValue());
   }

   @Override
   public long getInversePermutation(long y) {
      long res = (y - this.cL) * this.b_invL;
      return res < 0L ? res + this.pL & this.pL_pow : res & this.pL_pow;
   }

   public static void main(String[] args) {
      PdgfDefaultRandom r = new PdgfDefaultRandom(12341234L);
      long max = NumberUtils.pow(2L, 28);
      System.out.println("max: " + max + " is power of 2: " + NumberUtils.isPowOf2(max));
      BijectivePermutationParameter param = BijectivePermutation.getPermutationParameters(max, r);
      System.out.println(param);
      BijectivePermutationLongPow2 bp_pow = new BijectivePermutationLongPow2(param);
      BijectivePermutationLong bp = new BijectivePermutationLong(param);
      validate(bp, bp_pow);
      runBenchmark(bp_pow);
      runBenchmark(bp);
   }

   private static void validate(BijectivePermutationLong bp, BijectivePermutationLongPow2 bp_pow) {
      System.out.println("Validating.....");
      long max = bp.getMax();

      for (long i = 0L; i < max; i++) {
         if (bp.getInversePermutation(i) != bp_pow.getInversePermutation(i)) {
            System.out
               .println(
                  "getInversePermutation validationError: perm(" + i + "): " + bp.getInversePermutation(i) + " powPerm: " + bp_pow.getInversePermutation(i)
               );
         }

         if (bp.getPermutation(i) != bp_pow.getPermutation(i)) {
            System.out
               .println("getPermutation validationError: perm(" + i + "): " + bp.getInversePermutation(i) + " powPerm: " + bp_pow.getInversePermutation(i));
         }
      }

      System.out.println("is valid!");
   }

   private static void runBenchmark(final BijectivePermutation bp) {
      ArrayList<Benchmarker<Long>> batch = new ArrayList<>();
      batch.add(new Benchmarker<Long>(bp.getClass().getSimpleName() + "#getInversePermutation", "", 0.3) {
         BijectivePermutation perm = bp;

         public Long calc(long i) {
            return this.perm.getInversePermutation(i);
         }
      });
      batch.add(new Benchmarker<Long>(bp.getClass().getSimpleName() + "#getPermutation", "", 0.3) {
         BijectivePermutation perm = bp;

         public Long calc(long i) {
            return this.perm.getPermutation(i);
         }
      });
      BenchmarkExecutor.start(batch, 3000L, 3);
   }

   public static long mathematicalMod(long x, long modulus) {
      return (x % modulus + modulus) % modulus;
   }

   public static int mathematicalMod(int x, int modulus) {
      return (x % modulus + modulus) % modulus;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj == this) {
         return true;
      } else if (!(obj instanceof BijectivePermutationLongPow2)) {
         return false;
      } else {
         BijectivePermutationLongPow2 o = (BijectivePermutationLongPow2)obj;
         return o.pL == this.pL && o.bL == this.bL && o.cL == this.cL;
      }
   }

   @Override
   public int hashCode() {
      return (int)(this.pL ^ this.pL >>> 32) ^ (int)(this.bL ^ this.bL >>> 32) ^ (int)(this.cL ^ this.cL >>> 32);
   }
}
