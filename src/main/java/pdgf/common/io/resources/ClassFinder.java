package pdgf.common.io.resources;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.JarURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import pdgf.common.PDGFProperties;

public class ClassFinder {
   private boolean DEBUG_TRACE = PDGFProperties.getSystemProperty(ClassFinder.class.getSimpleName() + "_trace", false);
   private boolean FEATURE_INCLUDE_FROM_CLASS_LOADER_URLS = true;
   private boolean FEATURE_INCLUDE_FROM_JAVA_CLASS_PATH = true;
   private Map<URL, String> classpathLocations = new HashMap<>();
   private Map<Class, URL> classCache;
   private final List<Throwable> errors;
   private URLClassLoader cl;
   private Pattern includesPattern;
   private String includes;
   private static final FileFilter DIRECTORIES_ONLY = new FileFilter() {
      @Override
      public boolean accept(File f) {
         return f.exists() && f.isDirectory();
      }
   };
   private static final Comparator<URL> URL_COMPARATOR = new Comparator<URL>() {
      public int compare(URL u1, URL u2) {
         return String.valueOf(u1).compareTo(String.valueOf(u2));
      }
   };
   private static final Comparator<Class> CLASS_COMPARATOR = new Comparator<Class>() {
      public int compare(Class c1, Class c2) {
         return c1.toString().compareTo(c2.toString());
      }
   };

   public ClassFinder(URLClassLoader cl, String includes) {
      this.classCache = new TreeMap<>(CLASS_COMPARATOR);
      this.errors = new ArrayList<>();
      this.includesPattern = null;
      this.includes = null;
      this.includes = includes;
      if (this.DEBUG_TRACE) {
         System.out.println("INCLUDES: " + includes);
      }

      if (includes != null) {
         this.includesPattern = Pattern.compile(includes);
      }

      if (cl != null) {
         this.cl = cl;
      } else {
         this.cl = (URLClassLoader)ClassLoader.getSystemClassLoader();
      }

      this.refreshLocations();
   }

   public ClassFinder() {
      this(null, null);
   }

   public synchronized void setClassLoader(URLClassLoader cl) {
      if (cl != null) {
         this.cl = cl;
      }
   }

   public final synchronized void refreshLocations() {
      this.classpathLocations = this.buildClasspathLocationsMap();
      this.buildClassMap(this.classCache, this.errors);
   }

   public final synchronized Map<URL, String> getClassPathLoactions() {
      Map<URL, String> local = new HashMap<>(this.classpathLocations);
      return local;
   }

   public final List<Class> findSubclasses(String fqcn) {
      if (!fqcn.startsWith(".") && !fqcn.endsWith(".")) {
         Class<?> searchClass;
         try {
            searchClass = this.loadClass(fqcn);
         } catch (ClassNotFoundException var4) {
            return new ArrayList<>();
         }

         return this.findSubclasses(searchClass);
      } else {
         return new ArrayList<>();
      }
   }

   public Class<?> loadClass(String fqcn) throws ClassNotFoundException {
      return Class.forName(fqcn, false, this.cl);
   }

   public final synchronized List<Class> findSubclasses(Class superClass) {
      HashMap<Class, Class> subClasses = new HashMap<>();
      Iterator<Class> cacheIterator = this.classCache.keySet().iterator();
      String superClassFQCN = superClass.getName();

      while (cacheIterator.hasNext()) {
         Class tempClass = cacheIterator.next();
         if (superClass.isAssignableFrom(tempClass) && !superClassFQCN.equals(tempClass.getName())) {
            subClasses.put(tempClass, tempClass);
         }
      }

      return new ArrayList<>(subClasses.keySet());
   }

   private final synchronized List<Class> findSubclasses_old(Class clazz) {
      ArrayList<Throwable> errors = new ArrayList<>();
      TreeMap<Class, URL> results = new TreeMap<>(CLASS_COMPARATOR);
      String fqcn;
      if (clazz != null && !(fqcn = clazz.getName()).startsWith(".") && !fqcn.endsWith(".")) {
         this.findSubclasses(clazz, this.classpathLocations, results, errors);
         List<Class> v = new ArrayList<>(results.size());
         Iterator<Class> it = results.keySet().iterator();

         while (it.hasNext()) {
            v.add(it.next());
         }

         return v;
      } else {
         return new ArrayList<>();
      }
   }

