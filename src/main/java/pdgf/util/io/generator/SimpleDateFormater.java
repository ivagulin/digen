package pdgf.util.io.generator;

import java.text.DateFormat;
import java.text.FieldPosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import pdgf.util.caching.AppendableCache;

final class SimpleDateFormater extends DateFormaterWriteable {
   private DateFormat formater;
   private StringBuffer sb;
   private static final FieldPosition DONT_CARE_FIELD_POSITON;

   public static void main(String[] args) {
   }

   public SimpleDateFormater(String format) {
      this(new SimpleDateFormat(format));
      this.sb = new StringBuffer(format.length());
   }

   public SimpleDateFormater(DateFormat f) {
      this.formater = f;
      this.sb = new StringBuffer();
   }

   @Override
   public String format(long currentDate) {
      this.cacheDate.setTime(currentDate);
      return this.formater.format(this.cacheDate);
   }

   public void formatToBuffer(long currentDate) {
      StringBuffer sb = this.sb;
      sb.setLength(0);
      this.cacheDate.setTime(currentDate);
      this.formater.format(this.cacheDate, sb, DONT_CARE_FIELD_POSITON);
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

   @Override
   public Writeable clone() throws CloneNotSupportedException {
      return super.clone();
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
