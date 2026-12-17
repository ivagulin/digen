package pdgf.util.xml;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileChannel.MapMode;
import java.nio.charset.Charset;
import java.util.Map;
import java.util.Map.Entry;
import pdgf.Controller;

public class TransformPropertyNodesToV3 {
   public static void main(String[] args) throws Exception {
      if (args != null && args.length >= 1) {
         Controller c = Controller.getInstance();
         c.executeCommand("l", args[0]);
         Map<String, Double> p = c.getProject().getXMLProperties();
         String src = readFile(args[0]);

         for (Entry<String, Double> entry : p.entrySet()) {
            String prop = entry.getKey();
            String replace = "${" + prop + "}";
            src = src.replace(prop, replace);
         }

         System.out.println(src);
      } else {
         System.out.println("Arguments are missing. Usage java " + TransformPropertyNodesToV3.class.getSimpleName() + " <srcFile> <prop1;prop2;...");
      }
   }

   private static String readFile(String path) throws IOException {
      FileInputStream stream = new FileInputStream(new File(path));

      String var4;
      try {
         FileChannel fc = stream.getChannel();
         MappedByteBuffer bb = fc.map(MapMode.READ_ONLY, 0L, fc.size());
         var4 = Charset.defaultCharset().decode(bb).toString();
      } finally {
         stream.close();
      }

      return var4;
   }
}
