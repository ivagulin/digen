package pdgf.common.util.benchmarker;

public class BenchmarkResult implements Comparable<BenchmarkResult> {
   private long value;
   private String name;
   private Benchmarker batch;
   private int idx;

   public BenchmarkResult(long valuesPerSecond, int idx, Benchmarker batch) {
      this(valuesPerSecond, idx, batch.getName());
   }

   public BenchmarkResult(long valuesPerSecond, int idx, String name) {
      this.idx = idx;
      this.value = valuesPerSecond;
      this.name = name;
   }

   public BenchmarkResult(BenchmarkResult that) {
      this.idx = that.idx;
      this.value = that.value;
      this.name = that.name;
      this.batch = that.batch;
   }

   public int compareTo(BenchmarkResult o) {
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

   public Benchmarker getBatch() {
      return this.batch;
   }

   public void setValue(long l) {
      this.value = l;
   }
}
