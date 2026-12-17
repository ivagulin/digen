package pdgf.util.math;

import java.math.BigInteger;

public class BijectivePermuationValidationWrapper extends BijectivePermutation {
   BijectivePermutation a;
   BijectivePermutation b;

   public BijectivePermuationValidationWrapper(BijectivePermutation a, BijectivePermutation b) {
      super(a.parameters, a.getMax());
      this.a = a;
      this.b = b;
   }

   private void validateError(String name, Object aa, Object bb) {
      throw new Error(
         "Validation miss match in: "
            + name
            + " \n"
            + this.a.getClass().getName()
            + " value: "
            + aa
            + "\n"
            + this.b.getClass().getName()
            + " value: "
            + bb
            + "\nParameter:"
            + this.a
      );
   }

   @Override
   public long getPermutation(BigInteger x) {
      long theA = this.a.getPermutation(x);
      long theB = this.b.getPermutation(x);
      if (theA != theB) {
         this.validateError("getPermutation(BigInteger " + x + ")", theA, theB);
      }

      return theA;
   }

   @Override
   public long getPermutation(long x) {
      long theA = this.a.getPermutation(x);
      long theB = this.b.getPermutation(x);
      if (theA != theB) {
         this.validateError("getPermutation(long  " + x + ")", theA, theB);
      }

      return theA;
   }

   @Override
   public long getInversePermutation(BigInteger y) {
      long theA = this.a.getInversePermutation(y);
      long theB = this.b.getInversePermutation(y);
      if (theA != theB) {
         this.validateError("getInversePermutation(BigInteger " + y + ")", theA, theB);
      }

      return theA;
   }

   @Override
   public long getInversePermutation(long y) {
      long theA = this.a.getInversePermutation(y);
      long theB = this.b.getInversePermutation(y);
      if (theA != theB) {
         this.validateError("getInversePermutation(long " + y + ")", theA, theB);
      }

      return theA;
   }

   @Override
   public boolean equals(Object x) {
      boolean theA = this.a.equals(x);
      boolean theB = this.b.equals(x);
      if (theA != theB) {
         this.validateError("equals(Object x)", theA, theB);
      }

      return theA;
   }

   @Override
   public int hashCode() {
      int theA = this.a.hashCode();
      int theB = this.b.hashCode();
      if (theA != theB) {
         this.validateError("hashCode()", theA, theB);
      }

      return theA;
   }
}
