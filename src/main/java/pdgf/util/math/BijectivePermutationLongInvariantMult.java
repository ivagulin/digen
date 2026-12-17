package pdgf.util.math;

import java.math.BigInteger;
import java.util.ArrayList;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.random.PdgfDefaultRandom;

public class BijectivePermutationLongInvariantMult extends BijectivePermutation {
   private final long b_invL;
   private final long bL;
   private final long cL;
   private final long pL;
   private final double p_inv_d;

   protected BijectivePermutationLongInvariantMult(BijectivePermutationParameter parameterObject) {
      super(parameterObject, parameterObject.max);
      this.pL = parameterObject.p.longValue();
      this.bL = parameterObject.b.longValue();
      this.b_invL = parameterObject.b_inv.longValue();
      this.cL = parameterObject.c.longValue();
      this.p_inv_d = 1.0 / this.pL;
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
      return (x.longValue() * this.bL + this.cL) % this.pL;
   }

   @Override
   public long getPermutation(long x) {
      long tmp = x * this.bL + this.cL;
      tmp -= (long)(tmp * this.p_inv_d) * this.pL;
      return tmp >= this.pL ? tmp - this.pL : tmp;
   }

   public void checkParameterBounds(long x) {
      if (x >= this.pL) {
         throw new IllegalArgumentException("x is out of bounds. Allowed range: [0," + (this.pL - 1L) + "] x: " + x + this);
      }
   }

   @Override
   public long getInversePermutation(BigInteger y) {
      return this.getInversePermutation(y.longValue());
   }

   @Override
   public long getInversePermutation(long y) {
      long tmp = (y - this.cL) * this.b_invL;
      long res = tmp - (long)(tmp * this.p_inv_d) * this.pL;
      return res < 0L ? res + this.pL : res;
   }

   public static void main(String[] args) {
      PdgfDefaultRandom r = new PdgfDefaultRandom(12341234L);
      long max = NumberUtils.pow(2L, 34) + 1L;
      System.out.println("max: " + max + " is power of 2: " + NumberUtils.isPowOf2(max));
      BijectivePermutationParameter param = BijectivePermutation.getPermutationParameters(max, r);
      System.out.println(param);
      new BijectivePermutationLongInvariantMult(param);
      ArrayList<Benchmarker<Long>> batch = new ArrayList<>();
      runBenchmark(batch, new BijectivePermutationLongInvariantMult(param));
      runBenchmark(batch, new BijectivePermutationLong(param));
      BenchmarkExecutor.start(batch, 3000L, 3);
   }

   private static void runBenchmark(ArrayList<Benchmarker<Long>> batch, final BijectivePermutation bp) {
      batch.add(new Benchmarker<Long>(bp.getClass().getSimpleName() + ".getInversePermutation", "", 0.3) {
         BijectivePermutation perm = bp;

         public Long calc(long i) {
            return this.perm.getInversePermutation(i);
         }
      });
      batch.add(new Benchmarker<Long>(bp.getClass().getSimpleName() + ".getPermutation", "", 0.3) {
         BijectivePermutation perm = bp;

         public Long calc(long i) {
            return this.perm.getPermutation(i);
         }
      });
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
      } else if (!(obj instanceof BijectivePermutationLongInvariantMult)) {
         return false;
      } else {
         BijectivePermutationLongInvariantMult o = (BijectivePermutationLongInvariantMult)obj;
         return o.pL == this.pL && o.bL == this.bL && o.cL == this.cL;
      }
   }

   @Override
   public int hashCode() {
      return (int)(this.pL ^ this.pL >>> 32) ^ (int)(this.bL ^ this.bL >>> 32) ^ (int)(this.cL ^ this.cL >>> 32);
   }
}
