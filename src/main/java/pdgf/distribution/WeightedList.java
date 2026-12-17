package pdgf.distribution;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;
import pdgf.common.NumberUtils;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.BenchmarkResult;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.random.PdgfDefaultRandom;

public class WeightedList {
   private static final boolean TRACE = false;
   private static final boolean ALLOW_DOUBLE_TO_LONG_INFLATION = false;
   private static final boolean ALLOW_SCALE_DOWN_BY_GCD = true;
   private static final int MAX_BYTE_SIZE = 204800;
   private String name;
   private Object[][] values;
   private WeightedList.WeightedListChooserStrategy[] weights;
   private Map<String, Object[]> valueNameMapping = new HashMap<>();
   private Map<String, WeightedList.WeightedListChooserStrategy> weightNameMapping = new HashMap<>();
   private List<List<Long>> originalWeights;
   private List<String> valueColumnNames;
   private List<String> weightColumnNames;
   private static final DecimalFormatSymbols dfs = DecimalFormatSymbols.getInstance(Locale.US);
   private static final DecimalFormat df = new DecimalFormat("", dfs);
   private static final char decimalSeparator = dfs.getDecimalSeparator();
   private static final AtomicLong expandMethod = new AtomicLong();
   private static final AtomicLong cointTossMethod = new AtomicLong();
   private static final AtomicLong aliasMethod = new AtomicLong();
   private static final AtomicLong iterativeMethod = new AtomicLong();
   public static HashMap<String, AtomicLong> instances = new HashMap<>();

   public WeightedList(
      String name, List<String> valueColumnNames, List<String> weightColumnNames, List<List<Object>> valuesSource, List<List<Long>> weightsSource
   ) {
      this.name = name;
      this.originalWeights = weightsSource;
      this.valueColumnNames = valueColumnNames;
      this.weightColumnNames = weightColumnNames;
      this.weights = new WeightedList.WeightedListChooserStrategy[weightsSource.size()];

      for (int i = 0; i < this.weights.length; i++) {
         this.weights[i] = getWeightedListChooserStrategyLong(weightsSource.get(i));
         if (weightColumnNames.size() > 0) {
            this.weightNameMapping.put(weightColumnNames.get(i), this.weights[i]);
         }
      }

      this.values = new Object[valuesSource.size()][];

      for (int ix = 0; ix < this.values.length; ix++) {
         List<Object> rows = valuesSource.get(ix);
         Object[] tmp = new Object[rows.size()];
         this.values[ix] = tmp;

         for (int j = 0; j < tmp.length; j++) {
            tmp[j] = rows.get(j);
         }

         if (valueColumnNames.size() > 0) {
            this.valueNameMapping.put(valueColumnNames.get(ix), tmp);
         }
      }
   }

   public WeightedList(WeightedListBuilder wlb) {
      this(wlb.name, wlb.valueColumnNames, wlb.weightColumnNames, wlb.values, wlb.weights);
   }

   public int getValueIDForName(String name) {
      for (int i = 0; i < this.valueColumnNames.size(); i++) {
         if (this.valueColumnNames.get(i).equals(name)) {
            return i;
         }
      }

      return -1;
   }

   public int getWeightIDForName(String name) {
      for (int i = 0; i < this.weightColumnNames.size(); i++) {
         if (this.weightColumnNames.get(i).equals(name)) {
            return i;
         }
      }

      return -1;
   }

   public int getValueColumns() {
      return this.values.length;
   }

   public int getValueSize(int columnIndex) {
      return this.values[columnIndex].length;
   }

   public int getValueSize(String name) {
      return this.valueNameMapping.get(name).length;
   }

   public int getWeightDimensions() {
      return this.weights.length;
   }

   public int getWeightSize(int index) {
      return this.weights[index].getLength();
   }

   public int getWeightSize(String name) {
      return this.weightNameMapping.get(name).getLength();
   }

   public Object getValue(String valueColumnName, String weightColumnName, Random r) {
      return this.getValue(valueColumnName, this.getWeighted(weightColumnName, r));
   }

   public Object getValue(String valueColumnName, int index) {
      return this.valueNameMapping.get(index);
   }

