package pdgf.util.io.generator;

import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.AppendableCacheAware;

public final class DoubleWriteable extends Number implements AppendableCacheAware, WriteableDouble, Comparable<DoubleWriteable> {
   private double value;
   private String valueToString;

   public DoubleWriteable setValue(double value) {
      this.value = value;
      this.valueToString = null;
      return this;
   }

   @Override
   public int intValue() {
      return (int)this.value;
   }

   @Override
   public long longValue() {
      return (long)this.value;
   }

   @Override
   public float floatValue() {
      return (float)this.value;
   }

   @Override
   public double doubleValue() {
      return this.value;
   }

   @Override
   public boolean equals(Object obj) {
      return obj instanceof DoubleWriteable && Double.doubleToLongBits(((DoubleWriteable)obj).value) == Double.doubleToLongBits(this.value);
   }

   @Override
   public int hashCode() {
      long bits = Double.doubleToLongBits(this.value);
      return (int)(bits ^ bits >>> 32);
   }

   public int compareTo(DoubleWriteable o) {
      return Double.compare(this.value, o.value);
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

   @Override
   public Writeable clone() throws CloneNotSupportedException {
      return (Writeable)super.clone();
   }
}
