package pdgf.output;

import java.nio.charset.Charset;

public interface FileOutputIF {
   long getWritenBytes();

   String getOutputDir();

   String getCurrentlyActiveFile();

   Charset getCharset();
}