   public Object getValue(int valueColumIdx, int weightColumnIdx, Random r) {
      return this.getValue(valueColumIdx, this.getWeighted(weightColumnIdx, r));
   }

   public Object getValue(int valueIdx, int index) {
      return this.values[valueIdx][index];
   }

   public int getWeighted(int weightColumnIdx, Random r) {
      return this.weights[weightColumnIdx].nextIndex(r);
   }

   public int getWeighted(String weightColumnName, Random r) {
      return this.weightNameMapping.get(weightColumnName).nextIndex(r);
   }

   public long getPlainWeightValue(int weightColumnIdx, int row) {
      return this.originalWeights.get(weightColumnIdx).get(row);
   }

   public String getName() {
      return this.name;
   }

   @Override
   public String toString() {
      StringBuilder sb = new StringBuilder();
      sb.append("create ").append(this.getName()).append(";\n");
      sb.append("set weights = ").append(this.weights.length).append(";\n");
      if (!this.valueColumnNames.isEmpty()) {
         sb.append("set names = (");

         for (int i = 0; i < this.valueColumnNames.size(); i++) {
            sb.append(this.valueColumnNames.get(i));
            if (i < this.valueColumnNames.size() - 1) {
               sb.append(", ");
            }
         }

         sb.append(":");

         for (int ix = 0; ix < this.weightColumnNames.size(); ix++) {
            sb.append(this.weightColumnNames.get(ix));
            if (ix < this.weightColumnNames.size() - 1) {
               sb.append(", ");
            }
         }

         sb.append(");\n");
      }

      for (int ixx = 0; ixx < this.values[0].length; ixx++) {
         sb.append("add (");

         for (int j = 0; j < this.values.length; j++) {
            Object v = this.values[j][ixx];
            if (v instanceof String) {
               sb.append('"').append(v).append('"');
            } else {
               sb.append(v);
            }

            if (j < this.values.length - 1) {
               sb.append(", ");
            }
         }

         sb.append(':');

         for (int j = 0; j < this.originalWeights.size(); j++) {
            sb.append(this.originalWeights.get(j).get(ixx));
            if (j < this.originalWeights.size() - 1) {
               sb.append(", ");
            }
         }

         sb.append(");\n");
      }

      return sb.toString();
   }

   private static int getDecimalPlaces(double d) {
      String string = df.format(d);
      return string.substring(string.lastIndexOf(decimalSeparator) + 1).length();
   }

   private static int getDecimalPlaces(double[] d) {
      int pos = 0;

      for (double e : d) {
         String string = df.format(e);
         pos = Math.max(pos, string.substring(string.lastIndexOf(decimalSeparator) + 1).length());
      }

      return pos;
   }

   private static int getDecimalPlaces(List<Double> d) {
      int pos = 0;

      for (double e : d) {
         String string = df.format(e);
         pos = Math.max(pos, string.substring(string.lastIndexOf(decimalSeparator) + 1).length());
      }

      return pos;
   }

   private static long[] scaleToLong(List<Double> d, int pow10) {
      long[] result = new long[d.size()];
      double multiplier = Math.pow(10.0, pow10);
      int pos = 0;

      for (int i = 0; i < result.length; i++) {
         result[i] = (long)(d.get(i) * multiplier);
      }

      return result;
   }

   private static long[] scaleToLong(double[] d, int pow10) {
      long[] result = new long[d.length];
      double multiplier = Math.pow(10.0, pow10);
      int pos = 0;

      for (int i = 0; i < result.length; i++) {
         result[i] = (long)(d[i] * multiplier);
      }

      return result;
   }

   static long gcd4(long x, long y) {
      while (x != 0L && y != 0L) {
         if (x >= y) {
            x %= y;
         } else {
            y %= x;
         }
      }

      return x + y;
   }

   private static long gcd(long number1, long... otherNumbers) {
      long result = number1;

      for (long number : otherNumbers) {
         result = gcd4(result, number);
      }

      return result;
   }

   private static long gcd(long... otherNumbers) {
      long result = otherNumbers[0];

      for (int i = 1; i < otherNumbers.length; i++) {
         result = gcd4(result, otherNumbers[i]);
      }

      return result;
   }

