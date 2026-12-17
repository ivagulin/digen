package pdgf.util.io.resources.file;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.InputStream;
import pdgf.plugin.AbstractPDGFRandom;

public abstract class LineAccessFile {
   private final InputStream file;
   private final String name;

   public LineAccessFile(File f) throws FileNotFoundException {
      checkFile(f);
      this.name = f.getName();
      this.file = new FileInputStream(f);
   }

   public LineAccessFile(String name, InputStream is) throws FileNotFoundException {
      this.file = is;
      this.name = name;
   }

   public InputStream getFile() {
      return this.file;
   }

   public String getFileName() {
      return this.name;
   }

   protected static boolean checkFile(File f) throws FileNotFoundException {
      if (!f.exists()) {
         throw new FileNotFoundException("File \"" + f.getAbsolutePath() + "\" does not exist");
      } else if (!f.isFile()) {
         throw new FileNotFoundException("File \"" + f.getAbsolutePath() + "\" is not a file");
      } else if (!f.canRead()) {
         throw new FileNotFoundException("File \"" + f.getAbsolutePath() + "\" no read permission");
      } else if (f.length() == 0L) {
         throw new FileNotFoundException("File \"" + f.getAbsolutePath() + "\" is empty");
      } else {
         return true;
      }
   }

   public abstract String getLine(long var1);

   public abstract long getLineCount();

   public abstract String nextRandomLine(AbstractPDGFRandom var1);
}
