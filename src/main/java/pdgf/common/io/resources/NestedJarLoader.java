package pdgf.common.io.resources;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.JarURLConnection;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.CodeSource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import pdgf.common.PDGFProperties;

public class NestedJarLoader {
   private static final boolean TRACE = PDGFProperties.getSystemProperty(NestedJarLoader.class.getSimpleName() + "_TRACE", false);
   private static final boolean DEBUG = PDGFProperties.getSystemProperty(NestedJarLoader.class.getSimpleName() + "_DEBUG", false);

   public static void load(NestedJarLoader.MightyClassLoader loader) throws IOException {
      Class caller = CallerClassFinder.getCallerClass(1);
      URL callerURL = NestedJarLoader.class.getClassLoader().getResource(caller.getName().replace('.', '/') + ".class");
      load(callerURL, loader);
   }

   public static void load(URL callerURL, NestedJarLoader.MightyClassLoader loader) throws IOException {
      URL jarURL = ResourceManager.getJarURLFromResource(callerURL);
      if (TRACE) {
         System.out.println(NestedJarLoader.class.getName() + "\n\tsource: " + callerURL + "\n\tJar: " + jarURL);
      }

      if (jarURL != null) {
         JarFile jar = null;

         try {
            JarURLConnection jarConnection = (JarURLConnection)callerURL.openConnection();
            jar = jarConnection.getJarFile();
         } catch (IOException var6) {
            var6.printStackTrace();
         }

         ArrayDeque<InputStream> jarStreams = new ArrayDeque<>(bootstrapFindJarsInRootJar(jar));

         while (!jarStreams.isEmpty()) {
            ZipInputStream curJar = new ZipInputStream(jarStreams.removeFirst());
            processZipStream(loader, curJar);
         }
      }
   }

   public static void processZipStream(NestedJarLoader.MightyClassLoader loader, ZipInputStream curJar) throws IOException {
      ZipEntry e;
      while ((e = curJar.getNextEntry()) != null) {
         if (TRACE) {
            System.out.println("current entry: " + e.getName());
         }

         String entryName = e.getName().toLowerCase();
         if (entryName.endsWith(".jar")) {
            if (TRACE) {
               System.out.println("found nested jar: " + entryName);
            }

            processZipStream(loader, new ZipInputStream(curJar));
         } else if (entryName.endsWith(".class")) {
            byte[] classBytes = getBytesFromStream(curJar);
            Class<?> clazz = loader.defineClass(classBytes);
            if (TRACE) {
               System.out.println("#defined class: " + clazz + " cl of class: " + clazz.getClassLoader().getClass().getName());
               System.out.print("creating instance: ");
            }

            if (DEBUG) {
               try {
                  Object o = clazz.newInstance();
               } catch (InstantiationException var13) {
                  var13.printStackTrace();
               } catch (IllegalAccessException var14) {
                  var14.printStackTrace();
               }

               if (TRACE) {
                  System.out.print("\nClass.forName(\"" + clazz.getName() + "\"): ");
               }

               Class clazz2 = null;

               try {
                  clazz2 = Class.forName(clazz.getName());
               } catch (ClassNotFoundException var12) {
               }

               if (TRACE) {
                  System.out.println(clazz2 == null ? "-not found-" : "FOUND");
                  System.out.print("ClassLoader.loadClass(\"" + clazz.getName() + "\"): ");
               }

               Class clazz3 = null;

               try {
                  clazz3 = loader.loadClass(clazz.getName());
               } catch (ClassNotFoundException var11) {
               }

               if (TRACE) {
                  System.out.println(clazz3 == null ? "-not found-" : "FOUND  cl of class: " + clazz3.getClassLoader().getClass().getName());
                  System.out.print("ClassLoader.findClass(\"" + clazz.getName() + "\") ");
               }

               Class clazz4 = null;

               try {
                  clazz4 = loader.findClass(clazz.getName());
               } catch (ClassNotFoundException var10) {
               }

               if (TRACE) {
                  System.out.println(clazz4 == null ? "-not found-" : "FOUND  cl of class: " + clazz4.getClassLoader().getClass().getName());
               }
            }
         }
      }
   }

