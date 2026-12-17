package pdgf.util.io.generator;

import java.math.RoundingMode;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.FieldPosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.AppendableCacheAware;

public abstract class DoubleFormaterWriteable extends Number implements WriteableDouble, Comparable<DoubleFormaterWriteable>, AppendableCacheAware {
   private static final boolean DEBUG = false;
   private static long runningTimePerBenchmark = 3000L;
   private static int bechmarkIterations = 5;
   protected double value;
   protected String valueToString;

   private DoubleFormaterWriteable() {
   }

   public static void main(String[] args) {
      runBenchmark();
   }

   public static void runBenchmark() {
      BenchmarkExecutor.start(createBatch(), runningTimePerBenchmark, bechmarkIterations);
   }

   public static ArrayList<Benchmarker<String>> createBatch() {
      ArrayList<Benchmarker<String>> bench = new ArrayList<>();
      bench.add(new Benchmarker<String>(DoubleFormaterWriteable.DoubleFormaterLongCastIMPL.class.getSimpleName(), " format by Long.toString((long)d)", 0.3) {
         DoubleFormaterWriteable dfw = new DoubleFormaterWriteable.DoubleFormaterLongCastIMPL();

         public String calc(long i) {
            double d = i / 10000.0;
            return this.dfw.setValue(d).toString();
         }
      });
      bench.add(
         new Benchmarker<String>(
            DoubleFormaterWriteable.DoubleFormaterDefaultBufAndDontCareIMPL.class.getSimpleName(),
            "format with java.text.DecimalFormat and reuse StringBuffer and use DONT_CARE_FIELD_POSITION",
            0.3
         ) {
            DoubleFormaterWriteable dfw = new DoubleFormaterWriteable.DoubleFormaterDefaultBufAndDontCareIMPL(2, Constants.DEFAULT_ROUNDING_MODE);

            public String calc(long i) {
               double d = i / 10000.0;
               return this.dfw.setValue(d).toString();
            }
         }
      );
      bench.add(
         new Benchmarker<String>(
            DoubleFormaterWriteable.DoubleFormaterDefaultBufIMPL.class.getSimpleName(), "format with java.text.DecimalFormat and reuse StringBuffer", 0.3
         ) {
            DoubleFormaterWriteable dfw = new DoubleFormaterWriteable.DoubleFormaterDefaultBufIMPL(2);

            public String calc(long i) {
               double d = i / 10000.0;
               return this.dfw.setValue(d).toString();
            }
         }
      );
      bench.add(
         new Benchmarker<String>(
            DoubleFormaterWriteable.DoubleFormaterDefaultIMPL.class.getSimpleName(), "format with java.text.DecimalFormat and reuse nothing", 0.3
         ) {
            DoubleFormaterWriteable dfw = new DoubleFormaterWriteable.DoubleFormaterDefaultIMPL(2, Constants.DEFAULT_ROUNDING_MODE);

            public String calc(long i) {
               double d = i / 10000.0;
               return this.dfw.setValue(d).toString();
            }
         }
      );
      bench.add(
         new Benchmarker<String>(
            DoubleFormaterWriteable.DoubleFormaterFastIMPL.class.getSimpleName(), " use FastDoubleToString algorithm with reused StringBuilder", 0.3
         ) {
            DoubleFormaterWriteable dfw = new DoubleFormaterWriteable.DoubleFormaterFastIMPL(2);

            public String calc(long i) {
               double d = i / 10000.0;
               return this.dfw.setValue(d).toString();
            }
         }
      );
      return bench;
   }

   public static DoubleFormaterWriteable getDoubleFormater(int decimalPlaces) {
      return getDoubleFormater(decimalPlaces, Constants.DEFAULT_ROUNDING_MODE);
   }