   public final synchronized boolean hasErrors() {
      return this.errors != null && this.errors.size() != 0;
   }

   public final synchronized List<Throwable> getErrors() {
      return this.errors == null && this.errors.size() != 0 ? new ArrayList<>(this.errors) : null;
   }

   public String getErrorsAsString() {
      StringBuilder sb = new StringBuilder();
      if (this.errors != null && !this.errors.isEmpty()) {
         for (Throwable m : this.errors) {
            sb.append(m.getClass().getName()).append(":");
            sb.append(m.getMessage());
            this.appendCause(sb, m.getCause());
            sb.append("\n");
         }

         this.errors.clear();
      } else {
         sb.append("-empty-");
      }

      return sb.toString();
   }

   private void appendCause(StringBuilder sb, Throwable cause) {
      if (cause != null) {
         sb.append("\n\tCause:").append(cause.getClass().getName()).append(":").append(cause.getMessage());
         this.appendCause(sb, cause.getCause());
      }
   }

   private final Map<URL, String> buildClasspathLocationsMap() {
      Map<URL, String> map = new TreeMap<>(URL_COMPARATOR);
      HashMap<File, File> files = new HashMap<>();
      File file = null;
      if (this.FEATURE_INCLUDE_FROM_JAVA_CLASS_PATH) {
         String pathSep = System.getProperty("path.separator");
         String classpath = System.getProperty("java.class.path");
         StringTokenizer st = new StringTokenizer(classpath, pathSep);

         while (st.hasMoreTokens()) {
            String path = st.nextToken();
            file = new File(path);
            if (this.isExcluded(file)) {
               if (this.DEBUG_TRACE) {
                  System.out.println(ClassFinder.class.getSimpleName() + ":buildClasspathLocationsMap()>EXCLUDE: " + file.getAbsolutePath());
               }
            } else {
               if (this.DEBUG_TRACE) {
                  System.out
                     .println(ClassFinder.class.getSimpleName() + ":buildClasspathLocationsMap()> ADD to locations from class.path: " + file.getAbsolutePath());
               }

               files.put(file, file);
            }
         }
      }

      if (this.FEATURE_INCLUDE_FROM_CLASS_LOADER_URLS) {
         URL[] urls = this.cl.getURLs();

         for (int i = 0; i < urls.length; i++) {
            try {
               file = this.urlToFile(urls[i]);
               if (this.isExcluded(file)) {
                  if (this.DEBUG_TRACE) {
                     System.out.println(ClassFinder.class.getSimpleName() + ":buildClasspathLocationsMap()> EXCLUDE: " + file.getAbsolutePath());
                  }
               } else {
                  if (this.DEBUG_TRACE) {
                     System.out
                        .println(
                           ClassFinder.class.getSimpleName() + ":buildClasspathLocationsMap()> add to locations from classloader: " + file.getAbsolutePath()
                        );
                  }

                  if (!file.isDirectory()) {
                     files.put(file, file);
                  }
               }
            } catch (Exception var8) {
               this.errors.add(var8);
            }
         }
      }

      for (File f : files.values()) {
         this.include(null, f, map);
      }

      return map;
   }

   public boolean isExcluded(File f) {
      return this.includes != null ? !this.includesPattern.matcher(f.getAbsolutePath()).matches() : false;
   }

   private final void include(String name, File file, Map<URL, String> map) {
      if (file != null && file.exists()) {
         if (!file.isDirectory()) {
            this.includeJar(file, map);
         } else {
            if (name == null) {
               name = "";
            } else {
               name = name + ".";
            }

            File[] dirs = file.listFiles(DIRECTORIES_ONLY);

            for (int i = 0; i < dirs.length; i++) {
               try {
                  URL u = new URL("file://" + dirs[i].getCanonicalPath());
                  map.put(u, name + dirs[i].getName());
                  if (this.DEBUG_TRACE) {
                     System.out.println(ClassFinder.class.getSimpleName() + ":include()> include URL:" + u + " name:" + " || " + dirs[i].getName());
                  }
               } catch (IOException var7) {
                  return;
               }

               this.include(name + dirs[i].getName(), dirs[i], map);
            }
         }
      }
   }

