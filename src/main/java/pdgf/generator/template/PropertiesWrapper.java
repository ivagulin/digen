package pdgf.generator.template;

import java.util.Map;

public class PropertiesWrapper {
   private final Map<String, Double> props;

   public double get(String key) {
      return this.props.get(key);
   }

   public PropertiesWrapper(Map<String, Double> props) {
      this.props = props;
   }
}
