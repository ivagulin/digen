package pdgf.common.io.resources;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.net.JarURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLDecoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;
import pdgf.common.PDGFProperties;
import pdgf.common.io.IOUtil;
import pdgf.util.Constants;

public class ResourceManager {
   private boolean DEBUG_TRACE = PDGFProperties.getSystemProperty(ResourceManager.class.getSimpleName() + "_trace", false);
   private static final HashMap<Class, ResourceManager> selfInstances = new HashMap<>();
   private static final HashMap<String, Object> sharedNamedResources = new HashMap<>();
   private static final ReentrantLock instanceLock = new ReentrantLock();
   private ClassLoader cl;
   private ClassFinder finder;
   private ClassPathHacker cph;
   private String root;
   private Class owner;
   private boolean ioExceptionOnResourceNotFound = false;
   private Object finderLock = new Object();

   private ResourceManager(Class c, URLClassLoader cl) {
      this.owner = c;
      this.cl = cl;
      this.cph = ClassPathHacker.instance(cl);
      this.root = getExecutionRootFolder(c);
   }

   public String getRoot() {
      return this.root;
   }

   public ResourceManager setDebugTrace(boolean doTrace) {
      this.DEBUG_TRACE = doTrace;
      return this;
   }

   public Object getContextInstance(String name) {
      return sharedNamedResources.get(name);
   }

   public ResourceManager addContextInstance(String name, Object o) {
      if (!sharedNamedResources.containsKey(name)) {
         sharedNamedResources.put(name, o);
      }

      return this;
   }

   public Object setContextInstance(String name, Object o) {
      return sharedNamedResources.put(name, o);
   }

   public static ResourceManager instance() {
      return instance(ResourceManager.class, (URLClassLoader)ResourceManager.class.getClassLoader());
   }

   public static ResourceManager instance(Class c) {
      return instance(c, (URLClassLoader)c.getClassLoader());
   }

   public static ResourceManager instance(Class c, URLClassLoader cl) {
      instanceLock.lock();

      ResourceManager instance;
      try {
         instance = selfInstances.get(c);
         if (instance == null) {
            instance = new ResourceManager(c, cl);
            selfInstances.put(c, instance);
         }
      } finally {
         instanceLock.unlock();
      }

      return instance;
   }

   public ResourceManager addClasspathLocations(File... resourceBaseLocations) {
      URL[] urls = new URL[resourceBaseLocations.length];
      int i = 0;

      for (File location : resourceBaseLocations) {
         if (this.DEBUG_TRACE) {
            System.out.println(ResourceManager.class.getSimpleName() + ": addLocations: " + location);
         }

         try {
            urls[i++] = IOUtil.toURL(location);
         } catch (MalformedURLException var9) {
            System.out.println(ResourceManager.class.getSimpleName() + ".addClassPathLocations() ERROR: " + var9.getMessage() + "\n for Location: " + location);
         }
      }

      this.cph.add(urls);
      return this;
   }

   public ResourceManager addClasspathLocations(List<File> resourceBaseLocations) {
      URL[] urls = new URL[resourceBaseLocations.size()];
      int i = 0;

      for (File location : resourceBaseLocations) {
         if (this.DEBUG_TRACE) {
            System.out.println(ResourceManager.class.getSimpleName() + ": addLocations: " + location);
         }

         try {
            urls[i++] = IOUtil.toURL(location);
         } catch (MalformedURLException var7) {
            System.out.println(ResourceManager.class.getSimpleName() + ".addClassPathLocations() ERROR: " + var7.getMessage() + "\n for Location: " + location);
         }
      }

      this.cph.add(urls);
      return this;
   }

   public ResourceManager addClasspathLocations(URL... resourceBaseLocations) {
      if (this.DEBUG_TRACE) {
         for (URL location : resourceBaseLocations) {
            System.out.println(ResourceManager.class.getSimpleName() + ".addClassPathLocations(): " + location);
         }
      }

      this.cph.add(resourceBaseLocations);
      return this;
   }

   public ResourceManager addClassPathLocations(List<URL> resourceBaseLocations) {
      if (this.DEBUG_TRACE) {
         for (URL location : resourceBaseLocations) {
            System.out.println(ResourceManager.class.getSimpleName() + ".addClassPathLocations(): " + location);
         }
      }

      this.cph.add(resourceBaseLocations);
      return this;
   }

