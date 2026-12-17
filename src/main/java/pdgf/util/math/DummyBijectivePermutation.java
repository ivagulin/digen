package pdgf.util.math;

import java.math.BigInteger;

public class DummyBijectivePermutation extends BijectivePermutation {
   public DummyBijectivePermutation(long max) {
      super(null, max);
   }

   @Override
   public long getPermutation(BigInteger x) {
      return x.intValue() == 0 ? 0L : 1L;
   }

   @Override
   public long getPermutation(long x) {
      return x == 0L ? 0L : 1L;
   }

   @Override
   public long getInversePermutation(BigInteger y) {
      return y.intValue() == 0 ? 0L : 1L;
   }

   @Override
   public long getInversePermutation(long y) {
      return y == 0L ? 0L : 1L;
   }

   @Override
   public boolean equals(Object obj) {
      return obj instanceof DummyBijectivePermutation ? ((DummyBijectivePermutation)obj).getMax() == this.getMax() : false;
   }

   @Override
   public int hashCode() {
      return (int)this.getMax();
   }
}
