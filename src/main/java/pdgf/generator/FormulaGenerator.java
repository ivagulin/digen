package pdgf.generator;

import java.text.ParseException;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.generator.template.FormulaEvaluatorTemplate;
import pdgf.generator.template.PropertiesWrapper;
import pdgf.generator.template.StaticValueEvaluatorTemplate;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.StaticHelper;

public class FormulaGenerator extends AbstractDecimalGenerator {
   private final Logger log = Logger.getLogger(FormulaGenerator.class);
   public static final String NODE_PARSER_formula = "formula";
   public static final String NODE_PARSER_staticValues = "staticValue";
   private static final String ATTR_PARSER_ignoreNonNumbers = "ignoreInvalidValues";
   private static final String ATTR_PARSER_ignoreNonNumbers_desc = "tells this generator to ignore invalid values from other generators. Instead of throwing an exception, the invalid value for generator[] is to:  Double.NaN";
   private boolean ignoreNonNumber = false;
   private static final String FORMULA_TEMPLATE_DEBUG_HELPER_CLASS = "public class FormulaEvaluatorTemplateTester extends\t pdgf.generator.FormulaGenerator.FormulaEvaluatorTemplate{\n public static void main(String[] args) {\n\t\tpdgf.util.random.PdgfDefaultRandom random = new pdgf.util.random.PdgfDefaultRandom(1L);\n\t\tpdgf.core.dataGenerator.beans.GenerationContext gc = new pdgf.core.dataGenerator.beans.GenerationContext();\n\t\tgc.set(10, 0, 10, 0);\n\t\tgc.setCurRow(5);\n\t\tnew FormulaEvaluatorTemplateTester().getValue(random, null, gc, null, null);\n\t}\n";
   private static final String StaticValue_TEMPLATE_DEBUG_HELPER_CLASS = "";
   private CompileableTemplateFactory templateFactory = CompileableTemplateFactory.instance();
   private Generator[] generators;
   private String formulaSource;
   private String staticValueSource = "null";
   protected FormulaEvaluatorTemplate formulaEvaluator;
   private StaticValueEvaluatorTemplate staticValueEvaluator;
   protected PropertiesWrapper properties;
   private boolean subGeneratorsPresent;
   protected int numberOfSubGens;

   public FormulaGenerator() throws ConfigurationException {
      super("Computes result by evaluating the specified formula. Can access child generators with generator[index].");
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      this.properties = new PropertiesWrapper(this.getProject().getXMLProperties());
      this.numberOfSubGens = this.getNumberOfSubGenerators();
      this.subGeneratorsPresent = this.numberOfSubGens > 0;

      String formulaSourceEvaluated;
      try {
         formulaSourceEvaluated = StaticHelper.replacePropertiesTermsWithValues(this.formulaSource, this.getProject());
      } catch (ParseException var5) {
         throw new XmlException(FormulaEvaluatorTemplate.getDebugTemplate(this.formulaSource, var5), var5);
      }

      this.formulaEvaluator = FormulaEvaluatorTemplate.instance(this.getNodeInfo(), formulaSourceEvaluated);
      this.staticValueEvaluator = StaticValueEvaluatorTemplate.instance(this.getNodeInfo(), this.staticValueSource);

      try {
         this.formulaEvaluator.staticValue = this.staticValueEvaluator.getStaticValue(this, this.properties);
      } catch (Exception var4) {
         this.error(this.getNodeParser("staticValue").getLastNode(), "Error evaluating the static value formula: ", var4);
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws CycleException, Exception {
      double[] operands = null;
      int numberOfSubGens = this.numberOfSubGens;
      if (numberOfSubGens > 0) {
         operands = new double[numberOfSubGens];

         for (int i = 0; i < numberOfSubGens; i++) {
            this.runSubGenerator(i, rng, gc, currentFieldValue);
            Object generatedValue = currentFieldValue.getPlainValue();
            operands[i] = this.toNumber(generatedValue, i);
         }
      }

      double result = this.formulaEvaluator.getValue(rng, this, gc, operands, this.properties);
      this.setResult(result, currentFieldValue);
   }

   protected double toNumber(Object generatedValue, int i) {
      if (generatedValue instanceof Number) {
         return ((Number)generatedValue).doubleValue();
      } else if (this.ignoreNonNumber) {
         return Double.NaN;
      } else {
         throw this.getInvalidNumberError(i, generatedValue, null);
      }
   }

   protected GenerationException getInvalidNumberError(int i, Object val, Exception e) {
      return new GenerationException(
         StaticHelper.getXmlNodePath(this)
            + ": Plain value of returned from sub generator["
            + i
            + "] was not a number. Value was: "
            + (val != null ? val.getClass().getName() : "")
            + " := "
            + val
            + "\nResponsible generator:"
            + XMLUtil.getXMLNodeLocation(this.getSubGenerators()[i].getXmlNode())
            + (e != null ? " Sub-Exception: " + e : "")
            + "\n"
      );
   }

   @Override
   protected void _initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, Integer.MAX_VALUE);
      this.addNodeParser(new FormulaGenerator.FormulaNodeParser(true, true, this));
      this.addNodeParser(new FormulaGenerator.StaticValuesNodeParser(false, true, this));
      this.addAttrParser(
         new BooleanParser(
            false,
            true,
            "ignoreInvalidValues",
            "tells this generator to ignore invalid values from other generators. Instead of throwing an exception, the invalid value for generator[] is to:  Double.NaN",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               FormulaGenerator.this.ignoreNonNumber = value;
            }
         }
      );
   }

   private static class Foo extends FormulaEvaluatorTemplate {
      @Override
      public double getValue(AbstractPDGFRandom random, Generator parent, GenerationContext gc, double[] generator, PropertiesWrapper property) {
         double result = 0.0;
         long min = 1L;
         long max = 5L;
         long sample = parent.getRandomSample(min, max, random);
         result = sample;
         return parent.getRandomSample(generator[0], generator[1], random);
      }
   }

   private class FormulaNodeParser extends AbstractParser<Generator> {
      private boolean unlockFullAccess = false;

      public FormulaNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "formula", parent, "The formula to evaluate. Example: (300 * ( generator[1] + 4 ))/ generator[0] ");
         this.addSubAttrParser(new BooleanParser(false, true, "unlockFullAccess", "omits complexity restriction", null) {
            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               FormulaNodeParser.this.unlockFullAccess = theParsedValue;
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
                  FormulaGenerator.this.log
                     .warn(
                        "COMPLEXITY_RESTRICTION active in:"
                           + XMLUtil.getXmlNodePath(node)
                           + ".\n\tchar ';' is prohibited. To enter constructs like: <"
                           + "formula"
                           + ">1; int tmp = gc.getID(); result= 10 % tmp + tmp</"
                           + "formula"
                           + "> disable restriction with: <"
                           + "formula"
                           + " unlockFullAccess=\"true\"> "
                     );
               }
            }

            FormulaGenerator.this.formulaSource = text;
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
                  FormulaGenerator.this.log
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
               FormulaGenerator.this.staticValueSource = StaticHelper.stripAllDollarWrapers(text, " property.get(\"", "\") ");
            } catch (ParseException var4) {
               this.error(var4.getMessage());
            }
         }
      }
   }
}
