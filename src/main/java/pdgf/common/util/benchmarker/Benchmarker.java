package pdgf.common.util.benchmarker;

import java.util.ArrayList;
import java.util.List;
import pdgf.common.NumberUtils;
import pdgf.common.Timer;

public abstract class Benchmarker<T> {
   long time;
   public String name;
   public String desc;
   private Benchmarker.Sink sink = new Benchmarker.IdentityHashCodeSink();

   public Benchmarker(String name, String desc, Benchmarker.Sink s) {
      this(name, desc);
      this.sink = s;
   }

   public Benchmarker(String name, String desc) {
      this.setName(name);
      this.setDesc(desc);
   }

   @Deprecated
   public Benchmarker(String name, String desc, double warmupTimePercentage) {
      this(name, desc);
   }

   public long getTime() {
      return this.time;
   }

   public Benchmarker<T>.BenchmarkerResult startBenchmark(long desiredRunningTime, long warmupTime) {
      double warmupTimeRatio = desiredRunningTime / warmupTime;
      long benchIterations = (long)(this.doTimedBenchmark(warmupTime) / warmupTimeRatio);
      long benchIterationsTime = this.doBenchmark(benchIterations);
      return new Benchmarker.BenchmarkerResult(benchIterationsTime, benchIterations);
   }

   public long doBenchmark(long iterations) {
      long start = System.currentTimeMillis();

      for (long i = 0L; i < iterations; i++) {
         this.sink(this.calc(i));
      }

      this.time = System.currentTimeMillis() - start;
      return this.time;
   }

   public void sink(T calc) {
      this.sink.sink(calc);
   }

   public int getSinkValue() {
      return this.sink.getSinkValue();
   }

   public long doTimedBenchmark(long durationInMs) {
      long iter = 0L;
      Timer timer = new Timer(durationInMs, "");
      timer.start();

      while (timer.isRunning()) {
         this.sink.sink(this.calc(iter++));
      }

      return iter;
   }

   public void setSink(Benchmarker.Sink<T> sink) {
      this.sink = sink;
   }

   public abstract T calc(long var1);

   public void setName(String name) {
      this.name = name;
   }

   public String getName() {
      return this.name;
   }

   public void setDesc(String desc) {
      this.desc = desc;
   }

   public String getDesc() {
      return this.desc;
   }

   public static <E> ArrayList<Benchmarker<E>> createBatch(Class<E> class1) {
      return new ArrayList<>();
   }

   class BenchmarkerResult {
      public long time;
      public long iterations;

      public BenchmarkerResult(long time, long iterations) {
         this.time = time;
         this.iterations = iterations;
      }

      @Override
      public String toString() {
         return "Time: " + NumberUtils.formatTime(this.time) + " Vals: " + this.iterations + " iter/sec: " + this.time * this.iterations / 1000L;
      }
   }

   public static class CharArraySink implements Benchmarker.Sink<char[]> {
      private int sinkVal = 0;

      public void sink(char[] t) {
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class IdentityHashCodeSink implements Benchmarker.Sink {
      private int sinkVal = 0;

      @Override
      public void sink(Object t) {
         this.sinkVal = this.sinkVal + System.identityHashCode(t);
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class IntArraySink implements Benchmarker.Sink<int[]> {
      private int sinkVal = 0;

      public void sink(int[] t) {
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class IntegerSink implements Benchmarker.Sink<Integer> {
      private int sinkVal = 0;

      public void sink(Integer t) {
         this.sinkVal = this.sinkVal + t;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class ListSink implements Benchmarker.Sink<List> {
      private int sinkVal = 0;

      public void sink(List t) {
         this.sinkVal = this.sinkVal + t.size();
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class LongArraySink implements Benchmarker.Sink<long[]> {
      private int sinkVal = 0;

      public void sink(long[] t) {
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class LongSink implements Benchmarker.Sink<Long> {
      private long sinkVal = 0L;

      public void sink(Long t) {
         this.sinkVal = this.sinkVal + t;
      }

      @Override
      public int getSinkValue() {
         return (int)this.sinkVal;
      }
   }

   public static class NumberSink implements Benchmarker.Sink<Number> {
      private int sinkVal = 0;

      public void sink(Number t) {
         this.sinkVal = this.sinkVal + t.intValue();
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class ObjArraySink implements Benchmarker.Sink<Object[]> {
      private int sinkVal = 0;

      public void sink(Object[] t) {
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public interface Sink<T> {
      void sink(T var1);

      int getSinkValue();
   }

   public static class StringSink implements Benchmarker.Sink<String> {
      private int sinkVal = 0;

      public void sink(String t) {
         this.sinkVal = this.sinkVal + t.length();
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }
}
