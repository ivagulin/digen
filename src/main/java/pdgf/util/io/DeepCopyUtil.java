package pdgf.util.io;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import pdgf.common.io.FastByteArrayOutputStream;

public class DeepCopyUtil {
   public static Object copy(Object orig) {
      Object obj = null;

      try {
         FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
         ObjectOutputStream out = new ObjectOutputStream(fbos);
         out.writeObject(orig);
         out.flush();
         out.close();
         ObjectInputStream in = new ObjectInputStream(fbos.getInputStream());
         obj = in.readObject();
      } catch (IOException var5) {
         var5.printStackTrace();
      } catch (ClassNotFoundException var6) {
         var6.printStackTrace();
      }

      return obj;
   }
}
