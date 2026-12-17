package pdgf.util.properties;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public abstract class DateTimeProperty extends Property implements NumberProperty {
   public static final String MAP_PREFIX = " getStringProperty(\"";
   public static final String MAP_POSTFIX = "\", properties) ";
   public static final String DEFAULT_FORMAT = Constants.DATETIME_FORMAT_DEFAULT;

   public static DateTimeProperty instance(String key, String source) throws ConfigurationException {
      StringBuilder sb = new StringBuilder();
      sb.append(" String format = DEFAULT_FORMAT;");
      sb.append(" String result = ");
      sb.append(StaticHelper.replaceInString(source, "${", "}", " getStringProperty(\"", "\", properties) ", null));
      sb.append("; \n return Long.valueOf(parseDate(result, format, properties));");
      String resultSouce = sb.toString();
      return getPropertyInstance(key, source, resultSouce, DateTimeProperty.class);
   }

   protected long parseDate(String input, String format, Map properties) throws ConfigurationException {
      try {
         return Long.parseLong(input);
      } catch (NumberFormatException var7) {
         SimpleDateFormat df = new SimpleDateFormat(format);

         try {
            Date d = df.parse(input);
            return d.getTime();
         } catch (ParseException var6) {
            throw new ConfigurationException(var6);
         }
      }
   }

   protected String getStringProperty(String key, Map properties) throws Exception {
      Property prop = getProperty(key, properties);
      Object result = prop.evaluate(properties);
      if (prop instanceof NumberProperty) {
         return Long.toString(((Number)result).longValue());
      } else {
         return result == null ? "" : result.toString();
      }
   }
}