   private static long gcd(List<Long> otherNumbers) {
      long result = otherNumbers.get(0);

      for (int i = 1; i < otherNumbers.size(); i++) {
         result = gcd4(result, otherNumbers.get(i));
      }

      return result;
   }

   private static void scaleDownInplace(long[] scaled) {
      long gcd = gcd(scaled);
      if (gcd > 1L) {
         for (int i = 0; i < scaled.length; i++) {
            scaled[i] /= gcd;
         }
      }
   }

   private static long[] scaleDown(List<Long> scaled) {
      long gcd = gcd(scaled);
      if (gcd <= 1L) {
         return toPrimitiveArray(scaled);
      } else {
         long[] result = new long[scaled.size()];

         for (int i = 0; i < scaled.size(); i++) {
            result[i] = scaled.get(i) / gcd;
         }

         return result;
      }
   }

   private static long[] scaleDown(long[] scaled) {
      long gcd = gcd(scaled);
      if (gcd <= 1L) {
         return Arrays.copyOf(scaled, scaled.length);
      } else {
         long[] result = new long[scaled.length];

         for (int i = 0; i < scaled.length; i++) {
            result[i] = scaled[i] / gcd;
         }

         return result;
      }
   }

   private static long[] toPrimitiveArray(List<Long> scaled) {
      long[] result = new long[scaled.size()];
      int i = 0;

      for (long l : scaled) {
         result[i++] = l;
      }

      return result;
   }

   private long getByteSize() {
      long bytes = 0L;

      for (int i = 0; i < this.weights.length; i++) {
         bytes += this.weights[i].getByteSize();
      }

      return bytes;
   }

   public static void main(String[] args) throws FileNotFoundException {
      double dd = 1.54;
      double[] d = new double[]{1.0, 0.1, 0.125, 0.5};

      for (double e : d) {
         int pos = getDecimalPlaces(e);
         System.out.println("stellen: " + e + " -> " + pos);
      }

      long sum = (long)(sum(d) * Math.pow(10.0, 3.0));
      long[] scaled = scaleToLong(d, getDecimalPlaces(d));
      System.out.println(Arrays.toString(scaled));
      System.out.println("est byte size: " + WeightedList.ExpandMethod.estimateByteSize(sum));
      List<WeightedList> list = WeightedListBuilder.parse(new FileReader(new File("C:\\Users\\Michael\\Desktop\\tpc-ds - distributions\\output.txt")));
      long bytes = 0L;

      for (WeightedList weightedList : list) {
         bytes += weightedList.getByteSize();
      }

      System.out.printf("INSTANCES: \n%s size: %s \n", instancesCount(), NumberUtils.formatBytes(bytes));
      System.exit(0);
      HashMap<String, WeightedList> store = new HashMap<>();

      for (WeightedList weightedList : list) {
         store.put(weightedList.getName(), weightedList);
         String s = "[";

         for (WeightedList.WeightedListChooserStrategy wlcs : weightedList.weights) {
            s = s + wlcs.getClass().getName() + ", ";
         }

         System.out
            .printf(
               "%s size: %d \n values: %s \n weights: %s \n         %s \n\n",
               weightedList.getName(),
               weightedList.getWeightSize(0),
               weightedList.valueColumnNames.isEmpty() ? weightedList.values.length + "" : weightedList.valueColumnNames,
               weightedList.weightColumnNames.isEmpty() ? weightedList.weights.length + "" : weightedList.weightColumnNames,
               s
            );
      }

      new PdgfDefaultRandom();
      doBenchmarks();
   }

   public static HashMap<String, AtomicLong> instancesCount() {
      return instances;
   }

   public static WeightedList.WeightedListChooserStrategy getWeightedListChooserStrategy(long[] probs) {
      if (probs.length == 2) {
         cointTossMethod.incrementAndGet();
         return new WeightedList.CointTossMethod(probs);
      } else {
         probs = scaleDown(probs);
         long probsSum = sum(probs);
         if (probsSum > 0L && probsSum < 204800L && WeightedList.ExpandMethod.estimateByteSize(probsSum) < 204800L) {
            expandMethod.incrementAndGet();
            return new WeightedList.ExpandMethod(probs, probsSum);
         } else {
            aliasMethod.incrementAndGet();
            return new WeightedList.AliasMethod(normalize(probs, probsSum), false);
         }
      }
   }

