package pdgf.util.properties;

import java.util.Map;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.CompileableTemplateFactory;

public abstract class Property {
   public static final String PROPERTY_PREFIX = "${";
   public static final String PROPERTY_POSTFIX = "}";
   public static final String EVALUATE_METHOD_HEADER = "public Object evaluate(java.util.Map properties) throws Exception{\n ";
   private static final String EVALUATE_METHOD_FOOTER = "\n}";
   private String key;
   private String source;
   private String javaSourceCode;
   private boolean userProperty = false;

   public abstract Object evaluate(Map var1) throws Exception;

   protected static <T extends Property> T getPropertyInstance(String key, String source, String javaSourceCode, Class<T> propertySubClass) throws ConfigurationException {
      String finalMethodSouce = "public Object evaluate(java.util.Map properties) throws Exception{\n " + javaSourceCode + "\n}";

      try {
         T t = (T)CompileableTemplateFactory.instance()
            .getTemplateClass(propertySubClass.getSimpleName() + "_" + key + "_", new String[]{finalMethodSouce}, propertySubClass, new Class[0]);
         t.setName(key);
         t.setSource(source);
         t.setJavaSourceCode(finalMethodSouce);
         return t;
      } catch (Exception var7) {
         String helper = "\nCopy this class in an IDE of your choice to ease debugging:\npublic class TemplateTester extends "
            + propertySubClass.getName()
            + " {\n"
            + finalMethodSouce
            + "}n";
         throw new ConfigurationException(" The template contains errors: " + var7.getClass().getName() + ": " + var7.getMessage() + helper);
      }
   }

   public static Property getProperty(String key, Map<String, Property> properties) throws ConfigurationException {
      Object prop = properties.get(key);
      if (prop == null) {
         throw new ConfigurationException("A property with name '" + key + "' does not exist.");
      } else if (prop instanceof Property) {
         return (Property)prop;
      } else {
         throw new ConfigurationException(
            "Object stored under key '" + key + "' is not subclass of " + Property.class.getName() + ". Object type: " + prop.getClass().getName()
         );
      }
   }

   public void setName(String key) {
      this.key = key;
   }

   public void setSource(String source) {
      this.source = source;
   }

   public String getSource() {
      return this.source;
   }

   public String getName() {
      return this.key;
   }

   public String getJavaSourceCode() {
      return this.javaSourceCode;
   }

   public void setJavaSourceCode(String setSourceCode) {
      this.javaSourceCode = setSourceCode;
   }

   public void setIsUserProperty(boolean b) {
      this.userProperty = b;
   }

   public boolean isUserProperty() {
      return this.userProperty;
   }

   @Override
   public int hashCode() {
      return this.key.hashCode();
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else {
         return obj instanceof Property ? ((Property)obj).getName().equals(this.getName()) : false;
      }
   }
}
