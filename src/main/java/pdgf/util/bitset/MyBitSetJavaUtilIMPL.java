package pdgf.util.bitset;

import java.util.BitSet;

public class MyBitSetJavaUtilIMPL extends MyBitSet {
   private BitSet bitset = new BitSet();

   @Override
   public boolean get(int index) {
      return this.bitset.get(index);
   }

   @Override
   public void set(int index) {
      this.bitset.set(index);
   }

   @Override
   public void set(int index, boolean value) {
      this.bitset.set(index, value);
   }

   @Override
   public int cardinality() {
      return this.bitset.cardinality();
   }

   @Override
   public int nextSetBit(int fromIndex) {
      return this.bitset.nextSetBit(fromIndex);
   }

   @Override
   public int nextClearBit(int index) {
      return this.bitset.nextClearBit(index);
   }
}