   public static WeightedList.WeightedListChooserStrategy getWeightedListChooserStrategyLong(List<Long> probs) {
      if (probs.size() == 2) {
         cointTossMethod.incrementAndGet();
         return new WeightedList.CointTossMethod(probs);
      } else {
         long[] probsScaled = scaleDown(probs);
         long probsSum = sum(probsScaled);
         if (probsSum > 0L && probsSum < 204800L && WeightedList.ExpandMethod.estimateByteSize(probsSum) < 204800L) {
            expandMethod.incrementAndGet();
            return new WeightedList.ExpandMethod(probsScaled, probsSum);
         } else {
            aliasMethod.incrementAndGet();
            return new WeightedList.AliasMethod(normalize(probs, probsSum), false);
         }
      }
   }

   public static WeightedList.WeightedListChooserStrategy getWeightedListChooserStrategy(double[] probs) {
      if (probs.length == 2) {
         cointTossMethod.incrementAndGet();
         return new WeightedList.CointTossMethod(probs);
      } else if (probs.length <= 15) {
         iterativeMethod.incrementAndGet();
         return new WeightedList.IterativeDoubleMethod(probs);
      } else {
         aliasMethod.incrementAndGet();
         return new WeightedList.AliasMethod(normalize(probs), false);
      }
   }

   public static WeightedList.WeightedListChooserStrategy getWeightedListChooserStrategyDouble(List<Double> probs) {
      if (probs.size() == 2) {
         cointTossMethod.incrementAndGet();
         return new WeightedList.CointTossMethod(probs);
      } else if (probs.size() <= 15) {
         iterativeMethod.incrementAndGet();
         return new WeightedList.IterativeDoubleMethod(probs);
      } else {
         aliasMethod.incrementAndGet();
         return new WeightedList.AliasMethod(normalize(probs), false);
      }
   }

   private static double[] toDoubleArray(long[] probs) {
      double[] dProbs = new double[probs.length];

      for (int i = 0; i < probs.length; i++) {
         dProbs[i] = probs[i];
      }

      return dProbs;
   }

   private static List<Double> normalize(List<Double> probs) {
      ArrayList<Double> copy = new ArrayList<>(probs.size());
      double sum = sumDoubleList(probs);

      for (int i = 0; i < probs.size(); i++) {
         double val = probs.get(i) / sum;
         copy.add(val);
      }

      return copy;
   }

   private static double[] normalize(double[] probs) {
      double[] result = new double[probs.length];
      double sum = sum(probs);

      for (int i = 0; i < probs.length; i++) {
         result[i] = probs[i] / sum;
      }

      return result;
   }

   private static void normalizeInPlace(double[] probs, double sum) {
      for (int i = 0; i < probs.length; i++) {
         probs[i] /= sum;
      }
   }

   private static double[] normalize(double[] probs, double sum) {
      double[] result = new double[probs.length];

      for (int i = 0; i < probs.length; i++) {
         result[i] = probs[i] / sum;
      }

      return result;
   }

   private static double[] normalize(long[] probs, long sum) {
      double[] result = new double[probs.length];
      double dSum = sum;

      for (int i = 0; i < probs.length; i++) {
         result[i] = probs[i] / dSum;
      }

      return result;
   }

   private static double[] normalize(List<Long> probs, long sum) {
      double[] result = new double[probs.size()];
      double dSum = sum;

      for (int i = 0; i < probs.size(); i++) {
         result[i] = probs.get(i).longValue() / dSum;
      }

      return result;
   }

   private static double sumDoubleList(List<Double> probs) {
      double sum = 0.0;

      for (double number : probs) {
         sum += number;
      }

      return sum;
   }

   private static long sumLongList(List<Long> probs) {
      long sum = 0L;

      for (long number : probs) {
         sum += number;
      }

      return sum;
   }

   private static double sum(double[] probs) {
      double sum = 0.0;

      for (int i = 0; i < probs.length; i++) {
         sum += probs[i];
      }

      return sum;
   }

