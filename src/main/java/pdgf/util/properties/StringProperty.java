package pdgf.util.properties;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class StringProperty extends Property {
   public static final String MAP_PREFIX = " getStringProperty(\"";
   public static final String MAP_POSTFIX = "\", properties) ";

   protected String getStringProperty(String key, Map<String, Property> properties) throws Exception {
      Property prop = getProperty(key, properties);
      Object result = prop.evaluate(properties);
      return result == null ? "" : result.toString();
   }

   public static StringProperty instance(String key, String source) throws ConfigurationException {
      StringBuilder sb = new StringBuilder();
      sb.append("  String result =");
      sb.append(StaticHelper.replaceInString(source, "${", "}", " getStringProperty(\"", "\", properties) ", null));
      sb.append("; \n return result;");
      String resultSouce = sb.toString();
      return getPropertyInstance(key, source, resultSouce, StringProperty.class);
   }

   public static void main(String[] args) throws Exception {
      HashMap<String, Property> props = new HashMap<>();
      props.put("SOME_STRING", instance("SOME_STRING", "${SF} + ${BAR}"));
      props.put("BAR", instance("SOME_STRING", "\"bar\""));
      props.put("SF", DoubleProperty.instance("SF", "10"));

      for (Entry<String, Property> e : props.entrySet()) {
         System.out.println(e.getKey() + " \t: " + e.getValue().evaluate(props));
      }

      System.out.println("set SF to 50");
      props.put("SF", DoubleProperty.instance("SF", "10+40"));

      for (Entry<String, Property> e : props.entrySet()) {
         System.out.println(e.getKey() + " \t: " + e.getValue().evaluate(props));
      }

      System.out.println("\nHelp messages:");

      for (Entry<String, Property> e : props.entrySet()) {
         System.out.println(e.getKey() + " \t: " + e.getValue().evaluate(props) + "\n--------------------------\n" + e.getValue().getJavaSourceCode() + "\n");
      }
   }
}
