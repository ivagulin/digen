package pdgf.util.properties;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class DoubleProperty extends Property implements NumberProperty {
   public static final String MAP_PREFIX = " getDoubleProperty(\"";
   public static final String MAP_POSTFIX = "\", properties) ";

   protected double getDoubleProperty(String key, Map properties) throws Exception {
      Property prop = getProperty(key, properties);
      Object result = prop.evaluate(properties);
      if (result instanceof Number) {
         return ((Number)result).doubleValue();
      } else {
         throw new ConfigurationException(
            "Property '"
               + this.getName()
               + "' requires that the referenced property '"
               + key
               + "' does contains/evaluate to a double value. Instance of '"
               + key
               + "': "
               + prop.getClass().getSimpleName()
         );
      }
   }

   public static DoubleProperty instance(String key, String source) throws ConfigurationException {
      StringBuilder sb = new StringBuilder();
      sb.append("  double result =");
      sb.append(StaticHelper.replaceInString(source, "${", "}", " getDoubleProperty(\"", "\", properties) ", null));
      sb.append(";\n  return Double.valueOf(result);");
      String javaSourceCode = sb.toString();
      return getPropertyInstance(key, source, javaSourceCode, DoubleProperty.class);
   }

   public static void main(String[] args) throws Exception {
      HashMap<String, Property> props = new HashMap<>();
      props.put("FOO", instance("FOO", "${SF} * 3"));
      props.put("SF", instance("SF", "10"));

      for (Entry<String, Property> e : props.entrySet()) {
         System.out.println(e.getKey() + " \t: " + e.getValue().evaluate(props));
      }

      System.out.println("set SF to 50");
      props.put("SF", instance("SF", "10+40"));

      for (Entry<String, Property> e : props.entrySet()) {
         System.out.println(e.getKey() + " \t: " + e.getValue().evaluate(props));
      }

      System.out.println("\nHelp messages:");

      for (Entry<String, Property> e : props.entrySet()) {
         System.out.println(e.getKey() + " \t: " + e.getValue().evaluate(props) + "\n--------------------------\n" + e.getValue().getJavaSourceCode() + "\n");
      }
   }
}