   public List<ResourceManager.Resource> getResources(String name, FilenameFilter rm) throws IOException {
      File relToRoot = new File(new File(this.root), name);
      if (this.DEBUG_TRACE) {
         System.out.println("getFileSystemResources(\"" + name + "\") search in jar root: " + relToRoot + " Absolute: " + relToRoot.getAbsolutePath());
      }

      List<ResourceManager.Resource> res = this.getFileSystemResources(relToRoot, rm);
      if (res != null && !res.isEmpty()) {
         return res;
      } else {
         File relToCWD = new File(name);
         if (this.DEBUG_TRACE) {
            System.out.println("getFileSystemResources(\"" + name + "\") search in CWD: " + relToCWD + " Absolute: " + relToCWD.getAbsolutePath());
         }

         res = this.getFileSystemResources(relToCWD, rm);
         if (res != null && !res.isEmpty()) {
            return res;
         } else {
            if (this.DEBUG_TRACE) {
               System.out.println("getResources(\"" + name + "\"): IS NOT FILE..search in classpath");
            }

            return this.getCPResources(name, rm);
         }
      }
   }

   private List<ResourceManager.Resource> getFileSystemResources(File f, FilenameFilter rm) throws MalformedURLException, FileNotFoundException {
      File[] files = f.listFiles(rm);
      ArrayList<ResourceManager.Resource> streams = new ArrayList<>();
      if (files != null) {
         for (File curFile : files) {
            if (curFile != null && curFile.exists() && curFile.isFile()) {
               if (this.DEBUG_TRACE) {
                  System.out.println("getFileSystemResources(\"" + f + "\"): add to result ArrayList: " + curFile);
               }

               streams.add(new ResourceManager.Resource(IOUtil.toURL(curFile), new FileInputStream(curFile)));
            }
         }
      }

      return streams;
   }

   public InputStream getResource(String name) throws IOException {
      InputStream is;
      if ((is = ResourceManager.URLToInputStreamTransformer.instance.transform(getURL(name))) != null) {
         if (this.DEBUG_TRACE) {
            System.out.println("getResource(\"" + name + "\"): IS URL");
         }

         return is;
      } else {
         if (this.DEBUG_TRACE) {
            System.out.println("getResource(\"" + name + "\"): IS NOT URL");
         }

         File f = this.getFileSystemResource(name);
         if (f != null) {
            if (this.DEBUG_TRACE) {
               System.out.println("getResource(\"" + name + "\"): IS FILE ");
            }

            return new FileInputStream(f);
         } else {
            if (this.DEBUG_TRACE) {
               System.out.println("getResource(\"" + name + "\"): IS NOT FILE");
            }

            return this.getCPResource(name);
         }
      }
   }

   private File getFileSystemResource(String name) throws FileNotFoundException {
      File f = new File(new File(this.root), name);
      if (this.DEBUG_TRACE) {
         System.out.println("getFileSystemResource(\"" + name + "\") search relative to root. " + f.getAbsolutePath());
      }

      if (f != null && f.exists()) {
         if (this.DEBUG_TRACE) {
            System.out.println("getFileSystemResource(\"" + name + "\") found relative to root. " + f.getAbsolutePath());
         }

         return f;
      } else {
         f = new File(name);
         if (this.DEBUG_TRACE) {
            System.out.println("getFileSystemResource(\"" + name + "\") search relative to cwd: " + f + " Absolute: " + f.getAbsolutePath());
         }

         if (f != null && f.exists()) {
            if (this.DEBUG_TRACE) {
               System.out.println("getFileSystemResource(\"" + name + "\") found relative to cwd: " + f + " Absolute: " + f.getAbsolutePath());
            }

            return f;
         } else {
            return null;
         }
      }
   }

   public File getResourceAsFile(String name) throws IOException {
      File f;
      if ((f = ResourceManager.URLToFileTransformer.instance.transform(getURL(name))) != null) {
         if (this.DEBUG_TRACE) {
            System.out.println("getResourceAsFile(\"" + name + "\"): IS URL");
         }

         return f;
      } else {
         if (this.DEBUG_TRACE) {
            System.out.println("getResourceAsFile(\"" + name + "\"): IS NOT URL");
         }

         f = this.getFileSystemResource(name);
         if (f != null) {
            if (this.DEBUG_TRACE) {
               System.out.println("getResourceAsFile(\"" + name + "\"): IS FILE ");
            }

            return f;
         } else {
            if (this.DEBUG_TRACE) {
               System.out.println("getResourceAsFile(\"" + name + "\"): IS NOT FILE");
            }

            return this.getCPResourceAsFile(name);
         }
      }
   }

