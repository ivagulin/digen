package pdgf.util.text;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import pdgf.util.Constants;
import pdgf.util.io.FastDoubleToString;

public abstract class DoubleFormater {
   private static final boolean DEBUG = false;

   private DoubleFormater() {
   }

   public abstract String format(double var1);

   public static DoubleFormater getDoubleFormater_(int decimalPlaces) {
      if (decimalPlaces <= 0) {
         return new DoubleFormater.DoubleFormaterLongCastIMPL();
      } else {
         return (DoubleFormater)(Constants.USE_FAST_DOUBLE_TO_STRING
            ? new DoubleFormater.DoubleFormaterFastIMPL(decimalPlaces)
            : new DoubleFormater.DoubleFormaterDefaultIMPL(decimalPlaces));
      }
   }

   private static class DoubleFormaterDefaultIMPL extends DoubleFormater {
      private DecimalFormat decimalFormat;

      public DoubleFormaterDefaultIMPL(int decimalPlaces) {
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
      public String format(double d) {
         return this.decimalFormat.format(d);
      }
   }

   private static class DoubleFormaterFastIMPL extends DoubleFormater {
      private StringBuilder buf;
      private FastDoubleToString fdts;
      private int decimalPlaces;

      private DoubleFormaterFastIMPL(int decimalPlaces) {
         this.decimalPlaces = decimalPlaces;
         this.buf = new StringBuilder();
         this.fdts = new FastDoubleToString();
      }

      @Override
      public String format(double d) {
         StringBuilder stringBuilder = this.buf;
         stringBuilder.setLength(0);
         this.fdts.appendFormatted(stringBuilder, d, this.decimalPlaces, '.', ',', Integer.MAX_VALUE, '-', '\uffff');
         return stringBuilder.toString();
      }
   }

   private static class DoubleFormaterLongCastIMPL extends DoubleFormater {
      private DoubleFormaterLongCastIMPL() {
      }

      @Override
      public String format(double d) {
         return Long.toString((long)d);
      }
   }

   private static class DoubleFormaterTesterIMPL extends DoubleFormater {
      private DoubleFormater def;
      private DoubleFormater fast;

      private DoubleFormaterTesterIMPL(int decimalPlaces) {
         this.def = new DoubleFormater.DoubleFormaterDefaultIMPL(decimalPlaces);
         this.fast = new DoubleFormater.DoubleFormaterFastIMPL(decimalPlaces);
      }

      @Override
      public String format(double d) {
         String result_def = this.def.format(d);
         String result_fast = this.fast.format(d);
         if (!result_def.equals(result_fast)) {
            System.out.println("format result dif! default: " + result_def + " fast: " + result_fast + " original: " + d);
         }

         return result_def;
      }
   }
}