   private void includeJar(File file, Map<URL, String> map) {
      if (file.getPath().endsWith(".jar")) {
         URL jarURL = null;
         JarFile jar = null;

         try {
            String canoncialPath = file.getCanonicalPath();
            if (canoncialPath.startsWith("/")) {
               canoncialPath = canoncialPath.substring(1);
            }

            URL var8 = new URL("file:/" + canoncialPath);
            jarURL = new URL("jar:" + var8.toExternalForm() + "!/");
            JarURLConnection conn = (JarURLConnection)jarURL.openConnection();
            jar = conn.getJarFile();
         } catch (Exception var7) {
            return;
         }

         if (jar != null && jarURL != null) {
            map.put(jarURL, "");
         }
      }
   }

   private static String packageNameFor(JarEntry entry) {
      if (entry == null) {
         return "";
      } else {
         String s = entry.getName();
         if (s == null) {
            return "";
         } else if (s.length() == 0) {
            return s;
         } else {
            if (s.startsWith("/")) {
               s = s.substring(1, s.length());
            }

            if (s.endsWith("/")) {
               s = s.substring(0, s.length() - 1);
            }

            return s.replace('/', '.');
         }
      }
   }

   private final void includeResourceLocations(String packageName, Map<URL, String> map) {
      try {
         Enumeration<URL> resourceLocations = ClassFinder.class.getClassLoader().getResources(getPackagePath(packageName));

         while (resourceLocations.hasMoreElements()) {
            map.put(resourceLocations.nextElement(), packageName);
         }
      } catch (Exception var4) {
         this.errors.add(var4);
      }
   }

   private final void findSubclasses(Class superClass, Map<URL, String> locations, Map<Class, URL> results, List<Throwable> errors) {
      for (Entry<URL, String> entry : locations.entrySet()) {
         this.findSubclasses(entry.getKey(), entry.getValue(), superClass, results, errors);
      }
   }

   private final void findSubclasses(URL location, String packageName, Class superClass, Map<Class, URL> results, List<Throwable> errors) {
      Map<Class, URL> thisResult = new TreeMap<>(CLASS_COMPARATOR);
      String fqcn = superClass.getName();
      File directory = new File(location.getFile());
      if (directory.exists()) {
         String[] files = directory.list();

         for (int i = 0; i < files.length; i++) {
            if (files[i].endsWith(".class")) {
               String classname = files[i].substring(0, files[i].length() - 6);

               try {
                  Class tmpClass = this.loadClass(packageName + "." + classname);
                  if (superClass.isAssignableFrom(tmpClass) && !fqcn.equals(packageName + "." + classname)) {
                     thisResult.put(tmpClass, location);
                  }
               } catch (ClassNotFoundException var22) {
                  errors.add(var22);
               } catch (Exception var23) {
                  errors.add(var23);
               }
            }
         }
      } else {
         try {
            JarURLConnection conn = (JarURLConnection)location.openConnection();
            JarFile jarFile = conn.getJarFile();
            Enumeration<JarEntry> e = jarFile.entries();

            while (e.hasMoreElements()) {
               JarEntry entry = e.nextElement();
               String entryname = entry.getName();
               if (!entry.isDirectory() && entryname.endsWith(".class")) {
                  String classname = entryname.substring(0, entryname.length() - 6);
                  if (classname.startsWith("/")) {
                     classname = classname.substring(1);
                  }

                  classname = classname.replace('/', '.');

                  try {
                     if (this.DEBUG_TRACE) {
                        System.out.println(ClassFinder.class.getSimpleName() + ":findSubclasses()> Testing: " + classname + " if subclass of " + fqcn);
                     }

                     Class var25 = this.loadClass(classname);
                     if (superClass.isAssignableFrom(var25) && !fqcn.equals(classname)) {
                        thisResult.put(var25, location);
                     }
                  } catch (ClassNotFoundException var17) {
                     errors.add(var17);
                  } catch (NoClassDefFoundError var18) {
                     errors.add(var18);
                  } catch (UnsatisfiedLinkError var19) {
                     errors.add(var19);
                  } catch (Exception var20) {
                     errors.add(var20);
                  } catch (Error var21) {
                     errors.add(var21);
                  }
               }
            }
         } catch (IOException var24) {
            errors.add(var24);
         }
      }

      results.putAll(thisResult);
   }