   public URL getResourceAsURL(String name) throws IOException {
      URL u;
      if ((u = getURL(name)) != null) {
         if (this.DEBUG_TRACE) {
            System.out.println("getResourceAsURL(\"" + name + "\"): IS URL");
         }

         return u;
      } else {
         if (this.DEBUG_TRACE) {
            System.out.println("getResourceAsURL(\"" + name + "\"): IS NOT URL");
         }

         File f = this.getFileSystemResource(name);
         if (f != null) {
            if (this.DEBUG_TRACE) {
               System.out.println("getResourceAsURL(\"" + name + "\"): IS FILE ");
            }

            return IOUtil.toURL(f);
         } else {
            if (this.DEBUG_TRACE) {
               System.out.println("getResourceAsURL(\"" + name + "\"): IS NOT FILE");
            }

            return this.getCPResourceAsURL(name);
         }
      }
   }

   private static URL getURL(String name) {
      URL u = null;

      try {
         u = new URL(name);
      } catch (MalformedURLException var3) {
      }

      return u;
   }

   public InputStream getCPResource(String name) throws IOException {
      InputStream in = this.findResourceInClasspath(name, ResourceManager.URLToInputStreamTransformer.instance);
      this.checkRequired(name, in);
      if (this.DEBUG_TRACE) {
         System.out.println(ResourceManager.class.getSimpleName() + ".getCPResource(\"" + name + "\") found classpath resource: " + in);
      }

      return in;
   }

   private List<ResourceManager.Resource> getCPResources(String name, FilenameFilter rm) throws IOException {
      List<ResourceManager.Resource> in = this.findResourcesInClasspath(name, rm, ResourceManager.URLToResourceTransformer.instance);
      if (this.DEBUG_TRACE) {
         System.out.println(ResourceManager.class.getSimpleName() + ".getCPResources(\"" + name + "\") found getCPResources resources: " + in);
      }

      return in;
   }

   public URL getCPResourceAsURL(String name) throws IOException {
      URL u = this.findResourceInClasspath(name, ResourceManager.NoopURLTransformer.instance);
      this.checkRequired(name, u);
      if (this.DEBUG_TRACE) {
         System.out.println(ResourceManager.class.getSimpleName() + ".getCPResourceAsURL(\"" + name + "\") found classpath resource : " + u);
      }

      return u;
   }

   public File getCPResourceAsFile(String name) throws IOException {
      File f = this.findResourceInClasspath(name, ResourceManager.URLToFileTransformer.instance);
      this.checkRequired(name, f);
      if (this.DEBUG_TRACE) {
         System.out.println(ResourceManager.class.getSimpleName() + ".getCPResourceAsFile(\"" + name + "\") found classpath resource: " + f);
      }

      return f;
   }

   public InputStream getRelativeResource(Class class1, String resource) throws IOException {
      return this.getResource(this.toAbsoluteClassPath(class1, resource));
   }

   public URL getRelativeResourceAsURL(Class class1, String resource) throws IOException {
      return this.getResourceAsURL(this.toAbsoluteClassPath(class1, resource));
   }

   public File getRelativeResourceAsFile(Class class1, String resource) throws IOException {
      return this.getResourceAsFile(this.toAbsoluteClassPath(class1, resource));
   }

   public List<Class> findSubclasses(Class c) {
      synchronized (this.finderLock) {
         if (this.finder == null) {
            this.finder = new ClassFinder((URLClassLoader)this.cl, Constants.CLASSLOADING_CLASSFINDER_INCLUDE_REGEX);
         }
      }

      return this.finder.findSubclasses(c);
   }

   public static List<File> findFiles(File startLocation, String[] filetypes, String excludes) {
      return findFiles(Arrays.asList(startLocation), filetypes, excludes);
   }

   public static List<File> findFiles(List<File> startLocations, String[] filetypes, String excludes) {
      Pattern excludePattern = null;
      if (excludes != null && !excludes.isEmpty()) {
         excludePattern = Pattern.compile(excludes);
      }

      HashMap<String, File> result = new HashMap<>();

      for (File filePath : startLocations) {
         findRecursive(filePath, result, filetypes, excludePattern);
      }

      return new ArrayList<>(result.values());
   }

