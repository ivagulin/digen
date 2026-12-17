package pdgf.util.properties;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import pdgf.core.exceptions.ConfigurationException;

public class PropertyFactory {
   private PropertyFactory.PropertyMap properties = new PropertyFactory.PropertyMap();

   public Property getProperty(String key) {
      return this.properties.get(key);
   }

   public Collection<Property> getProperties() {
      return this.properties.values();
   }

   public Object getPropertyValue(String key) throws Exception {
      return this.properties.get(key).evaluate(this.properties);
   }

   public HashMap<String, Object> getPropertyValues() throws Exception {
      HashMap<String, Object> result = new HashMap<>();

      for (Entry<String, Property> e : this.properties.entrySet()) {
         result.put(e.getKey(), e.getValue().evaluate(this.properties));
      }

      return result;
   }

   public void addProperty(String name, String type, String source) throws ConfigurationException {
      Property p = this.getCompiledProperty(name, type, source);
      this.addProperty(p);
   }

   public void addProperty(Property p) throws ConfigurationException {
      if (this.properties.containsPropertyKey(p.getName())) {
         throw new ConfigurationException("There is already a property with name '" + p.getName() + "' defined.");
      } else {
         this.properties.putProperty(p.getName(), p);
      }
   }

   public Property addUserProperty(Property p) throws ConfigurationException {
      p.setIsUserProperty(true);
      return this.properties.putUserProperty(p.getName(), p);
   }

   public Property addUserProperty(String name, String type, String source) throws ConfigurationException {
      Property p = this.getCompiledProperty(name, type, source);
      return this.addUserProperty(p);
   }

   public boolean contains(String key) {
      return this.properties.containsKey(key);
   }

   private Property getCompiledProperty(String name, String type, String source) throws ConfigurationException {
      Property p;
      if (type.equalsIgnoreCase("double")) {
         p = DoubleProperty.instance(name, source);
      } else if (type.equalsIgnoreCase("string")) {
         p = StringProperty.instance(name, source);
      } else if (type.equalsIgnoreCase("date")) {
         p = DateTimeProperty.instance(name, source);
      } else if (type.equalsIgnoreCase("long")) {
         p = LongProperty.instance(name, source);
      } else if (type.equalsIgnoreCase("longUp")) {
         p = LongUpProperty.instance(name, source);
      } else {
         if (!type.equalsIgnoreCase("longDown")) {
            throw new ConfigurationException("Property type '" + type + "' is unknown.");
         }

         p = LongDownProperty.instance(name, source);
      }

      p.setName(name);
      return p;
   }

   public static void main(String[] args) throws Exception {
      PropertyFactory pf = new PropertyFactory();
      pf.addProperty("SF", "double", "123");
      pf.addProperty("someInteger", "long", "10");
      pf.addProperty("someConst", "double", "Math.PI");
      pf.addProperty("someCal", "double", "${SF}* ${someInteger}");
      pf.addProperty("someString", "string", "\"=is the main scaling factor\"");
      pf.addProperty("stringConcat", "string", "${SF}+ ${someString}");
      pf.addProperty("someDate", "date", "\"1999-12-31\"; format=\"yyyy-MM-dd\"");
      pf.addProperty("referenceDate_double", "double", "${someDate}+ 1");
      pf.addProperty("referenceDate_date", "date", "${someDate}+ 1");
      pf.addProperty("specialDate", "date", "\"1999-12-31#14-45-55\"; format=\"yyyy-MM-dd#hh-mm-ss\"");
      pf.addProperty("long-base", "long", "10");
      pf.addProperty("double", "double", "${long-base} + 0.55d");
      pf.addProperty("long-UP", "longUp", "${double}");
      pf.addProperty("long-down", "longDown", "${double}");
      System.out.println(pf.getPropertyValues().toString());
      pf.addUserProperty("userSetStuff", "double", "63456");
      if (pf.addUserProperty("SF", "double", "6") != null) {
         System.out.println("property was already defined");
      }

      if (pf.addUserProperty("SF", "double", "66") != null) {
         System.out.println("property was already defined");
      }

      for (Property p : pf.getProperties()) {
         System.out.println(p.getName() + "\t user: " + p.isUserProperty() + "\t val: " + p.evaluate(pf.properties));
      }

      System.out.println("GetProperty(SF): " + pf.getPropertyValue("SF"));
   }

   public class PropertyMap implements Map<String, Property> {
      private HashMap<String, Property> properties = new HashMap<>();
      private HashMap<String, Property> user_properties = new HashMap<>();

      @Override
      public int size() {
         return this.keySet().size();
      }

      @Override
      public boolean isEmpty() {
         return this.properties.isEmpty() && this.user_properties.isEmpty();
      }

      @Override
      public boolean containsKey(Object key) {
         return this.user_properties.containsKey(key) ? true : this.properties.containsKey(key);
      }

      public boolean containsPropertyKey(Object key) {
         return this.properties.containsKey(key);
      }

      public boolean containsUserPropertyKey(Object key) {
         return this.user_properties.containsKey(key);
      }

      @Override
      public boolean containsValue(Object value) {
         return this.user_properties.containsValue(value) ? true : this.properties.containsValue(value);
      }

      public Property get(Object key) {
         Property val = this.user_properties.get(key);
         if (val != null) {
            return val;
         } else {
            val = this.properties.get(key);
            return val != null ? val : null;
         }
      }

      public Property put(String key, Property value) {
         throw new UnsupportedOperationException("not permitted");
      }

      public Property putUserProperty(String key, Property value) {
         return this.user_properties.put(key, value);
      }

      public Property putProperty(String key, Property value) {
         return this.properties.put(key, value);
      }

      public Property remove(Object key) {
         throw new UnsupportedOperationException("not permitted");
      }

      public Property removeProperty(Object key) {
         return this.properties.remove(key);
      }

      public Property removeUserProperty(Object key) {
         return this.user_properties.remove(key);
      }

      @Override
      public void putAll(Map<? extends String, ? extends Property> m) {
         throw new IllegalAccessError("not permitted");
      }

      public void putAllProperty(Map<? extends String, ? extends Property> m) {
         this.user_properties.putAll(m);
      }

      public void putAllUserProperty(Map<? extends String, ? extends Property> m) {
         this.properties.putAll(m);
      }

      @Override
      public void clear() {
         throw new UnsupportedOperationException("not permitted");
      }

      @Override
      public Set<String> keySet() {
         HashSet<String> union = new HashSet<>(this.user_properties.keySet());
         if (union != null && !union.isEmpty()) {
            union.addAll(this.properties.keySet());
            return union;
         } else {
            return this.properties.keySet();
         }
      }

      @Override
      public Collection<Property> values() {
         HashSet<Property> union = new HashSet<>(this.user_properties.values());
         if (union != null && !union.isEmpty()) {
            union.addAll(this.properties.values());
            return union;
         } else {
            return this.properties.values();
         }
      }

      @Override
      public Set<Entry<String, Property>> entrySet() {
         HashSet<Entry<String, Property>> union = new HashSet<>(this.user_properties.entrySet());
         if (union != null && !union.isEmpty()) {
            union.addAll(this.properties.entrySet());
            return union;
         } else {
            return this.properties.entrySet();
         }
      }
   }
}
