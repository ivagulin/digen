package pdgf.util.io.generator;

import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.AppendableCacheAware;

public final class LongWriteable extends Number implements AppendableCacheAware, WriteableLong, Comparable<LongWriteable> {
   private long value;
   private String valueToString;

   public LongWriteable setValue(long value) {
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
      return this.value;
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
      return obj instanceof Number ? this.value == ((Number)obj).longValue() : false;
   }

   @Override
   public int hashCode() {
      return (int)(this.value ^ this.value >>> 32);
   }

   public int compareTo(LongWriteable o) {
      return compare(this.value, o.value);
   }

   public static int compare(long x, long y) {
      return x < y ? -1 : (x == y ? 0 : 1);
   }

   @Override
   public String toString() {
      if (this.valueToString == null) {
         this.valueToString = Long.toString(this.value);
      }

      return this.valueToString;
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
