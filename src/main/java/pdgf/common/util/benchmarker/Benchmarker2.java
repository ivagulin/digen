package pdgf.common.util.benchmarker;

import java.util.ArrayList;
import java.util.List;
import pdgf.common.NumberUtils;
import pdgf.common.Timer;

public abstract class Benchmarker2<T extends Benchmarker2.Sink> {
   long time;
   public String name;
   public String desc;
   private T sink;

   public Benchmarker2(String name, String desc, T sink) {
      this.setName(name);
      this.setDesc(desc);
      this.setSink(sink);
   }

   public void setSink(T sink) {
      this.sink = sink;
   }

   public T getSink() {
      return this.sink;
   }

   public long getTime() {
      return this.time;
   }

   public Benchmarker2<T>.BenchmarkerResult startBenchmark(long desiredRunningTime, long warmupTime) {
      double warmupTimeRatio = desiredRunningTime / warmupTime;
      long benchIterations = (long)(this.doTimedBenchmark(warmupTime) / warmupTimeRatio);
      long benchIterationsTime = this.doBenchmark(benchIterations);
      return new Benchmarker2.BenchmarkerResult(benchIterationsTime, benchIterations);
   }

   public long doBenchmark(long iterations) {
      long start = System.currentTimeMillis();

      for (long i = 0L; i < iterations; i++) {
         this.calc(i, this.sink);
      }

      this.time = System.currentTimeMillis() - start;
      return this.time;
   }

   public int getSinkValue() {
      return this.sink.getSinkValue();
   }

   public long doTimedBenchmark(long durationInMs) {
      long iter = 0L;
      Timer timer = new Timer(durationInMs, "");
      timer.start();

      while (timer.isRunning()) {
         this.calc(iter++, this.sink);
      }

      return iter;
   }

   public void calc(long val) {
      this.calc(val, this.sink);
   }

   public abstract void calc(long var1, T var3);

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

   public static <E extends Benchmarker2.Sink> ArrayList<Benchmarker2<E>> createBatch(Class<E> class1) {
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

   public static class CharArraySink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private char[] last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(char[] t) {
         this.last = t;
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class IdentityHashCodeSink implements Benchmarker2.Sink {
      protected int sinkVal = 0;
      private Object last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(Object t) {
         this.last = t;
         this.sinkVal = this.sinkVal + System.identityHashCode(t);
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class IntArraySink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private int[] last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(int[] t) {
         this.last = t;
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class IntegerSink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private int last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(int t) {
         this.last = t;
         this.sinkVal += t;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class ListSink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private List last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(List t) {
         this.last = t;
         this.sinkVal = this.sinkVal + t.size();
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class LongArraySink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private long[] last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(long[] t) {
         this.last = t;
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class LongSink implements Benchmarker2.Sink {
      private long sinkVal = 0L;
      private long last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(long t) {
         this.last = t;
         this.sinkVal += t;
      }

      @Override
      public int getSinkValue() {
         return (int)this.sinkVal;
      }
   }

   public static class NumberSink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private Number last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(Number t) {
         this.last = t;
         this.sinkVal = this.sinkVal + t.intValue();
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public static class ObjArraySink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private Object[] last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(Object[] t) {
         this.last = t;
         this.sinkVal += t.length;
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }

   public interface Sink {
      int getSinkValue();

      Object getLastValue();
   }

   public static class StringSink implements Benchmarker2.Sink {
      private int sinkVal = 0;
      private String last;

      @Override
      public Object getLastValue() {
         return this.last;
      }

      public void sink(String t) {
         this.last = t;
         this.sinkVal = this.sinkVal + t.length();
      }

      @Override
      public int getSinkValue() {
         return this.sinkVal;
      }
   }
}
