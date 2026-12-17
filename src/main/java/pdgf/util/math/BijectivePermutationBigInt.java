package pdgf.util.math;

import java.math.BigInteger;

public class BijectivePermutationBigInt extends BijectivePermutation {
   private BigInteger b;
   private BigInteger c;
   private BigInteger b_inv;
   private BigInteger p;

   protected BijectivePermutationBigInt(BijectivePermutationParameter parameterObject) {
      super(parameterObject, parameterObject.max);
      this.p = parameterObject.p;
      this.b = parameterObject.b;
      this.b_inv = parameterObject.b_inv;
      this.c = parameterObject.c;
   }

   @Override
   public long getPermutation(BigInteger x) {
      return x.multiply(this.b).add(this.c).mod(this.p).longValue();
   }

   @Override
   public long getPermutation(long x) {
      return BigInteger.valueOf(x).multiply(this.b).add(this.c).mod(this.p).longValue();
   }

   @Override
   public long getInversePermutation(BigInteger y) {
      return y.subtract(this.c).multiply(this.b_inv).mod(this.p).longValue();
   }

   @Override
   public long getInversePermutation(long y) {
      return BigInteger.valueOf(y).subtract(this.c).multiply(this.b_inv).mod(this.p).longValue();
   }

   @Override
   public boolean equals(Object obj) {
      if (obj == this) {
         return true;
      } else if (!(obj instanceof BijectivePermutationBigInt)) {
         return false;
      } else {
         BijectivePermutationBigInt o = (BijectivePermutationBigInt)obj;
         return o.p.equals(this.p) && o.b.equals(this.b) && o.c.equals(this.c);
      }
   }

   @Override
   public int hashCode() {
      return this.p.hashCode() ^ this.b.hashCode() ^ this.c.hashCode();
   }
}
