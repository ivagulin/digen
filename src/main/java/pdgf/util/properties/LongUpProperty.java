package pdgf.util.properties;

import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class LongUpProperty extends DoubleProperty {
   public static LongUpProperty instance(String key, String source) throws ConfigurationException {
      StringBuilder sb = new StringBuilder();
      sb.append("  double result =");
      sb.append(StaticHelper.replaceInString(source, "${", "}", " getDoubleProperty(\"", "\", properties) ", null));
      sb.append(";\n  return Long.valueOf((long)Math.ceil(result));");
      String resultSouce = sb.toString();
      return getPropertyInstance(key, source, resultSouce, LongUpProperty.class);
   }
}
