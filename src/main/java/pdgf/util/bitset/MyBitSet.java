package pdgf.util.bitset;

import java.io.Serializable;

public abstract class MyBitSet implements Serializable {
   private static final long serialVersionUID = 3544364784276431550L;

   public abstract boolean get(int var1);

   public abstract void set(int var1);

   public abstract void set(int var1, boolean var2);

   public abstract int cardinality();

   public abstract int nextSetBit(int var1);

   public abstract int nextClearBit(int var1);
}
