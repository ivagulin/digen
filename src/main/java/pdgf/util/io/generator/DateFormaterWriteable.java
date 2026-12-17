package pdgf.util.io.generator;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import pdgf.common.util.benchmarker.BenchmarkExecutor;
import pdgf.common.util.benchmarker.Benchmarker;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCacheAware;

public abstract class DateFormaterWriteable extends Number implements WriteableLong, Comparable<DateFormaterWriteable>, AppendableCacheAware {
   protected Date cacheDate = new Date();
   protected long value;
   protected String valueToString;

   public static DateFormaterWriteable getDateFormater(String formatString) {
      if (formatString == null) {
         formatString = Constants.DATETIME_FORMAT_DEFAULT;
      }

      return (DateFormaterWriteable)(Constants.USE_FAST_DATE_TO_STRING ? new FastDateFormater(formatString) : new SimpleDateFormater(formatString));
   }

   public static DateFormaterWriteable getDateFormater(DateFormat formatString) {
      return (DateFormaterWriteable)(formatString instanceof SimpleDateFormat
         ? getDateFormater(((SimpleDateFormat)formatString).toPattern())
         : new SimpleDateFormater(formatString));
   }

   public abstract String format(long var1);

   public DateFormaterWriteable setValue(long currentDate) {
      this.value = currentDate;
      this.valueToString = null;
      return this;
   }

   @Override
   public String toString() {
      if (this.valueToString == null) {
         this.valueToString = this.format(this.value);
      }

      return this.valueToString;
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

   public int compareTo(DateFormaterWriteable o) {
      return compare(this.value, o.value);
   }

   public static int compare(long x, long y) {
      return x < y ? -1 : (x == y ? 0 : 1);
   }

   @Override
   public Writeable clone() throws CloneNotSupportedException {
      return (Writeable)super.clone();
   }

   public static void main(String[] args) {
      ArrayList<Benchmarker<String>> batch = new ArrayList<>();
      batch.add(new Benchmarker<String>("java SimpleDateFormat", "", 0.3) {
         DateFormaterWriteable format = new SimpleDateFormater(Constants.DATETIME_FORMAT_DEFAULT);

         public String calc(long i) {
            this.format.setValue(i);
            return this.format.toString();
         }
      });
      batch.add(new Benchmarker<String>("apache fastDateFormat", "", 0.3) {
         DateFormaterWriteable format = new FastDateFormater(Constants.DATETIME_FORMAT_DEFAULT);

         public String calc(long i) {
            this.format.setValue(i);
            return this.format.toString();
         }
      });
      BenchmarkExecutor.printExampleValues(batch, System.currentTimeMillis(), 2645634634L, 4563463463456L, 1L, Long.MAX_VALUE);
      BenchmarkExecutor.start(batch, 3000L, 3);
   }
}
