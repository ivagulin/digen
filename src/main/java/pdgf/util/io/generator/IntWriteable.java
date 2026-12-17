package pdgf.util.io.generator;

import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.AppendableCacheAware;

public final class IntWriteable extends Number implements AppendableCacheAware {
   private int value;
   private String valueToString;

   public IntWriteable setValue(int value) {
      this.value = value;
      this.valueToString = null;
      return this;
   }

   @Override
   public int intValue() {
      return this.value;
   }

   @Override
   public long longValue() {
      return this.value;
   }

   @Override
   public float floatValue() {
      return this.value;
   }

   @Override
   public double doubleValue() {
      return this.value;
   }

   @Override
   public String toString() {
      String toReturn = this.valueToString;
      if (this.valueToString == null) {
         toReturn = String.valueOf(this.value);
         return this.valueToString = toReturn;
      } else {
         return toReturn;
      }
   }

   @Override
   public void toString(AppendableCache a) {
      if (this.valueToString != null) {
         a.append(this.valueToString);
      } else {
         a.append(this.value);
      }
   }
}
