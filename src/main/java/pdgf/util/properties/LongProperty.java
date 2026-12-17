package pdgf.util.properties;

import java.util.Map;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class LongProperty extends Property implements NumberProperty {
   public static final String MAP_PREFIX = " getLongProperty(\"";
   public static final String MAP_POSTFIX = "\", properties) ";

   protected long getLongProperty(String key, Map properties) throws Exception {
      Property prop = getProperty(key, properties);
      Object result = prop.evaluate(properties);
      if (result instanceof Number) {
         return ((Number)result).longValue();
      } else {
         throw new ConfigurationException(
            "Property '"
               + this.getName()
               + "' requires that the referenced property '"
               + key
               + "' does contains/evaluate to a long value. Instance of '"
               + key
               + "': "
               + prop.getClass().getSimpleName()
         );
      }
   }

   public static LongProperty instance(String key, String source) throws ConfigurationException {
      StringBuilder sb = new StringBuilder();
      sb.append("  long result =");
      sb.append(StaticHelper.replaceInString(source, "${", "}", " getLongProperty(\"", "\", properties) ", null));
      sb.append(";\n  return Long.valueOf(result);");
      String resultSouce = sb.toString();
      return getPropertyInstance(key, source, resultSouce, LongProperty.class);
   }
}
