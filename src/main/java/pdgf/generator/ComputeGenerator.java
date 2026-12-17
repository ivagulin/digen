package pdgf.generator;

import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class ComputeGenerator extends AbstractDecimalGenerator {
   private static final String NODE_PARSER_operator = "operator";
   private static final String NAN = "NAN";
   private char operator;

   public ComputeGenerator() throws ConfigurationException {
      super(
         "Supports basic arithmetic operations ( + - * / % ). Computes the (double) result of two sub generators using the specified operand. e.g generator[0] + generator[1]   or  generator[0] * generator[1] ..."
      );
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.getNumberOfSubGenerators() != 2) {
         this.error("A subgenerator is missing. Exactly two generators are needed to calculate something");
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws CycleException, Exception {
      this.runSubGenerator(0, rng, gc, currentFieldValue);
      Object generatedValue = currentFieldValue.getPlainValue();
      if (generatedValue instanceof Number) {
         double operandA = ((Number)generatedValue).doubleValue();
         this.runSubGenerator(1, rng, gc, currentFieldValue);
         generatedValue = currentFieldValue.getPlainValue();
         if (generatedValue instanceof Number) {
            double operandB = ((Number)generatedValue).doubleValue();
            double result;
            switch (this.operator) {
               case '%':
                  result = operandA % operandB;
                  break;
               case '&':
               case '\'':
               case '(':
               case ')':
               case ',':
               case '.':
               default:
                  currentFieldValue.setBothValues("NAN");
                  return;
               case '*':
                  result = operandA * operandB;
                  break;
               case '+':
                  result = operandA + operandB;
                  break;
               case '-':
                  result = operandA - operandB;
                  break;
               case '/':
                  result = operandA / operandB;
            }

            this.setResult(result, currentFieldValue);
         } else {
            currentFieldValue.setBothValues("NAN");
         }
      } else {
         currentFieldValue.setBothValues("NAN");
      }
   }

   @Override
   public void _initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(1, 1);
      this.addNodeParser(new ComputeGenerator.OperatorNodeParser(true, true, this));
   }

   private class OperatorNodeParser extends AbstractParser<Generator> {
      public OperatorNodeParser(boolean required, boolean used, Generator parent) throws ConfigurationException {
         super(required, used, "operator", parent, "The operator to use.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         if (node != null && node.getTextContent() != null) {
            ComputeGenerator.this.operator = node.getTextContent().charAt(0);
            if (ComputeGenerator.this.operator != '+'
               && ComputeGenerator.this.operator != '-'
               && ComputeGenerator.this.operator != '*'
               && ComputeGenerator.this.operator != '/'
               && ComputeGenerator.this.operator != '%') {
               this.error("Unknown operator: " + ComputeGenerator.this.operator);
            }
         } else if (this.isRequired()) {
            this.error(node, " must not be empty.");
         }
      }
   }
}