   private static long sum(long[] probs) {
      long sum = 0L;

      for (int i = 0; i < probs.length; i++) {
         sum += probs[i];
      }

      return sum;
   }

   private static void doBenchmarks() {
      int samples = 10000000;
      long[] probs = new long[]{100L, 100L, 100L, 200L, 100L, 10L};
      double probsSum = sum(probs);
      double[] dprobs = toDoubleArray(probs);
      normalizeInPlace(dprobs, probsSum);
      test(samples, probs, probsSum, new WeightedList.AliasMethod(dprobs, false));
      test(samples, probs, probsSum, new WeightedList.ExpandMethod(probs, (long)probsSum));
      test(samples, probs, probsSum, new WeightedList.IterativeLongMethod(probs));
      test(samples, probs, probsSum, new WeightedList.BinarySearchMethod(probs));
      test(samples, new long[]{60L, 40L}, 100.0, new WeightedList.CointTossMethod(new long[]{60L, 40L}));
      int[] maxProb = new int[]{10, 100, 100000, 10000000};

      for (int i = 0; i < maxProb.length; i++) {
         System.out.println("##############################################\nMaxProb: " + maxProb[i] + "\n#############################################");
         long time = 1000L;
         int iteration = 3;
         double warmup = 0.2;
         int[] sizes = new int[]{2, 5, 10, 20, 100, 500, 1000, 10000};
         BenchmarkResult[][] results = new BenchmarkResult[sizes.length][];

         for (int j = 0; j < results.length; j++) {
            results[j] = doBenchmark(sizes[j], time, iteration, warmup, maxProb[i]);
         }
      }
   }

   private static void test(int samples, long[] probs, double probsSum, WeightedList.WeightedListChooserStrategy m) {
      Random r = new Random();
      System.out.println("\n" + m.getClass().getName());
      int[] res = new int[probs.length];

      for (int i = 0; i < samples; i++) {
         res[m.nextIndex(r)]++;
      }

      for (int i = 0; i < res.length; i++) {
         System.out.println(res[i] + " \t" + 100.0 * res[i] / samples + " \t" + 100.0 * probs[i] / probsSum);
      }
   }

   private static BenchmarkResult[] doBenchmark(int size, long time, int iteration, double warmup, int max) {
      final Random r = new PdgfDefaultRandom();
      long[] probs = new long[size];

      for (int i = 0; i < probs.length; i++) {
         probs[i] = r.nextInt(max);
      }

      double probsSum = sum(probs);
      double[] dprobs = toDoubleArray(probs);
      normalizeInPlace(dprobs, probsSum);
      WeightedList.WeightedListChooserStrategy[] methods = new WeightedList.WeightedListChooserStrategy[]{
         size == 2 ? new WeightedList.CointTossMethod(probs) : null,
         new WeightedList.AliasMethod(dprobs, false),
         probsSum < 3.0E7 ? new WeightedList.ExpandMethod(probs, (long)probsSum) : null,
         new WeightedList.IterativeLongMethod(probs)
      };
      ArrayList<Benchmarker<Integer>> batch = new ArrayList<>();

      for (int i = 0; i < methods.length; i++) {
         final WeightedList.WeightedListChooserStrategy m = methods[i];
         if (m != null) {
            batch.add(new Benchmarker<Integer>(m.getClass().getSimpleName(), m.toString(), warmup) {
               WeightedList.WeightedListChooserStrategy method = m;
               Random rnd = r;

               public Integer calc(long i) {
                  return this.method.nextIndex(this.rnd);
               }
            });
         }
      }

      return BenchmarkExecutor.start(batch, time, iteration);
   }

   static {
      df.setDecimalSeparatorAlwaysShown(true);
      instances.put(WeightedList.ExpandMethod.class.getSimpleName(), expandMethod);
      instances.put(WeightedList.CointTossMethod.class.getSimpleName(), cointTossMethod);
      instances.put(WeightedList.AliasMethod.class.getSimpleName(), aliasMethod);
      instances.put(WeightedList.IterativeLongMethod.class.getSimpleName(), iterativeMethod);
   }

   public static final class AliasMethod implements WeightedList.WeightedListChooserStrategy {
      private final int[] alias;
      private final double[] probability;

