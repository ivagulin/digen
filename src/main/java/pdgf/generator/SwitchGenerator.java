package pdgf.generator;

import java.util.HashMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.ElementFactory;

public class SwitchGenerator extends Generator {
   private final String NODE_PARSER_case = "case";
   private final String NODE_PARSER_default = "default";
   private HashMap<String, Generator> cases = new HashMap<>();
   private Generator defaultGenerator = null;
   private Generator.LastValueCache localGenCache;
   private Generator.LastValueCache defaultGeneratorGenCache;

   public SwitchGenerator() throws ConfigurationException {
      super("Generates a value based on the output of another generator.");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      for (String key : this.cases.keySet()) {
         Generator caseGen = this.cases.get(key);
      }

      if (this.defaultGenerator != null) {
         this.defaultGeneratorGenCache = this.defaultGenerator.getLastValueCache();
      }

      this.localGenCache = this.getLastValueCache();
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      Object generatedValue = currentFieldValue.getValue();
      String result = null;
      if (generatedValue != null) {
         result = generatedValue.toString();
         Generator g = this.cases.get(result);
         if (g != null) {
            this.runSubGenerator(g, rng, generationContext, currentFieldValue);
            return;
         }
      }

      if (this.defaultGenerator == null) {
         this.error("Unhandled switch case: '" + result + "' and no <" + "default" + "> fall back generator specified.");
      }

      this.runSubGenerator(this.defaultGenerator, rng, generationContext, currentFieldValue);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new SwitchGenerator.CaseNodeParser(true, true, this));
      this.addNodeParser(new SwitchGenerator.DefaultCaseNodeParser(false, true, this));
   }

   private class CaseNodeParser extends AbstractParser {
      public CaseNodeParser(boolean required, boolean used, SwitchGenerator parent) throws ConfigurationException {
         super(required, used, "case", parent, "A case to check", Generator.class);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         NodeList childNodes = node.getChildNodes();
         Node child = null;
         String childName = "";

         for (int i = 0; i < childNodes.getLength(); i++) {
            child = childNodes.item(i);
            childName = child.getNodeName();
            if (childName.startsWith("gen")) {
               Generator caseGenerator = ElementFactory.instance().getElementInstance(child, Generator.class, this.getParserParent());
               SwitchGenerator.this.cases.put(XMLUtil.getXmlNodeAttributeValue(node, "value"), caseGenerator);
               return;
            }
         }

         this.error("No <gen_ > node found");
      }
   }

   private class DefaultCaseNodeParser extends AbstractParser {
      public DefaultCaseNodeParser(boolean required, boolean used, SwitchGenerator parent) throws ConfigurationException {
         super(required, used, "default", parent, "The Generator to use to generate the default value, if none of the cases match", Generator.class);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         NodeList childNodes = node.getChildNodes();
         Node child = null;
         String childName = "";

         for (int i = 0; i < childNodes.getLength(); i++) {
            child = childNodes.item(i);
            childName = child.getNodeName();
            if (childName.startsWith("gen")) {
               SwitchGenerator.this.defaultGenerator = ElementFactory.instance().getElementInstance(child, Generator.class, this.getParserParent());
               return;
            }
         }
      }
   }
}
