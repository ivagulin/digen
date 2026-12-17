package pdgf.generator;

import java.text.ParseException;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.generator.template.NextValueTemplate;
import pdgf.generator.template.PropertiesWrapper;
import pdgf.generator.template.StaticValueEvaluatorTemplate;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public class TemplateGenerator extends Generator {
   private static final Logger log = Logger.getLogger(TemplateGenerator.class);
   private static final String NODE_PARSER_TemplateParser = "getValue";
   public static final String NODE_PARSER_staticValues = "staticValue";
   private String staticValueSource;
   private String formulaSource;
   private NextValueTemplate nextValueEvalutaor;
   private PropertiesWrapper properties;
   private Object theStaticValue;

   public TemplateGenerator() throws ConfigurationException {
      super(
         "Template based generator. Specify your javacode beteween <getValue><!--  HERE --></getValue>\nYou are responsible for implementing the method body of:\n"
            + NextValueTemplate.getMethodSignature()
            + "\n...\n"
            + NextValueTemplate.getMethodTail()
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.properties = new PropertiesWrapper(this.getProject().getXMLProperties());
      StaticValueEvaluatorTemplate staticValueEvaluator = StaticValueEvaluatorTemplate.instance(this.getNodeInfo(), this.staticValueSource);

      try {
         this.theStaticValue = staticValueEvaluator.getStaticValue(this, this.properties);
      } catch (Exception var4) {
         this.error("Error executing <staticValue> " + var4);
      }

      this.nextValueEvalutaor = NextValueTemplate.instance(this.getNodeInfo(), this.formulaSource);
      this.nextValueEvalutaor.initialize(this.theStaticValue, this);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO fvdto) throws Exception {
      this.nextValueEvalutaor.getValue(rng, fvdto, gc);
   }

   public Object getStaticValue() {
      return this.theStaticValue;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, Integer.MAX_VALUE);
      this.setDistributionRequired(false);
      this.addNodeParser(new TemplateGenerator.TemplateParser(true, true, this));
      this.addNodeParser(new TemplateGenerator.StaticValuesNodeParser(false, true, this));
   }

   private static class StaticTester extends StaticValueEvaluatorTemplate {
      @Override
      public Object getStaticValue(Generator parent, PropertiesWrapper property) throws Exception {
         return null;
      }
   }

   private class StaticValuesNodeParser extends AbstractParser<Generator> {
      private boolean unlockFullAccess = true;

      public StaticValuesNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(
            required,
            used,
            "staticValue",
            parent,
            "here you can specify static values to be available to use. Example: <staticValue>new int{1,2,3,4,5}</staticValue>"
         );
         this.addSubAttrParser(new BooleanParser(false, true, "unlockFullAccess", "omits complexity restriction", null) {
            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               StaticValuesNodeParser.this.unlockFullAccess = theParsedValue;
            }
         });
      }

      @Override
      protected void parse(Node node) throws XmlException {
         if ((node == null || node.getTextContent() == null) && this.isRequired()) {
            this.error(" must not be empty.");
         } else {
            String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
            if (!this.unlockFullAccess) {
               int last = text.indexOf(59);
               if (last > -1) {
                  if (last > 0) {
                     last--;
                  }

                  text = text.substring(0, last);
                  TemplateGenerator.log
                     .warn(
                        "COMPLEXITY_RESTRICTION active in:"
                           + XMLUtil.getXmlNodePath(node)
                           + ".\n\tchar ';' is prohibited. To enter constructs like: <"
                           + "staticValue"
                           + ">1; int tmp = gc.getID(); result= 10 % tmp + tmp</"
                           + "staticValue"
                           + "> disable restriction with: <"
                           + "staticValue"
                           + " unlockFullAccess=\"true\"> "
                     );
               }
            }

            try {
               TemplateGenerator.this.staticValueSource = StaticHelper.stripAllDollarWrapers(text, " property.get(\"", "\") ");
            } catch (ParseException var4) {
               this.error(var4.getMessage());
            }
         }
      }
   }

   private class TemplateParser extends AbstractParser<Element> {
      public TemplateParser(boolean isRequired, boolean isUsed, Element output) throws ConfigurationException {
         super(isRequired, isUsed, "getValue", output, "Template for output formating.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         TemplateGenerator.this.formulaSource = text;
      }
   }

   private static class Tester extends NextValueTemplate {
      @Override
      public void getValue(AbstractPDGFRandom rng, FieldValueDTO fvdto, GenerationContext gc) throws Exception {
      }

      private class TemplateTester extends NextValueTemplate {
         @Override
         public void getValue(AbstractPDGFRandom rng, FieldValueDTO fvdto, GenerationContext gc) throws Exception {
         }
      }
   }
}
