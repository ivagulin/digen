package pdgf.generator;

import java.text.ParseException;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.NamedGeneratorNodeParser;
import pdgf.generator.template.IFFormulaEvaluatorTemplate;
import pdgf.generator.template.PropertiesWrapper;
import pdgf.generator.template.StaticValueEvaluatorTemplate;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public class IFGenerator extends Generator {
   private static final Logger log = Logger.getLogger(IFGenerator.class);
   private static final String NODE_PARSER_IF = "if";
   private static final String NODE_PARSER_THEN = "then";
   private static final String NODE_PARSER_ELSE = "else";
   public static final String NODE_PARSER_staticValues = "staticValue";
   private String formulaSource;
   private IFFormulaEvaluatorTemplate formulaEvaluator;
   private PropertiesWrapper properties;
   private boolean subGeneratorsPresent;
   private Generator elseGenerator = null;
   private Generator thenGenerator = null;
   private Generator.LastValueCache localGenCache;
   private Generator.LastValueCache thenGeneratorGenCache;
   private Generator.LastValueCache elseGeneratorGenCache;
   private Generator[] generators;
   private String staticValueSource;
   private StaticValueEvaluatorTemplate staticValueEvaluator;
   private Object[] operands;

   public IFGenerator() throws ConfigurationException {
      super("Generates a value based on the output of another generator.");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      this.generators = this.getSubGenerators();
      this.subGeneratorsPresent = this.generators != null;
      this.properties = new PropertiesWrapper(this.getProject().getXMLProperties());
      this.elseGeneratorGenCache = this.elseGenerator.getLastValueCache();
      this.thenGeneratorGenCache = this.thenGenerator.getLastValueCache();
      this.localGenCache = this.getLastValueCache();
      this.operands = new Object[this.generators.length];
      this.staticValueEvaluator = StaticValueEvaluatorTemplate.instance(this.getNodeInfo(), this.staticValueSource);
      Object theStaticValue = null;

      try {
         theStaticValue = this.staticValueEvaluator.getStaticValue(this, this.properties);
      } catch (Exception var6) {
         this.error("Error executing <staticValue> " + var6);
      }

      String formulaSourceEvaluated;
      try {
         formulaSourceEvaluated = StaticHelper.replacePropertiesTermsWithValues(this.formulaSource, this.getProject());
      } catch (ParseException var5) {
         throw new XmlException(IFFormulaEvaluatorTemplate.getDebugTemplate(this.formulaSource, var5), var5);
      }

      this.formulaEvaluator = IFFormulaEvaluatorTemplate.instance(this.getNodeInfo(), formulaSourceEvaluated);
      this.formulaEvaluator.configure(this, this.properties, theStaticValue);
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      Object[] operands = this.operands;
      if (this.subGeneratorsPresent) {
         Generator[] generators = this.generators;
         int len = generators.length;

         for (int i = 0; i < len; i++) {
            this.runSubGenerator(generators[i], rng, gc, currentFieldValue);
            operands[i] = currentFieldValue.getValue();
         }
      }

      if (this.formulaEvaluator.getValue(rng, gc, operands)) {
         this.runSubGenerator(this.thenGenerator, rng, gc, currentFieldValue);
      } else {
         this.runSubGenerator(this.elseGenerator, rng, gc, currentFieldValue);
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, Integer.MAX_VALUE);
      this.addNodeParser(new IFGenerator.IFFormulaNodeParser(true, true, this));
      this.addNodeParser(new IFGenerator.StaticValuesNodeParser(false, true, this));
      this.addNodeParser(new NamedGeneratorNodeParser(true, true, "then", "Contains generator node to execute if <then> formula evaluates to TRUE", this) {
         @Override
         public void retrieveParsedValue(Generator parsedGen) {
            IFGenerator.this.thenGenerator = parsedGen;
         }
      });
      this.addNodeParser(new NamedGeneratorNodeParser(true, true, "else", "Contains generator node to execute if <else> formula evaluates to FALSE", this) {
         @Override
         public void retrieveParsedValue(Generator parsedGen) {
            IFGenerator.this.elseGenerator = parsedGen;
         }
      });
   }

   private class IFFormulaNodeParser extends AbstractParser<Generator> {
      private boolean unlockFullAccess = true;

      public IFFormulaNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "if", parent, "The formula to evaluate. Example: (300 * ( generator[1] + 4 ))/ generator[0] ");
         this.addSubAttrParser(new BooleanParser(false, true, "unlockFullAccess", "override complexity restrictions", parent) {
            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               IFFormulaNodeParser.this.unlockFullAccess = theParsedValue;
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
                  IFGenerator.log
                     .warn(
                        "COMPLEXITY_RESTRICTION active in:"
                           + XMLUtil.getXmlNodePath(node)
                           + ".\n\tchar ';' at pos "
                           + last
                           + " is prohibited in: "
                           + text
                           + "\n. To enter constructs like: <"
                           + "if"
                           + ">true; int tmp = gc.getID(); result= (10 % tmp + tmp) < 5 </"
                           + "if"
                           + "> disable restriction with: <"
                           + "if"
                           + " unlockFullAccess=\"true\"> "
                     );
               }
            }

            IFGenerator.this.formulaSource = text;
         }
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
                  IFGenerator.log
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
               IFGenerator.this.staticValueSource = StaticHelper.stripAllDollarWrapers(text, " property.get(\"", "\") ");
            } catch (ParseException var4) {
               this.error(var4.getMessage());
            }

            IFGenerator.this.formulaSource = text;
         }
      }
   }
}
