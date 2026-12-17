package pdgf.common.io.resources;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashMap;
import java.util.List;

public class ClassPathHacker {
   private static final Class[] params = new Class[]{URL.class};
   private ClassPathHacker.DynamicURLClassLoader loader;
   private static final ClassPathHacker self_default = new ClassPathHacker();

   private ClassPathHacker() {
      this((URLClassLoader)ClassPathHacker.class.getClassLoader());
   }

   private ClassPathHacker(URLClassLoader loader) {
      this.loader = new ClassPathHacker.DynamicURLClassLoader(loader);
   }

   public static ClassPathHacker instance() {
      return self_default;
   }

   public static ClassPathHacker instance(URLClassLoader cl) {
      return new ClassPathHacker(cl);
   }

   public URLClassLoader getClassLoader() {
      return this.loader.getClassLoader();
   }

   public void add(String... files) throws MalformedURLException {
      URL[] urls = new URL[files.length];

      for (int i = 0; i < files.length; i++) {
         urls[i] = new File(files[i]).toURI().toURL();
      }

      this.add(urls);
   }

   public void addFiles(List<File> files) throws MalformedURLException {
      URL[] urls = new URL[files.size()];
      int i = 0;

      for (File file : files) {
         urls[i++] = file.toURI().toURL();
      }

      this.add(urls);
   }

   public void add(File... files) throws MalformedURLException {
      URL[] urls = new URL[files.length];

      for (int i = 0; i < files.length; i++) {
         urls[i] = files[i].toURI().toURL();
      }

      this.add(urls);
   }

   public void add(List<URL> resourceBaseLocations) {
      this.add(resourceBaseLocations.toArray(new URL[resourceBaseLocations.size()]));
   }

   public void add(URL... url) {
      HashMap<URL, URL> urlLookup = this.getUrlLookupMap();

      try {
         for (int i = 0; i < url.length; i++) {
            if (!urlLookup.containsKey(url[i])) {
               this.loader.addURL(url[i]);
            }
         }
      } catch (IllegalAccessException var4) {
         throw new RuntimeException("Failed to add URL to classpath via reflection", var4);
      } catch (IllegalArgumentException var5) {
         throw new RuntimeException("Failed to add URL to classpath via reflection", var5);
      } catch (InvocationTargetException var6) {
         throw new RuntimeException("Failed to add URL to classpath via reflection", var6);
      }
   }

   public HashMap<URL, URL> getUrlLookupMap(URLClassLoader loader) {
      URL[] existingurls = loader.getURLs();
      HashMap<URL, URL> urlLookup = new HashMap<>(existingurls.length);

      for (int i = 0; i < existingurls.length; i++) {
         urlLookup.put(existingurls[i], existingurls[i]);
      }

      return urlLookup;
   }

   public HashMap<URL, URL> getUrlLookupMap() {
      return this.getUrlLookupMap(this.loader.getClassLoader());
   }

   public static class DynamicURLClassLoader {
      private Method addClass;
      private URLClassLoader classLoader;

      public DynamicURLClassLoader(URLClassLoader classLoader) {
         this.classLoader = classLoader;

         try {
            this.addClass = URLClassLoader.class.getDeclaredMethod("addURL", ClassPathHacker.params);
            this.addClass.setAccessible(true);
         } catch (SecurityException var3) {
            var3.printStackTrace();
         } catch (NoSuchMethodException var4) {
            var4.printStackTrace();
         }
      }

      public URLClassLoader getClassLoader() {
         return this.classLoader;
      }

      public void addURL(URL url) throws IllegalAccessException, IllegalArgumentException, InvocationTargetException {
         this.addClass.invoke(this.classLoader, url);
      }
   }
}
