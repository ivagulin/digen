package pdgf.util.text;

public final class MyTimeFormat {
   private String format;

   public MyTimeFormat(String format) {
      this.format = format;
   }

   public String format(long timeInMilliseconds) {
      int milliseconds = (int)(timeInMilliseconds % 1000L);
      timeInMilliseconds /= 1000L;
      byte seconds = (byte)(timeInMilliseconds % 60L);
      timeInMilliseconds /= 60L;
      byte minutes = (byte)(timeInMilliseconds % 60L);
      timeInMilliseconds /= 60L;
      int hours = (int)timeInMilliseconds;
      String h = hours < 10 ? "0" + hours : "" + hours;
      String m = minutes < 10 ? "0" + minutes : "" + minutes;
      String s = seconds < 10 ? "0" + seconds : "" + seconds;
      String ms;
      if (milliseconds < 10) {
         ms = "00" + milliseconds;
      } else if (milliseconds < 100) {
         ms = "0" + milliseconds;
      } else {
         ms = "" + milliseconds;
      }

      return this.format.replace("hh", h).replace("mm", m).replace("ss", s).replace("SSS", ms);
   }
}