   private final void buildClassMap(Map<Class, URL> results, List<Throwable> errors) {
      for (Entry<URL, String> locationEntry : this.classpathLocations.entrySet()) {
         URL location = locationEntry.getKey();
         String packageName = locationEntry.getValue();
         if (this.DEBUG_TRACE) {
            System.out.println(ClassFinder.class.getSimpleName() + ":buildClassMap()> location: " + location);
         }

         Map<Class, URL> thisResult = new TreeMap<>(CLASS_COMPARATOR);
         File directory = new File(location.getFile());
         if (directory.exists()) {
            String[] files = directory.list();

            for (int i = 0; i < files.length; i++) {
               if (files[i].endsWith(".class")) {
                  String classname = files[i].substring(0, files[i].length() - 6);
                  String fcqn = packageName + "." + classname;
                  fcqn = fcqn.replace('/', '.');
                  if (this.DEBUG_TRACE) {
                     System.out.println(ClassFinder.class.getSimpleName() + ":buildClassMap()> load class: " + fcqn);
                  }

                  try {
                     Class tmpClass = this.loadClass(fcqn);
                     thisResult.put(tmpClass, location);
                  } catch (ClassNotFoundException var17) {
                     errors.add(var17);
                  } catch (Exception var18) {
                  }
               }
            }
         } else {
            try {
               JarURLConnection conn = (JarURLConnection)location.openConnection();
               JarFile jarFile = conn.getJarFile();
               Enumeration<JarEntry> e = jarFile.entries();

               while (e.hasMoreElements()) {
                  JarEntry jarEntry = e.nextElement();
                  String entryname = jarEntry.getName();
                  if (!jarEntry.isDirectory() && entryname.endsWith(".class")) {
                     String classname = entryname.substring(0, entryname.length() - 6);
                     if (classname.startsWith("/")) {
                        classname = classname.substring(1);
                     }

                     classname = classname.replace('/', '.');

                     try {
                        Class tmpClass = this.loadClass(classname);
                        thisResult.put(tmpClass, location);
                     } catch (ClassNotFoundException var19) {
                        errors.add(var19);
                     } catch (NoClassDefFoundError var20) {
                        errors.add(var20);
                     } catch (UnsatisfiedLinkError var21) {
                        errors.add(var21);
                     } catch (Exception var22) {
                        errors.add(var22);
                     } catch (Error var23) {
                        errors.add(var23);
                     }
                  }
               }
            } catch (IOException var24) {
               errors.add(var24);
            }
         }

         results.putAll(thisResult);
      }
   }

   private String getFCQN(URL location, String files) {
      String fcqn = null;

      try {
         URL classUrl = new URL(location.toString() + "/" + files);
         fcqn = getNameFromClassFile2(classUrl);
      } catch (MalformedURLException var5) {
         var5.printStackTrace();
      } catch (FileNotFoundException var6) {
         var6.printStackTrace();
      } catch (IOException var7) {
         var7.printStackTrace();
      }

      return fcqn;
   }

   private static String getNameFromClassFile(URL classUrl) throws FileNotFoundException, IOException {
      FileInputStream fis = null;
      BufferedInputStream bis = null;
      DataInputStream dis = null;
      String sName = null;

      try {
         fis = new FileInputStream(classUrl.getFile());
         bis = new BufferedInputStream(fis);
         dis = new DataInputStream(bis);
         int magic = dis.readInt();
         if (!"cafebabe".equals(Integer.toHexString(magic))) {
            throw new ClassFormatError("Kein Java Class File.");
         }

         dis.readUnsignedShort();
         dis.readUnsignedShort();
         int constant_pool_count = dis.readUnsignedShort() - 1;
         String[] constant_pool = new String[constant_pool_count];

         for (int i = 0; i < constant_pool_count; i++) {
            int tag = dis.readUnsignedByte();
            if (tag == 7) {
               constant_pool[i] = "" + (dis.readUnsignedShort() - 1);
            } else if (tag != 1) {
               if (tag > 8 && tag < 13) {
                  dis.readUnsignedShort();
                  dis.readUnsignedShort();
               } else if (tag == 8) {
                  dis.readUnsignedShort();
               } else if (tag == 3) {
                  dis.readInt();
               } else if (tag == 4) {
                  dis.readFloat();
               } else if (tag == 5) {
                  dis.readLong();
               } else {
                  if (tag != 6) {
                     throw new ClassFormatError("Unbekannter Eintrag in Constant Pool: " + tag);
                  }

                  dis.readDouble();
               }
            } else {
               int len = dis.readUnsignedShort();
               byte[] bytes = new byte[len];

               for (int k = 0; k < len; k++) {
                  bytes[k] = (byte)dis.readUnsignedByte();
               }

               constant_pool[i] = new String(bytes, "UTF-8");
            }
         }

         dis.readUnsignedShort();
         int this_class_idx = dis.readUnsignedShort() - 1;
         int name_idx = Integer.parseInt(constant_pool[this_class_idx]);
         sName = constant_pool[name_idx];
         if (sName == null) {
            throw new ClassFormatError("Klassenname wurde nicht gefunden!");
         }

         sName = sName.replace('/', '.');
      } catch (EOFException var22) {
         throw new ClassFormatError(var22.getMessage());
      } catch (ArrayIndexOutOfBoundsException var23) {
         throw new ClassFormatError(var23.getMessage());
      } catch (NumberFormatException var24) {
         throw new ClassFormatError(var24.getMessage());
      } finally {
         try {
            fis.close();
         } catch (Throwable var21) {
         }
      }

      return sName;
   }

