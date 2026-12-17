package pdgf.util.math;

import java.math.BigInteger;

public class BijectivePermutationParameter {
   public long max;
   public final BigInteger p;
   public final BigInteger b;
   public final BigInteger b_inv;
   public final BigInteger c;

   public BijectivePermutationParameter(long max, BigInteger p, BigInteger b, BigInteger b_inv, BigInteger c) {
      this.max = max;
      this.p = p;
      this.b = b;
      this.b_inv = b_inv;
      this.c = c;
   }

   @Override
   public String toString() {
      return "PermuationParameters: max/p: " + this.p + " b: " + this.b + " b_inv: " + this.b_inv + " c: " + this.c;
   }
}