      public AliasMethod(double[] probabilities, boolean copy) {
         if (probabilities == null) {
            throw new NullPointerException();
         } else if (probabilities.length == 0) {
            throw new IllegalArgumentException("Probability vector must be nonempty.");
         } else {
            if (copy) {
               probabilities = Arrays.copyOf(probabilities, probabilities.length);
            }

            this.probability = new double[probabilities.length];
            this.alias = new int[probabilities.length];
            double average = 1.0 / probabilities.length;
            Deque<Integer> small = new ArrayDeque<>();
            Deque<Integer> large = new ArrayDeque<>();
            double sum = 0.0;

            for (int i = 0; i < probabilities.length; i++) {
               double value = probabilities[i];
               sum += value;
               if (value >= average) {
                  large.add(i);
               } else {
                  small.add(i);
               }
            }

            if (!NumberUtils.compareDoubleWithPrecision(1.0, sum, 1.0E-6)) {
               throw new IllegalArgumentException("Probabilities are not normalized. Expected sum to be 1.0d. Was: " + sum);
            } else {
               while (!small.isEmpty() && !large.isEmpty()) {
                  int less = small.removeLast();
                  int more = large.removeLast();
                  this.probability[less] = probabilities[less] * probabilities.length;
                  this.alias[less] = more;
                  probabilities[more] = probabilities[more] + probabilities[less] - average;
                  if (probabilities[more] >= average) {
                     large.add(more);
                  } else {
                     small.add(more);
                  }
               }

               while (!small.isEmpty()) {
                  this.probability[small.removeLast()] = 1.0;
               }

               while (!large.isEmpty()) {
                  this.probability[large.removeLast()] = 1.0;
               }
            }
         }
      }

      public AliasMethod(List<Double> probabilities, boolean copy) {
         if (probabilities == null) {
            throw new NullPointerException();
         } else if (probabilities.size() == 0) {
            throw new IllegalArgumentException("Probability vector must be nonempty.");
         } else {
            this.probability = new double[probabilities.size()];
            this.alias = new int[probabilities.size()];
            double average = 1.0 / probabilities.size();
            if (copy) {
               probabilities = new ArrayList<>(probabilities);
            }

            Deque<Integer> small = new ArrayDeque<>();
            Deque<Integer> large = new ArrayDeque<>();
            double sum = 0.0;

            for (int i = 0; i < probabilities.size(); i++) {
               double value = probabilities.get(i);
               sum += value;
               if (value >= average) {
                  large.add(i);
               } else {
                  small.add(i);
               }
            }

            if (sum != 1.0) {
               throw new IllegalArgumentException("Probabilities are not normalized. Expected sum to be 1.0d. Was: " + sum);
            } else {
               while (!small.isEmpty() && !large.isEmpty()) {
                  int less = small.removeLast();
                  int more = large.removeLast();
                  this.probability[less] = probabilities.get(less) * probabilities.size();
                  this.alias[less] = more;
                  probabilities.set(more, probabilities.get(more) + probabilities.get(less) - average);
                  if (probabilities.get(more) >= average) {
                     large.add(more);
                  } else {
                     small.add(more);
                  }
               }

               while (!small.isEmpty()) {
                  this.probability[small.removeLast()] = 1.0;
               }

               while (!large.isEmpty()) {
                  this.probability[large.removeLast()] = 1.0;
               }
            }
         }
      }

      @Override
      public int nextIndex(Random random) {
         int column = random.nextInt(this.probability.length);
         boolean coinToss = random.nextDouble() < this.probability[column];
         return coinToss ? column : this.alias[column];
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + " elements:" + this.probability.length + " byteSize: " + this.getByteSize();
      }

      @Override
      public int getLength() {
         return this.probability.length;
      }

      public long getByteSize(long length) {
         return length * 32L / 8L + length * 64L / 8L;
      }

      @Override
      public long getByteSize() {
         return this.alias.length * 32 / 8 + this.probability.length * 64 / 8;
      }
   }

   public static final class BinarySearchMethod implements WeightedList.WeightedListChooserStrategy {
      private final long[] lookup;
      private final long sum;

