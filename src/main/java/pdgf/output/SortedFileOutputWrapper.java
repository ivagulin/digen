package pdgf.output;

import java.nio.charset.Charset;
import pdgf.core.exceptions.ConfigurationException;

public class SortedFileOutputWrapper extends SortedOutputWrapper implements FileOutputIF {
   public SortedFileOutputWrapper() throws ConfigurationException {
   }

   @Override
   public long getWritenBytes() {
      return ((FileOutputIF)this.childOutput).getWritenBytes();
   }

   @Override
   public String getOutputDir() {
      return ((FileOutputIF)this.childOutput).getOutputDir();
   }

   @Override
   public String getCurrentlyActiveFile() {
      return ((FileOutputIF)this.childOutput).getCurrentlyActiveFile();
   }

   @Override
   public Charset getCharset() {
      return ((FileOutputIF)this.childOutput).getCharset();
   }
}