   public static DoubleFormaterWriteable getDoubleFormater(int decimalPlaces, RoundingMode roundingMode) {
      if (decimalPlaces <= 0) {
         return new DoubleFormaterWriteable.DoubleFormaterLongCastIMPL();
      } else {
         return (DoubleFormaterWriteable)(Constants.USE_FAST_DOUBLE_TO_STRING
            ? new DoubleFormaterWriteable.DoubleFormaterFastIMPL(decimalPlaces)
            : new DoubleFormaterWriteable.DoubleFormaterDefaultIMPL(decimalPlaces, roundingMode));
      }
   }

   protected abstract String format(double var1);

   public DoubleFormaterWriteable setValue(double value) {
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
   public String toString() {
      String toReturn = this.valueToString;
      if (this.valueToString == null) {
         toReturn = this.format(this.value);
         return this.valueToString = toReturn;
      } else {
         return toReturn;
      }
   }

   @Override
   public boolean equals(Object obj) {
      return obj instanceof DoubleFormaterWriteable && Double.doubleToLongBits(((DoubleFormaterWriteable)obj).value) == Double.doubleToLongBits(this.value);
   }

   @Override
   public int hashCode() {
      long bits = Double.doubleToLongBits(this.value);
      return (int)(bits ^ bits >>> 32);
   }

   public int compareTo(DoubleFormaterWriteable o) {
      return Double.compare(this.value, o.value);
   }

   @Override
   public Writeable clone() throws CloneNotSupportedException {
      return (Writeable)super.clone();
   }

   private static class DoubleFormaterDefaultBufAndDontCareIMPL extends DoubleFormaterWriteable {
      private DecimalFormat decimalFormat;
      private StringBuffer sb = new StringBuffer();
      private static final FieldPosition DONT_CARE_FIELD_POSITON;

      public DoubleFormaterDefaultBufAndDontCareIMPL(int decimalPlaces, RoundingMode roundingMode) {
         StringBuilder sb = new StringBuilder();
         sb.append(0);
         sb.append('.');

         for (int i = 0; i < decimalPlaces; i++) {
            sb.append(0);
         }

         this.decimalFormat = new DecimalFormat(sb.toString(), new DecimalFormatSymbols(Constants.DEFAULT_LOCALE));
         this.decimalFormat.setRoundingMode(roundingMode);
      }

      @Override
      public String format(double value) {
         return this.decimalFormat.format(value);
      }

      public void formatToBuffer(double value) {
         this.sb.setLength(0);
         this.decimalFormat.format(value, this.sb, DONT_CARE_FIELD_POSITON);
      }

      @Override
      public void toString(AppendableCache a) {
         if (this.valueToString != null) {
            a.append(this.valueToString);
         } else {
            this.formatToBuffer(this.value);
            a.append(this.sb);
         }
      }

      static {
         final Object[] dump = new Object[1];
         DateFormat myFormat = new SimpleDateFormat() {
            @Override
            public StringBuffer format(Date date, StringBuffer toAppendTo, FieldPosition fieldPosition) {
               super.format(date, toAppendTo, fieldPosition);
               dump[0] = fieldPosition;
               return toAppendTo;
            }
         };
         myFormat.format(new Date());
         DONT_CARE_FIELD_POSITON = (FieldPosition)dump[0];
      }
   }

   private static class DoubleFormaterDefaultBufIMPL extends DoubleFormaterWriteable {
      private DecimalFormat decimalFormat;
      private StringBuffer sb = new StringBuffer();

      public DoubleFormaterDefaultBufIMPL(int decimalPlaces) {
         StringBuilder sb = new StringBuilder();
         sb.append(0);
         sb.append('.');

         for (int i = 0; i < decimalPlaces; i++) {
            sb.append(0);
         }

         this.decimalFormat = new DecimalFormat(sb.toString(), new DecimalFormatSymbols(Constants.DEFAULT_LOCALE));
         this.decimalFormat.setRoundingMode(RoundingMode.HALF_UP);
      }

      @Override
      public String format(double value) {
         return this.decimalFormat.format(value);
      }

      public void formatToBuffer(double value) {
         StringBuffer sb = this.sb;
         sb.setLength(0);
         this.decimalFormat.format(value, sb, new FieldPosition(0));
      }

      @Override
      public void toString(AppendableCache a) {
         if (this.valueToString != null) {
            a.append(this.valueToString);
         } else {
            this.formatToBuffer(this.value);
            a.append(this.sb);
         }
      }
   }

   private static class DoubleFormaterDefaultIMPL extends DoubleFormaterWriteable {
      private DecimalFormat decimalFormat;

      public DoubleFormaterDefaultIMPL(int decimalPlaces, RoundingMode roundingMode) {
         StringBuilder sb = new StringBuilder();
         sb.append(0);
         sb.append('.');

         for (int i = 0; i < decimalPlaces; i++) {
            sb.append(0);
         }

         this.decimalFormat = new DecimalFormat(sb.toString(), new DecimalFormatSymbols(Constants.DEFAULT_LOCALE));
         this.decimalFormat.setRoundingMode(roundingMode);
      }

      @Override
      public String format(double value) {
         return this.decimalFormat.format(value);
      }

      @Override
      public void toString(AppendableCache a) {
         if (this.valueToString != null) {
            a.append(this.valueToString);
         } else {
            a.append(this.format(this.value));
         }
      }
   }

   private static class DoubleFormaterFastIMPL extends DoubleFormaterWriteable implements AppendableCacheAware {
      private StringBuilder buf;
      private FastDoubleToString fdts;
      private int decimalPlaces;

      private DoubleFormaterFastIMPL(int decimalPlaces) {
         this.decimalPlaces = decimalPlaces;
         this.buf = new StringBuilder();
         this.fdts = new FastDoubleToString();
      }

      @Override
      protected String format(double d) {
         StringBuilder stringBuilder = this.buf;
         stringBuilder.setLength(0);
         FastDoubleToString.appendFormatted(stringBuilder, d, this.decimalPlaces, '.', ',', Integer.MAX_VALUE, '-', '\uffff');
         return stringBuilder.toString();
      }

      @Override
      public void toString(AppendableCache a) {
         if (this.valueToString != null) {
            a.append(this.valueToString);
         } else {
            FastDoubleToString.appendFormatted(a, this.value, this.decimalPlaces, '.', ',', Integer.MAX_VALUE, '-', '\uffff');
         }
      }
   }

   private static class DoubleFormaterLongCastIMPL extends DoubleFormaterWriteable {
      private DoubleFormaterLongCastIMPL() {
      }

      @Override
      protected String format(double d) {
         return Long.toString((long)d);
      }

      @Override
      public void toString(AppendableCache a) {
         if (this.valueToString != null) {
            a.append(this.valueToString);
         } else {
            a.append((long)this.value);
         }
      }
   }

   private static class DoubleFormaterTesterIMPL extends DoubleFormaterWriteable {
      private DoubleFormaterWriteable def;
      private DoubleFormaterWriteable fast;

      private DoubleFormaterTesterIMPL(int decimalPlaces) {
         this.def = new DoubleFormaterWriteable.DoubleFormaterDefaultBufAndDontCareIMPL(decimalPlaces, Constants.DEFAULT_ROUNDING_MODE);
         this.fast = new DoubleFormaterWriteable.DoubleFormaterFastIMPL(decimalPlaces);
      }

      @Override
      protected String format(double d) {
         String result_def = this.def.format(d);
         String result_fast = this.fast.format(d);
         if (!result_def.equals(result_fast)) {
            System.out.println("format result dif! default: " + result_def + " fast: " + result_fast + " original: " + d);
         }

         return result_def;
      }

      @Override
      public void toString(AppendableCache a) {
         if (this.valueToString != null) {
            a.append(this.valueToString);
         } else {
            a.append(this.format(this.value));
         }
      }
   }
}