   public static String getNameFromClassFile2(URL sFileName) throws FileNotFoundException, IOException {
      FileInputStream fis = null;
      BufferedInputStream bis = null;
      String sName = null;

      try {
         fis = new FileInputStream(sFileName.getFile());
         bis = new BufferedInputStream(fis);
         int size = 0;
         int iLastRead = 0;
         ByteArrayOutputStream bos = null;
         if (bis != null) {
            byte[] buffer = new byte[10000];

            try {
               bos = new ByteArrayOutputStream(30000);

               while (iLastRead > -1) {
                  iLastRead = bis.read(buffer, 0, 10000);
                  if (iLastRead > -1) {
                     size += iLastRead;
                     bos.write(buffer, 0, iLastRead);
                  }
               }

               buffer = bos.toByteArray();
            } finally {
               if (bos != null) {
                  try {
                     bos.close();
                  } catch (Throwable var25) {
                  }
               }
            }

            class UglyLoader extends ClassLoader {
               public Class defineClassNow(byte[] b, int off, int len) throws ClassFormatError {
                  return this.defineClass(null, b, off, len);
               }
            }

            UglyLoader ul = new UglyLoader();
            Class cl = ul.defineClassNow(buffer, 0, buffer.length);
            sName = cl.getName();
         }
      } finally {
         try {
            fis.close();
         } catch (Throwable var24) {
         }
      }

      if (sName == null) {
         throw new ClassFormatError("Name konnte nicht ermittelt werden.");
      } else {
         return sName;
      }
   }

   private static final String getPackagePath(String packageName) {
      String path = new String(packageName);
      if (!path.startsWith("/")) {
         path = "/" + path;
      }

      path = path.replace('.', '/');
      if (!path.endsWith("/")) {
         path = path + "/";
      }

      if (path.startsWith("/")) {
         path = path.substring(1, path.length());
      }

      return path;
   }

   public static void main(String[] args) {
      ClassFinder finder = null;
      List<Class> v = null;
      if (args.length != 1) {
         System.out.println("Usage: java ClassFinder <fully.qualified.superclass.name>");
      } else {
         finder = new ClassFinder();
         v = finder.findSubclasses(args[0]);
         System.out.println("RESULTS:");
         if (v != null && v.size() > 0) {
            for (Class<?> cls : v) {
               System.out.println(cls);
            }
         } else {
            System.out.println("No subclasses of " + args[0] + " found.");
         }
      }
   }

   private File urlToFile(URL url) {
      try {
         URI uri = url.toURI();
         return new File(uri);
      } catch (Exception var6) {
         if (this.DEBUG_TRACE) {
            this.errors.add(new IllegalArgumentException("URL does not compy with RFC 2396 (contains illegal unescaped characters):" + url, var6));
         }

         try {
            URI urix = new URI(url.getProtocol(), url.getUserInfo(), url.getHost(), url.getPort(), url.getPath(), url.getQuery(), url.getRef());
            return new File(urix);
         } catch (Exception var5) {
            throw new IllegalArgumentException("broken Resource URL: " + url, var5);
         }
      }
   }
}