   private static byte[] getBytesFromStream(ZipInputStream is) throws IOException {
      ByteArrayOutputStream buffer = new ByteArrayOutputStream();
      byte[] data = new byte[16384];

      int nRead;
      while ((nRead = is.read(data, 0, data.length)) != -1) {
         buffer.write(data, 0, nRead);
      }

      buffer.flush();
      return buffer.toByteArray();
   }

   private static List<InputStream> bootstrapFindJarsInRootJar(JarFile jar) throws IOException {
      ArrayList<InputStream> jarStreams = new ArrayList<>();
      Enumeration<JarEntry> entries = jar.entries();

      while (entries.hasMoreElements()) {
         JarEntry e = entries.nextElement();
         if (e.getName().toLowerCase().endsWith(".jar")) {
            if (TRACE) {
               System.out.println("found nested jar: " + e.getName());
            }

            jarStreams.add(jar.getInputStream(e));
         }
      }

      return jarStreams;
   }

   public interface MightyClassLoader {
      Class<?> loadClass(String var1) throws ClassNotFoundException;

      Class findClass(String var1) throws ClassNotFoundException;

      Class findLoadedClass1(String var1) throws ClassNotFoundException;

      Class<?> defineClass(byte[] var1) throws ClassFormatError;
   }

   public static class NestedJarClassLoader extends ClassLoader implements NestedJarLoader.MightyClassLoader {
      HashMap<String, Class> classes = new HashMap<>();

      @Override
      public Class<?> findLoadedClass1(String name) throws ClassNotFoundException {
         return this.findLoadedClass(name);
      }

      @Override
      public Class findClass(String className) throws ClassNotFoundException {
         Class result = null;
         result = this.classes.get(className);
         if (result != null) {
            return result;
         } else {
            try {
               return this.findSystemClass(className);
            } catch (Exception var4) {
               return super.findClass(className);
            }
         }
      }

      @Override
      public Class<?> defineClass(byte[] b) throws ClassFormatError {
         Class<?> clazz = this.defineClass(null, b, 0, b.length);
         this.classes.put(clazz.getName(), clazz);
         return clazz;
      }
   }

   public static class ReflectiveJarClassLoader implements NestedJarLoader.MightyClassLoader {
      URLClassLoader sub;
      private Method loadClass;
      private Method findClass;
      private Method defineClass;

      public ReflectiveJarClassLoader(ClassLoader cl) {
         this.sub = (URLClassLoader)cl;

         try {
            this.defineClass = URLClassLoader.class
               .getSuperclass()
               .getDeclaredMethod("defineClass", String.class, byte[].class, int.class, int.class, CodeSource.class);
            this.defineClass.setAccessible(true);
            this.loadClass = URLClassLoader.class.getMethod("loadClass", String.class);
            this.loadClass.setAccessible(true);
            this.findClass = URLClassLoader.class.getDeclaredMethod("findClass", String.class);
            this.findClass.setAccessible(true);
         } catch (NoSuchMethodException var3) {
            var3.printStackTrace();
         } catch (SecurityException var4) {
            var4.printStackTrace();
         }
      }

      @Override
      public Class<?> loadClass(String name) throws ClassNotFoundException {
         return this.sub.loadClass(name);
      }

      @Override
      public Class findClass(String className) throws ClassNotFoundException {
         try {
            return (Class)this.findClass.invoke(this.sub, className);
         } catch (IllegalAccessException var3) {
            var3.printStackTrace();
         } catch (IllegalArgumentException var4) {
            var4.printStackTrace();
         } catch (InvocationTargetException var5) {
            var5.printStackTrace();
         }

         return null;
      }

      @Override
      public Class<?> defineClass(byte[] b) throws ClassFormatError {
         try {
            return (Class<?>)this.defineClass.invoke(this.sub, null, b, 0, b.length, null);
         } catch (IllegalAccessException var3) {
            var3.printStackTrace();
         } catch (IllegalArgumentException var4) {
            var4.printStackTrace();
         } catch (InvocationTargetException var5) {
            var5.printStackTrace();
         }

         return null;
      }

      @Override
      public Class findLoadedClass1(String className) throws ClassNotFoundException {
         return null;
      }
   }
}