   private static void findRecursive(File fileOrDir, HashMap<String, File> addedPlugins, String[] filetypes, Pattern excludePattern) {
      if (!isExcluded(fileOrDir, excludePattern)) {
         if (fileOrDir.isFile() && fileOrDir.canRead()) {
            if (filetypes == null || fileIsOfType(fileOrDir, filetypes)) {
               addedPlugins.put(fileOrDir.getAbsolutePath(), fileOrDir);
            }
         } else if (fileOrDir.isDirectory()) {
            addedPlugins.put(fileOrDir.getAbsolutePath(), fileOrDir);
            File[] dir = fileOrDir.listFiles();

            for (File dirEntry : dir) {
               findRecursive(dirEntry, addedPlugins, filetypes, excludePattern);
            }
         }
      }
   }

   private static boolean fileIsOfType(File fileOrDir, String[] filetypes) {
      String fileName = fileOrDir.getName();

      for (String type : filetypes) {
         if (fileName.endsWith(type)) {
            return true;
         }
      }

      return false;
   }

   private static boolean isExcluded(File f, Pattern excludePattern) {
      return excludePattern != null ? excludePattern.matcher(f.getAbsolutePath()).matches() : false;
   }

   private static boolean check(String path) {
      if (path != null && !path.isEmpty()) {
         try {
            File temp = new File(path);
            return temp.exists() && temp.isDirectory()
               ? true
               : temp.exists() && temp.isFile() && (temp.getName().endsWith(".jar") || temp.getName().endsWith(".class"));
         } catch (Exception var2) {
            System.err.println(var2.getMessage());
            return false;
         }
      } else {
         return false;
      }
   }

   public static String toResourceString(Class c) {
      return c.getName().replace('.', '/') + ".class";
   }

   public static String findContainingJar(Class my_class) {
      ClassLoader loader = my_class.getClassLoader();
      String class_file = my_class.getName().replaceAll("\\.", "/") + ".class";

      try {
         Enumeration itr = loader.getResources(class_file);

         while (itr.hasMoreElements()) {
            URL url = (URL)itr.nextElement();
            if ("jar".equals(url.getProtocol())) {
               String toReturn = url.getPath();
               if (toReturn.startsWith("file:")) {
                  toReturn = toReturn.substring("file:".length());
               }

               toReturn = toReturn.replaceAll("\\+", "%2B");
               toReturn = URLDecoder.decode(toReturn, "UTF-8");
               return toReturn.replaceAll("!.*$", "");
            }
         }

         return null;
      } catch (IOException var6) {
         throw new RuntimeException(var6);
      }
   }

   public static URL getJarURLFromResource(URL jarUrl) {
      if (isJARURL(jarUrl)) {
         try {
            JarURLConnection connection = (JarURLConnection)jarUrl.openConnection();
            return connection.getJarFileURL();
         } catch (IOException var3) {
            var3.printStackTrace();
         }
      }

      return null;
   }

   public static boolean isJARURL(URL url) {
      return url.getProtocol().equals("jar");
   }

   public static String getExecutionRootFolder(Class clazz) {
      String configured = System.getProperty("pdgf.home");
      if (configured != null && !configured.isEmpty()) {
         return new File(configured).getAbsolutePath();
      }
      File f = getCodeSourceLocationAsFile(clazz);
      String result;
      if (f.isDirectory()) {
         result = f.getAbsolutePath();
      } else {
         result = f.getParent();
      }

      if (!IOUtil.isJARPackaged(clazz) && (result.endsWith("bin") || result.endsWith("bin" + File.separator))) {
         result = f.getParent();
      }

      if (result == null) {
         URL u = IOUtil.getExecutionRoot(clazz);
         result = IOUtil.urlToFile(u).getAbsolutePath();
      }

      return result;
   }

   public static File getCodeSourceLocationAsFile(Class clazz) {
      return IOUtil.urlToFile(getCodeSouceLocation(clazz));
   }

   public static URL getCodeSouceLocation(Class clazz) {
      return clazz.getProtectionDomain().getCodeSource().getLocation();
   }

   private <N> N findResourceInClasspath(String name, ResourceManager.URLTransformer<N> trans) throws IOException {
      N u = this.fetchUrl(name, this.cl.getResources(name), trans);
      if (u == null) {
         u = this.fetchUrl(name, Thread.currentThread().getContextClassLoader().getResources(name), trans);
      }

      if (u == null) {
         Thread.currentThread().getContextClassLoader();
         u = this.fetchUrl(name, ClassLoader.getSystemResources(name), trans);
      }

      return u;
   }

