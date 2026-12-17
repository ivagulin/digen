package pdgf.util.io.resources.file;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import pdgf.common.io.resources.ResourceManager;
import pdgf.util.Constants;

public class FileHandler {
   private static FileHandler instance = new FileHandler();
   private int fileSizeThreshold = Constants.MAX_CACHABLE_FILE_SIZE;
   private Map<String, LineAccessFile> files = new ConcurrentHashMap<>();

   private FileHandler() {
   }

   public static FileHandler instance() {
      return instance;
   }

   public LineAccessFile getLineAccessFile(String name) throws IOException {
      LineAccessFile laf = this.files.get(name);
      return laf == null ? this.addFile(name) : laf;
   }

   public String getLine(String file, int line) {
      LineAccessFile laf = this.files.get(file);
      return laf == null ? null : laf.getLine(line);
   }

   public long getLineCount(String filename) {
      LineAccessFile laf = this.files.get(filename);
      return laf == null ? -1L : laf.getLineCount();
   }

   private LineAccessFile addFile(String name) throws IOException {
      InputStream is = ResourceManager.instance().getResource(name);
      if (is == null) {
         throw new IOException("Resource '" + name + "' not found.");
      } else {
         LineAccessFile laf = new MemoryMappedFile(name, is);
         this.files.put(name, laf);
         return laf;
      }
   }

   private boolean checkFile(File f) throws IOException {
      if (!f.exists() || !f.isFile()) {
         throw new IOException("File " + f.getAbsolutePath() + " was not found or is not a file!");
      } else if (!f.canRead()) {
         throw new IOException("No read permission for file " + f.getAbsolutePath());
      } else {
         return true;
      }
   }
}
