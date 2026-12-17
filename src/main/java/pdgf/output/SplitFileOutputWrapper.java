package pdgf.output;

import java.nio.charset.Charset;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;

public class SplitFileOutputWrapper extends SplitOutputWrapper implements FileOutputIF {
   public SplitFileOutputWrapper() throws ConfigurationException {
   }

   @Override
   public long getWritenBytes() {
      long bytes = 0L;

      for (int i = 0; i < this.outputs.length; i++) {
         if (this.outputs[i] instanceof FileOutputIF) {
            bytes += ((FileOutputIF)this.outputs[i]).getWritenBytes();
         }
      }

      return bytes;
   }

   @Override
   public String getOutputDir() {
      for (int i = 0; i < this.outputs.length; i++) {
         if (this.outputs[i] instanceof FileOutputIF) {
            return ((FileOutputIF)this.outputs[i]).getOutputDir();
         }
      }

      return null;
   }

   @Override
   public String getCurrentlyActiveFile() {
      for (int i = 0; i < this.outputs.length; i++) {
         if (this.outputs[i] instanceof FileOutputIF) {
            return ((FileOutputIF)this.outputs[i]).getCurrentlyActiveFile();
         }
      }

      return null;
   }

   @Override
   public Charset getCharset() {
      for (int i = 0; i < this.outputs.length; i++) {
         if (this.outputs[i] instanceof FileOutputIF) {
            return ((FileOutputIF)this.outputs[i]).getCharset();
         }
      }

      return Constants.DEFAULT_CHARSET;
   }
}
