package pdgf.util.io.resources.file;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import pdgf.plugin.AbstractPDGFRandom;

public class MemoryMappedFile extends LineAccessFile {
   private final String[] lines;

   public MemoryMappedFile(File fileName) throws FileNotFoundException {
      super(fileName);
      this.lines = readFile(this.getFile());
   }

   public MemoryMappedFile(String name, InputStream is) throws FileNotFoundException {
      super(name, is);
      this.lines = readFile(is);
   }

   @Override
   public String getLine(long lineNo) {
      if (lineNo >= this.lines.length) {
         this.throwLineNumValidationError(lineNo);
      }

      return this.lines[(int)lineNo];
   }

   public void throwLineNumValidationError(long lineNo) {
      throw new IllegalArgumentException(
         "Line number '" + lineNo + "' exceeds available lines in file '" + this.getFileName() + "' Max: " + (this.getLineCount() - 1L)
      );
   }

   @Override
   public long getLineCount() {
      return this.lines.length;
   }

   private static String[] readFile(InputStream is) throws FileNotFoundException {
      ArrayList<String> buffer = new ArrayList<>();
      BufferedReader in = new BufferedReader(new InputStreamReader(is));
      String tmp = null;

      String[] e;
      try {
         while ((tmp = in.readLine()) != null) {
            buffer.add(tmp);
         }

         e = buffer.toArray(new String[1]);
      } catch (IOException var13) {
         throw new FileNotFoundException("Failed to read from file: " + var13.getMessage());
      } finally {
         try {
            if (in != null) {
               in.close();
            }
         } catch (IOException var12) {
         }
      }

      return e;
   }

   @Override
   public String nextRandomLine(AbstractPDGFRandom r) {
      return this.lines[r.nextInt(this.lines.length)];
   }
}
