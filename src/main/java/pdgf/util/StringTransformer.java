package pdgf.util;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.util.ArrayList;

public class StringTransformer {
   public static final String STRING_START = "static final String ";
   public static final String STRING_END = ";";
   public static StringBuilder buf = new StringBuilder();

   public static String readerToString(Reader reader) throws IOException {
      StringBuilder sb = new StringBuilder();
      char[] buffer = new char[16384];

      int len;
      while ((len = reader.read(buffer)) > 0) {
         sb.append(buffer, 0, len);
      }

      reader.close();
      return sb.toString();
   }

   public static void main(String[] args) throws Exception {
      URL u = StringTransformer.class.getResource("testString.txt");
      String file = readerToString(new InputStreamReader(u.openStream()));
      int file_pos = 0;
      int foundstring = 0;
      int stringStart = 0;

      while ((stringStart = file.indexOf("static final String ", file_pos)) >= 0) {
         if (stringStart > file_pos) {
            int end = stringStart + "static final String ".length();
            append(file.substring(file_pos, end));
            file_pos = end;
            int stringEnd = file.indexOf(";", end);
            int firstConcat = file.indexOf("+", end);
            if (firstConcat <= stringEnd) {
               stringStart = file.indexOf("=", stringStart);
               if (stringStart > stringEnd || stringStart < 0) {
                  throw new Exception("String found, but lacks the '=' sign");
               }

               append(file.substring(end - 1, stringStart + 1));
               file_pos = stringStart + 2;
               String concatenatedString = file.substring(file_pos, stringEnd);
               String formatString = concatenationToFormatString(concatenatedString);
               append(formatString);
               append(";");
               file_pos = stringEnd + 1;
            }
         }
      }

      if (file_pos < file.length()) {
         append(file.substring(file_pos, file.length()));
         file_pos = file.length();
      }

      System.out.println("\n\nFINAL RESULT\n====================\n" + buf.toString());
   }

   private static String concatenationToFormatString(String in) throws Exception {
      System.out.println("===================================\nPROCESSING: " + in);
      ArrayList<String> formatArgs = new ArrayList<>();
      StringBuilder sb = new StringBuilder();
      sb.append("String.format(\"");
      int tickStart = in.indexOf("\"", 0) + 1;
      int concatStart = in.indexOf("+", 0) + 1;
      StringTransformer.Mode mode = null;
      int pos;
      if (tickStart < concatStart) {
         mode = StringTransformer.Mode.IN_STRING;
         pos = tickStart;
      } else {
         mode = StringTransformer.Mode.IN_CONCAT;
         pos = 0;
      }

      while (pos < in.length() && mode != StringTransformer.Mode.FINISHED) {
         System.out.println("--------------------\nTOKEN: " + mode + " pos: " + pos);
         switch (mode) {
            case IN_CONCAT:
               int concEnd = in.indexOf("+", pos);
               if (concEnd < 0) {
                  concEnd = in.length();
               }

               String formatParam = in.substring(pos, concEnd);
               formatArgs.add(formatParam);
               sb.append("%s");
               int nextStringStart = in.indexOf("\"", concEnd + 1);
               System.out.println("Found format arg start: " + pos + " end: " + concEnd + " next:" + nextStringStart + " arg: " + formatParam);
               if (nextStringStart >= 0) {
                  pos = nextStringStart + 1;
                  mode = StringTransformer.Mode.IN_STRING;
               } else {
                  mode = StringTransformer.Mode.FINISHED;
               }
               break;
            case IN_STRING:
               int stringEnd = findStringEnd(in, pos);
               if (stringEnd < 0) {
                  stringEnd = in.length();
               }

               String plainString = in.substring(pos, stringEnd);
               sb.append(plainString);
               int nextConcatStart = in.indexOf("+", stringEnd + 1);
               System.out.println("Found String:  start: " + pos + " end: " + stringEnd + " next:" + nextConcatStart + " string: " + plainString);
               if (nextConcatStart >= 0) {
                  pos = nextConcatStart + 1;
                  mode = StringTransformer.Mode.IN_CONCAT;
               } else {
                  mode = StringTransformer.Mode.FINISHED;
               }
            case FINISHED:
         }
      }

      sb.append("\"");

      for (String string : formatArgs) {
         sb.append(',').append(string);
      }

      sb.append(")");
      return sb.toString();
   }

   private static int findStringEnd(String split, int start) throws Exception {
      System.out.println("findStringEnd: start: " + start + " split:\n" + split + "\n" + padd(start) + "^");
      int pos = start;

      do {
         pos = split.indexOf("\"", pos + 1);
         System.out.println("pos:" + pos + " pos-1:" + split.charAt(pos - 1));
      } while (split.charAt(pos - 1) == '\\');

      return pos;
   }

   private static String padd(int start) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < start; i++) {
         sb.append(' ');
      }

      return sb.toString();
   }

   static void append(String s) {
      System.out.println("APPEND: " + s);
      buf.append(s);
   }

   static enum Mode {
      IN_STRING,
      IN_CONCAT,
      FINISHED;
   }
}