   private <N> List<N> findResourcesInClasspath(String name, FilenameFilter rm, ResourceManager.URLTransformer<N> trans) throws IOException {
      List<N> u = this.fetchUrls(name, rm, this.cl.getResources(name), trans);
      if (u == null) {
         u = this.fetchUrls(name, rm, Thread.currentThread().getContextClassLoader().getResources(name), trans);
      }

      if (u == null) {
         Thread.currentThread().getContextClassLoader();
         u = this.fetchUrls(name, rm, ClassLoader.getSystemResources(name), trans);
      }

      return u;
   }

   private <N> N fetchUrl(String name, Enumeration<URL> urls, ResourceManager.URLTransformer<N> transformer) {
      while (urls.hasMoreElements()) {
         URL u = urls.nextElement();
         N n = transformer.transform(u);
         if (n != null) {
            return n;
         }
      }

      return null;
   }

   private <N> List<N> fetchUrls(String name, FilenameFilter rm, Enumeration<URL> urls, ResourceManager.URLTransformer<N> transformer) {
      List<N> all = new ArrayList<>();

      while (urls.hasMoreElements()) {
         URL u = urls.nextElement();
         if (rm.accept(null, u.toString())) {
            N n = transformer.transform(u);
            if (n != null) {
               all.add(n);
            }
         }
      }

      return all;
   }

   private void checkRequired(String name, Object resource) throws IOException {
      if (this.ioExceptionOnResourceNotFound && resource == null) {
         throw new IOException("Resource '" + name + "' not found");
      }
   }

   private static URI getAbsoluteURI(String path) throws URISyntaxException {
      URI u = new URI(path);
      if (!u.isAbsolute()) {
         u = new File(".").toURI().resolve(u);
      }

      return u;
   }

   private String toAbsoluteClassPath(Class c, String relativeResource) {
      String base = c.getPackage().getName().replace(".", "/");
      String location = base + (relativeResource.startsWith("/") ? "" : "/") + relativeResource;
      if (this.DEBUG_TRACE) {
         System.out.println(ResourceManager.class.getSimpleName() + ".toAbsoluteClassPath('" + c.getName() + "', '" + relativeResource + "') :" + location);
      }

      return location;
   }

   public Class<?> loadClass(String className) throws ClassNotFoundException {
      return this.cl.loadClass(className);
   }

   public ClassLoader getClassLoader() {
      return this.cl;
   }

   private static class NoopURLTransformer implements ResourceManager.URLTransformer<URL> {
      public static final ResourceManager.NoopURLTransformer instance = new ResourceManager.NoopURLTransformer();

      public URL transform(URL u) {
         return u;
      }
   }

   public static class Resource {
      private URL u;
      private InputStream s;

      public Resource(URL url, InputStream fileInputStream) {
         this.u = url;
         this.s = fileInputStream;
      }

      public URL getURL() {
         return this.u;
      }

      public InputStream getInputStream() {
         return this.s;
      }

      @Override
      public String toString() {
         return this.u.toString();
      }
   }

   private static class URLToFileTransformer implements ResourceManager.URLTransformer<File> {
      public static final ResourceManager.URLToFileTransformer instance = new ResourceManager.URLToFileTransformer();

      public File transform(URL u) {
         if (u == null) {
            return null;
         } else {
            File f = null;

            try {
               f = IOUtil.urlToFile(u);
            } catch (IllegalArgumentException var4) {
            }

            return f;
         }
      }
   }

   private static class URLToInputStreamTransformer implements ResourceManager.URLTransformer<InputStream> {
      public static final ResourceManager.URLToInputStreamTransformer instance = new ResourceManager.URLToInputStreamTransformer();

      public InputStream transform(URL u) {
         if (u == null) {
            return null;
         } else {
            InputStream s = null;

            try {
               s = u.openStream();
            } catch (IOException var4) {
            }

            return s;
         }
      }
   }

   private static class URLToResourceTransformer implements ResourceManager.URLTransformer<ResourceManager.Resource> {
      public static final ResourceManager.URLToResourceTransformer instance = new ResourceManager.URLToResourceTransformer();

      public ResourceManager.Resource transform(URL u) {
         if (u == null) {
            return null;
         } else {
            InputStream s = null;

            try {
               s = u.openStream();
            } catch (IOException var4) {
            }

            return new ResourceManager.Resource(u, s);
         }
      }
   }

   private interface URLTransformer<N> {
      N transform(URL var1);
   }
}
