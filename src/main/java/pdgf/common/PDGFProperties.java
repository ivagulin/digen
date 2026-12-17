package pdgf.common;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import pdgf.common.io.resources.ResourceManager;

public final class PDGFProperties {
   public static final List<PDGFProperties.Param> params = new ArrayList<>();
   public static final String CONSTANTS_PROPERTIES = "Constants.properties";
   public static final Properties PROPERTIES_FILE = getProperties();
   public static final boolean PRINT_CONSTANTS = false;

   public static boolean getSystemProperty(String key, boolean defaultValue) {
      return getSystemProperty(key, defaultValue, true);
   }

   public static boolean getSystemProperty(String key, boolean defaultValue, boolean verbose) {
      boolean finalResult = defaultValue;
      String prop = System.getProperty(key);
      boolean isUserSet = prop != null && !prop.isEmpty();
      if (!isUserSet && PROPERTIES_FILE != null && PROPERTIES_FILE.containsKey(key)) {
         prop = PROPERTIES_FILE.getProperty(key);
      }

      if (prop != null && !prop.isEmpty()) {
         boolean result = prop.charAt(0) == 't' || prop.charAt(0) == '1';
         if (verbose && isUserSet) {
            System.out.println("Change '" + key + "' from " + defaultValue + " to: " + result);
         }

         finalResult = result;
      }

      params.add(new PDGFProperties.Param(key, Boolean.class, defaultValue, finalResult));
      return finalResult;
   }

   public static double getSystemProperty(String key, double defaultValue) {
      double finalResult = defaultValue;
      String prop = System.getProperty(key);
      boolean isUserSet = prop != null && !prop.isEmpty();
      if (!isUserSet && PROPERTIES_FILE != null && PROPERTIES_FILE.containsKey(key)) {
         prop = PROPERTIES_FILE.getProperty(key);
      }

      if (prop != null && !prop.isEmpty()) {
         try {
            double i = Double.parseDouble(prop);
            if (i >= 0.0 && isUserSet) {
               System.out.println("Change '" + key + "' from " + defaultValue + " to: " + i);
            }

            finalResult = i;
         } catch (NumberFormatException var9) {
            System.out.println("system property " + key + "='" + prop + "' is not a number");
         }
      }

      params.add(new PDGFProperties.Param(key, Double.class, defaultValue, finalResult));
      return finalResult;
   }

   public static int getSystemProperty(String key, int defaultValue) {
      int finalResult = defaultValue;
      String prop = System.getProperty(key);
      boolean isUserSet = prop != null && !prop.isEmpty();
      if (!isUserSet && PROPERTIES_FILE != null && PROPERTIES_FILE.containsKey(key)) {
         prop = PROPERTIES_FILE.getProperty(key);
      }

      if (prop != null && !prop.isEmpty()) {
         try {
            int i = Integer.parseInt(prop);
            if (i >= 0 && isUserSet) {
               System.out.println("Change '" + key + "' from " + defaultValue + " to: " + i);
            }

            finalResult = i;
         } catch (NumberFormatException var6) {
            System.out.println("system property " + key + "='" + prop + "' is not a number");
         }
      }

      params.add(new PDGFProperties.Param(key, Integer.class, defaultValue, finalResult));
      return finalResult;
   }

   public static String getSystemProperty(String key, String defaultValue) {
      String finalResult = defaultValue;
      String prop = System.getProperty(key);
      boolean isUserSet = prop != null && !prop.isEmpty();
      if (!isUserSet && PROPERTIES_FILE != null && PROPERTIES_FILE.containsKey(key)) {
         prop = PROPERTIES_FILE.getProperty(key);
      }

      if (prop != null && !prop.isEmpty()) {
         if (isUserSet) {
            System.out.println("Change '" + key + "' from " + defaultValue + " to: " + prop);
         }

         finalResult = prop;
      }

      params.add(new PDGFProperties.Param(key, String.class, defaultValue, finalResult));
      return finalResult;
   }

   public static Properties getProperties() {
      String fileName = "Constants.properties";
      InputStream is = null;

      try {
         is = ResourceManager.instance().getResource(fileName);
      } catch (IOException var16) {
         System.out.println(var16);
      }

      if (is == null) {
         File f = new File(fileName);
         if (f.exists()) {
            try {
               is = new FileInputStream(fileName);
            } catch (FileNotFoundException var15) {
               System.out.println(var15);
            }
         }
      }

      try {
         Properties p = new Properties();
         if (is != null) {
            p.load(is);
         }

         return p;
      } catch (Exception var17) {
      } finally {
         try {
            if (is != null) {
               is.close();
            }
         } catch (IOException var14) {
            var14.printStackTrace();
         }
      }

      System.out.println("Failed to find file: '" + fileName + "'. Going to proceed using default values.");
      return null;
   }

   public static void persistProperties() {
      String fileName = "Constants.properties";
      File is = null;

      try {
         is = ResourceManager.instance().getResourceAsFile(fileName);
      } catch (IOException var13) {
         System.out.println(var13);
      }

      if (is == null) {
         is = new File(fileName);
      }

      OutputStream out = null;

      try {
         out = new FileOutputStream(is);
         PROPERTIES_FILE.store(out, "");
         return;
      } catch (Exception var14) {
         var14.printStackTrace();
      } finally {
         try {
            if (out != null) {
               out.close();
            }
         } catch (IOException var12) {
            var12.printStackTrace();
         }
      }

      System.out.println("Failed to find file: '" + fileName + "'. Going to proceed using default values.");
   }

   public static boolean isSystemPropertySet(String key) {
      String prop = System.getProperty(key);
      boolean isUserSet = prop != null && !prop.isEmpty();
      if (!isUserSet && PROPERTIES_FILE != null && PROPERTIES_FILE.containsKey(key)) {
         prop = PROPERTIES_FILE.getProperty(key);
      }

      return prop != null && !prop.isEmpty();
   }

   public static List<PDGFProperties.Param> getChangeableParams() {
      return params;
   }

   public static class Param {
      String name;
      Class type;
      Object value;
      Object defaultVal;

      public String getName() {
         return this.name;
      }

      public void setName(String name) {
         this.name = name;
      }

      public Object getDefaultVal() {
         return this.defaultVal;
      }

      public void setDefaultVal(Object defaultVal) {
         this.defaultVal = defaultVal;
      }

      public Object getValue() {
         return this.value;
      }

      public void setValue(Object val) {
         this.value = val;
      }

      public Class getType() {
         return this.type;
      }

      public void setType(Class type) {
         this.type = type;
      }

      public Param(String name, Class type, Object defaultVal, Object value) {
         this.name = name;
         this.value = value;
         this.defaultVal = defaultVal;
         this.type = type;
      }

      @Override
      public String toString() {
         return this.name + "(" + this.type.getSimpleName() + ") [" + this.defaultVal + "]" + this.value;
      }
   }
}
