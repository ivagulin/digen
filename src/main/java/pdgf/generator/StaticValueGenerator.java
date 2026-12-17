package pdgf.generator;

import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.StaticValueWriteable;

public class StaticValueGenerator extends Generator {
   public static final String NODE_PARSER_value = "value";
   private Object writeable = null;

   public StaticValueGenerator() throws ConfigurationException {
      super(
         "For all rows the same value is used as specified in <value>The value string to be used</value>. Detects if static value is numerical. If so the 'plainValue' field contains a Number object"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      currentFieldValue.setBothValues(this.writeable);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new StaticValueGenerator.ValueNodeParser(true, true, this));
   }

   private class ValueNodeParser extends AbstractParser<Generator> {
      public ValueNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "value", parent, "The static value to be used for all rows. <value></value> equals NULL");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String nodeText = null;
         String value = null;
         Number numberValue = null;
         if (node != null && (nodeText = node.getTextContent()) != null && !nodeText.isEmpty()) {
            value = nodeText;

            try {
               numberValue = NumberUtils.createNumber(nodeText, true);
            } catch (Exception var6) {
            }
         } else {
            value = null;
         }

         if (numberValue != null) {
            StaticValueGenerator.this.writeable = new StaticValueWriteable(numberValue, value);
         } else {
            StaticValueGenerator.this.writeable = value;
         }
      }
   }
}