      public BinarySearchMethod(long[] probabilities) {
         long sum = 0L;
         this.lookup = new long[probabilities.length];

         for (int i = 0; i < probabilities.length; i++) {
            sum += probabilities[i];
            this.lookup[i] = sum;
         }

         this.sum = sum;
      }

      public BinarySearchMethod(List<Long> probabilities) {
         long sum = 0L;
         this.lookup = new long[probabilities.size()];

         for (int i = 0; i < probabilities.size(); i++) {
            sum += probabilities.get(i);
            this.lookup[i] = sum;
         }

         this.sum = sum;
      }

      @Override
      public int nextIndex(Random random) {
         long choice = (long)(random.nextDouble() * this.sum);
         int low = 0;
         int high = this.lookup.length - 1;

         while (low <= high) {
            int mid = low + high >>> 1;
            int cmp = NumberUtils.compare(this.lookup[mid], choice);
            if (cmp < 0) {
               low = mid + 1;
            } else {
               if (cmp <= 0) {
                  return mid;
               }

               high = mid - 1;
            }
         }

         return low;
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + " elements:" + this.lookup.length + " byteSize: " + this.getByteSize();
      }

      @Override
      public int getLength() {
         return this.lookup.length;
      }

      @Override
      public long getByteSize() {
         return (this.lookup.length + 1) * 64 / 8;
      }
   }

   public static final class CointTossMethod implements WeightedList.WeightedListChooserStrategy {
      private double breakPoint;

      private void set(double p1, double p2) {
         this.breakPoint = p1 / (p1 + p2);
      }

      public CointTossMethod(double[] probabilities) {
         if (probabilities.length != 2) {
            throw new IllegalArgumentException();
         } else {
            this.set(probabilities[0], probabilities[1]);
         }
      }

      public CointTossMethod(long[] probabilities) {
         if (probabilities.length != 2) {
            throw new IllegalArgumentException();
         } else {
            this.set(probabilities[0], probabilities[1]);
         }
      }

      public CointTossMethod(List<? extends Number> probabilities) {
         if (probabilities.size() != 2) {
            throw new IllegalArgumentException();
         } else {
            this.set(probabilities.get(0).doubleValue(), probabilities.get(1).doubleValue());
         }
      }

      @Override
      public int nextIndex(Random random) {
         return random.nextDouble() < this.breakPoint ? 0 : 1;
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + " elements: 2 byteSize: " + this.getByteSize() + " breakPoiont:" + this.breakPoint;
      }

      @Override
      public int getLength() {
         return 2;
      }

      @Override
      public long getByteSize() {
         return 8L;
      }
   }

   public static final class ExpandMethod implements WeightedList.WeightedListChooserStrategy {
      private final int[] lookup;
      private final int lookupSize;
      private final int probabilityIndexesCount;

      public ExpandMethod(long[] probabilities, long sum) {
         if (sum >= 2147483647L) {
            throw new IllegalArgumentException();
         } else {
            this.lookup = new int[(int)sum];
            int pos = 0;

            for (int i = 0; i < probabilities.length; i++) {
               long value = probabilities[i];

               for (int j = 0; j < value; j++) {
                  this.lookup[pos++] = i;
               }
            }

            this.lookupSize = this.lookup.length;
            this.probabilityIndexesCount = probabilities.length;
         }
      }

      public ExpandMethod(List<Long> probabilities, long sum) {
         if (sum >= 2147483647L) {
            throw new IllegalArgumentException();
         } else {
            this.lookup = new int[(int)sum];
            int pos = 0;

            for (int i = 0; i < probabilities.size(); i++) {
               long value = probabilities.get(i);

               for (int j = 0; j < value; j++) {
                  this.lookup[pos++] = i;
               }
            }

            this.lookupSize = this.lookup.length;
            this.probabilityIndexesCount = probabilities.size();
         }
      }

      @Override
      public int nextIndex(Random random) {
         return this.lookup[random.nextInt(this.lookupSize)];
      }

      public static long estimateByteSize(long probsSum) {
         return probsSum * 32L / 8L;
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + " elements:" + this.probabilityIndexesCount + " byteSize: " + this.getByteSize();
      }

      @Override
      public int getLength() {
         return this.probabilityIndexesCount;
      }

