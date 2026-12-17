package pdgf.util.io.generator;

public class StaticValueWriteable extends Number implements Writeable {
   private Number staticNumVal;
   private String staticValue;

   public StaticValueWriteable(Number staticNumVal, String staticValue) {
      this.staticNumVal = staticNumVal;
      this.staticValue = staticValue;
   }

   @Override
   public Writeable clone() throws CloneNotSupportedException {
      return (Writeable)super.clone();
   }

   @Override
   public String toString() {
      return this.staticValue;
   }

   @Override
   public int intValue() {
      return this.staticNumVal.intValue();
   }

   @Override
   public long longValue() {
      return this.staticNumVal.longValue();
   }

   @Override
   public float floatValue() {
      return this.staticNumVal.floatValue();
   }

   @Override
   public double doubleValue() {
      return this.staticNumVal.doubleValue();
   }
}
