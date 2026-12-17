package pdgf.util;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.log4j.Logger;

public class PluginValidatorReflective {
   private static final Logger log = Logger.getLogger(PluginValidatorReflective.class);

   public static PluginValidatorReflective.ValidationResult validate(Object o) {
      return validate(o.getClass());
   }

   public static PluginValidatorReflective.ValidationResult validate(Class c) {
      PluginValidatorReflective.ValidationResult result = new PluginValidatorReflective.ValidationResult(c);

      for (Field f : c.getDeclaredFields()) {
         int moodifiers = f.getModifiers();
         if (!f.isSynthetic() && Modifier.isStatic(moodifiers) && !Modifier.isFinal(moodifiers)) {
            result.addError(
               "Field '"
                  + f.getType().getName()
                  + " "
                  + f.getName()
                  + "' is static but not final. This is not allowed. Use ThreadLocal to share data between thread boundaries."
            );
         }
      }

      return result;
   }

   public static class ValidationResult {
      private List<String> errors;
      private Object validationTarget;

      public ValidationResult(Object c) {
         this.validationTarget = c;
      }

      public boolean hasError() {
         return this.errors == null ? false : this.errors.size() > 0;
      }

      public List<String> getErrors() {
         return Collections.unmodifiableList(this.errors);
      }

      public Object getValidationTarget() {
         return this.validationTarget;
      }

      private void addError(String err) {
         if (this.errors == null) {
            this.errors = new ArrayList<>();
         }

         this.errors.add(err);
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder(this.validationTarget.toString());
         if (this.hasError()) {
            sb.append(" has validation errors:\n");

            for (String err : this.errors) {
               sb.append("  ").append(err).append('\n');
            }
         } else {
            sb.append(" is valid");
         }

         return sb.toString();
      }
   }
}
