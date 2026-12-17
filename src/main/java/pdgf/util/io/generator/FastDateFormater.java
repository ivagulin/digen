package pdgf.util.io.generator;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;
import org.apache.commons.lang3.time.FastDateFormat;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;

final class FastDateFormater extends DateFormaterWriteable {
   private FastDateFormat formater;
   private Calendar c;
   private StringBuffer buf;

   public static void main(String[] args) {
   }

   public FastDateFormater(String format) {
      this(format, Constants.DEFAULT_TIMEZONE, Constants.DEFAULT_LOCALE);
   }

   public FastDateFormater(String format, TimeZone defaultTimezone, Locale defaultLocale) {
      this.formater = FastDateFormat.getInstance(format, defaultTimezone, defaultLocale);
      this.c = new GregorianCalendar(defaultTimezone, defaultLocale);
      this.buf = new StringBuffer();
   }

   @Override
   public String format(long currentDate) {
      this.formatToBuffer(currentDate);
      return this.buf.toString();
   }

   private void formatToBuffer(long currentDate) {
      this.c.setTimeInMillis(currentDate);
      this.buf.setLength(0);
      this.formater.format(this.c, this.buf);
   }

   @Override
   public void toString(AppendableCache a) {
      if (this.valueToString != null) {
         a.append(this.valueToString);
      } else {
         this.formatToBuffer(this.value);
         a.append(this.buf);
      }
   }

   @Override
   public Writeable clone() throws CloneNotSupportedException {
      return super.clone();
   }
}
