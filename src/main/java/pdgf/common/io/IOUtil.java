package pdgf.common.io;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import javax.xml.bind.DatatypeConverter;

public class IOUtil {
   private static final int DEFAULT_BUFFER_SIZE = 4096;

   public static boolean isJARPackaged(Class c) {
      URL path = c.getResource(c.getSimpleName() + ".class");
      return path.toString().startsWith("jar:");
   }

   public static String toString(Reader input) throws IOException {
      StringWriter sw = new StringWriter();
      copy(input, sw);
      return sw.toString();
   }

   public static String toString(InputStream f) throws IOException {
      return toString(f, null);
   }

   public static String toString(URL f) throws IOException {
      return toString(f.openStream());
   }

   public static String toString(InputStream input, String encoding) throws IOException {
      StringWriter sw = new StringWriter();
      copy(input, sw, encoding);
      return sw.toString();
   }

   public static String toString(File f) throws IOException {
      return toString(f, null);
   }

   public static String toString(File f, String encoding) throws IOException {
      InputStream in = null;

      String var3;
      try {
         in = new FileInputStream(f);
         var3 = toString(in, null);
      } finally {
         closeQuietly(in);
      }

      return var3;
   }

   public static void copy(InputStream input, Writer output, String encoding) throws IOException {
      if (encoding == null) {
         copy(input, output);
      } else {
         InputStreamReader in = new InputStreamReader(input, encoding);
         copy(in, output);
      }
   }

   public static void copy(InputStream input, Writer output) throws IOException {
      InputStreamReader in = new InputStreamReader(input);
      copy(in, output);
   }

   public static int copy(Reader input, Writer output) throws IOException {
      char[] buffer = new char[4096];
      int count = 0;
      int n = 0;

      while (-1 != (n = input.read(buffer))) {
         output.write(buffer, 0, n);
         count += n;
      }

      return count;
   }

   public static void closeQuietly(Reader input) {
      try {
         if (input != null) {
            input.close();
         }
      } catch (IOException var2) {
      }
   }

   public static void closeQuietly(InputStreamReader input) {
      try {
         if (input != null) {
            input.close();
         }
      } catch (IOException var2) {
      }
   }

   public static void closeQuietly(InputStream input) {
      try {
         if (input != null) {
            input.close();
         }
      } catch (IOException var2) {
      }
   }

   public static URL getExecutionRoot(Class clazz) {
      return clazz.getResource(".");
   }

   public static URL toURL(File f) throws MalformedURLException {
      return f.toURI().toURL();
   }

   public static URL toURL(String filePath) throws MalformedURLException {
      return new File(filePath).toURI().toURL();
   }

   public static File urlToFile(URL url) {
      if (url == null) {
         return null;
      } else {
         URI uri = urlToURI(url);

         try {
            return new File(uri);
         } catch (Exception var4) {
            throw new IllegalArgumentException("broken URL: " + url + "\nOriginal Exception: " + var4.getMessage(), var4);
         }
      }
   }

   public static URI urlToURI(URL url) {
      URI uri = null;

      try {
         uri = url.toURI();
      } catch (URISyntaxException var5) {
         try {
            uri = new URI(url.getProtocol(), url.getUserInfo(), url.getHost(), url.getPort(), url.getPath(), url.getQuery(), url.getRef());
         } catch (URISyntaxException var4) {
            throw new IllegalArgumentException("broken URL: " + url + "\nOriginal Exception: " + var5.getMessage(), var5);
         }
      }

      return uri;
   }

   public static byte[] toByteArray(InputStream is) throws IOException {
      ByteArrayOutputStream buffer = new ByteArrayOutputStream();
      byte[] data = new byte[16384];

      int nRead;
      while ((nRead = is.read(data, 0, data.length)) != -1) {
         buffer.write(data, 0, nRead);
      }

      buffer.flush();
      return buffer.toByteArray();
   }

   public static byte[] toByteArray(File is) throws IOException {
      FileInputStream fileInputStream = new FileInputStream(is);
      byte[] data = new byte[(int)is.length()];
      fileInputStream.read(data);
      fileInputStream.close();
      return data;
   }

   public static File newFile(File logFolder, String fileName) throws IOException {
      return newFile(new File(logFolder, fileName));
   }

   public static File newFile(String finalPath) throws IOException {
      return newFile(new File(finalPath));
   }

   public static File newFile(File f) throws IOException {
      try {
         makeDirs(f);
         f.createNewFile();
      } catch (IOException var2) {
         throw new IOException(var2.getMessage() + "Cant create file:" + f.getAbsolutePath());
      }

      if (!f.canWrite()) {
         throw new IOException("No write permission for File: " + f.getAbsolutePath());
      } else {
         return f;
      }
   }

   private static void makeDirs(File f) {
      File parent = f.getAbsoluteFile().getParentFile();
      if (parent != null) {
         parent.mkdirs();
      }
   }

   public static String toBase64(byte[] in) {
      return DatatypeConverter.printBase64Binary(in);
   }

   public static byte[] fromBase64(String in) {
      return DatatypeConverter.parseBase64Binary(in);
   }
}