      @Override
      public long getByteSize() {
         return estimateByteSize(this.lookup.length);
      }
   }

   public static final class IterativeDoubleMethod implements WeightedList.WeightedListChooserStrategy {
      private final double[] lookup;
      private final double sum;

      public IterativeDoubleMethod(double[] probabilities) {
         double sum = 0.0;
         double[] lookup = new double[probabilities.length];

         for (int i = 0; i < lookup.length; i++) {
            sum += probabilities[i];
            lookup[i] = sum;
         }

         if (!NumberUtils.compareDoubleWithPrecision(1.0, sum)) {
            double normalizer = 1.0 / sum;
            sum = 0.0;

            for (int i = 0; i < lookup.length; i++) {
               lookup[i] *= normalizer;
               sum += lookup[i];
            }

            if (!NumberUtils.compareDoubleWithPrecision(1.0, sum)) {
               throw new IllegalArgumentException("could not normalize array. sum: " + sum);
            }
         }

         this.lookup = lookup;
         this.sum = sum;
      }

      public IterativeDoubleMethod(List<? extends Number> probabilities) {
         double sum = 0.0;
         double[] lookup = new double[probabilities.size()];

         for (int i = 0; i < lookup.length; i++) {
            sum += probabilities.get(i).doubleValue();
            lookup[i] = sum;
         }

         if (!NumberUtils.compareDoubleWithPrecision(1.0, sum)) {
            double normalizer = 1.0 / sum;
            sum = 0.0;

            for (int i = 0; i < lookup.length; i++) {
               lookup[i] *= normalizer;
               sum += lookup[i];
            }

            if (!NumberUtils.compareDoubleWithPrecision(1.0, sum)) {
               throw new IllegalArgumentException("could not normalize array. sum: " + sum);
            }
         }

         this.lookup = lookup;
         this.sum = sum;
      }

      @Override
      public int nextIndex(Random random) {
         double choice = random.nextDouble();

         for (int i = 0; i < this.lookup.length; i++) {
            if (choice < this.lookup[i]) {
               return i;
            }
         }

         return -1;
      }

      @Override
      public String toString() {
         StringBuilder buf = new StringBuilder(" ");
         if (this.lookup.length < 11) {
            buf.append(Arrays.toString(this.lookup));
         } else {
            buf.append("{");

            for (int i = 0; i < 10; i++) {
               buf.append(this.lookup[i]).append(", ");
            }

            buf.append("...}");
         }

         return this.getClass().getSimpleName() + " elements:" + this.lookup.length + " byteSize: " + this.getByteSize() + buf;
      }

      @Override
      public int getLength() {
         return this.lookup.length;
      }

      @Override
      public long getByteSize() {
         return (this.lookup.length + 1) * 64 / 8;
      }
   }

   public static final class IterativeLongMethod implements WeightedList.WeightedListChooserStrategy {
      private final long[] lookup;
      private final long sum;

      public IterativeLongMethod(long[] probabilities) {
         long sum = 0L;
         this.lookup = new long[probabilities.length];

         for (int i = 0; i < probabilities.length; i++) {
            sum += probabilities[i];
            this.lookup[i] = sum;
         }

         this.sum = sum;
      }

      public IterativeLongMethod(List<? extends Number> probabilities) {
         long sum = 0L;
         this.lookup = new long[probabilities.size()];

         for (int i = 0; i < probabilities.size(); i++) {
            sum += probabilities.get(i).longValue();
            this.lookup[i] = sum;
         }

         this.sum = sum;
      }

      @Override
      public int nextIndex(Random random) {
         long choice = (long)(random.nextDouble() * this.sum);

         for (int i = 0; i < this.lookup.length; i++) {
            if (choice < this.lookup[i]) {
               return i;
            }
         }

         return -1;
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + " elements:" + this.lookup.length + " byteSize: " + this.getByteSize();
      }

      @Override
      public int getLength() {
         return this.lookup.length;
      }

      @Override
      public long getByteSize() {
         return (this.lookup.length + 1) * 64 / 8;
      }
   }

   public interface WeightedListChooserStrategy {
      int nextIndex(Random var1);

      long getByteSize();

      int getLength();
   }
}
