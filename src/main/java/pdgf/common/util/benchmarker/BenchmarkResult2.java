package pdgf.common.util.benchmarker;

public class BenchmarkResult2 implements Comparable<BenchmarkResult2> {
   private long value;
   private String name;
   private Benchmarker2 batch;
   private int idx;

   public BenchmarkResult2(long valuesPerSecond, int idx, Benchmarker2 batch) {
      this(valuesPerSecond, idx, batch.getName());
   }

   public BenchmarkResult2(long valuesPerSecond, int idx, String name) {
      this.idx = idx;
      this.value = valuesPerSecond;
      this.name = name;
   }

   public int compareTo(BenchmarkResult2 o) {
      long thisVal = this.value;
      long anotherVal = o.value;
      return thisVal < anotherVal ? -1 : (thisVal == anotherVal ? 0 : 1);
   }

   @Override
   public String toString() {
      return this.name + " == " + this.value;
   }

   public String toString(String format) {
      return String.format(format, this.idx, this.name, this.value);
   }

   public String getName() {
      return this.name;
   }

   public long getValue() {
      return this.value;
   }

   public int getIDX() {
      return this.idx;
   }

   public Benchmarker2 getBatch() {
      return this.batch;
   }
}
