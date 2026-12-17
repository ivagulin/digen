package pdgf.generator;

import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class PrePostfixGenerator extends Generator {
   private final String NODE_PARSER_prefix = "prefix";
   private final String NODE_PARSER_postfix = "postfix";
   private String prefix = null;
   private String postfix = null;
   private StringBuilder buf = new StringBuilder();
   private int bufferOffset;
   private boolean appendPostfix;

   public PrePostfixGenerator() throws ConfigurationException {
      super("Pre- or postfixes a generated value with a static string");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.prefix != null) {
         this.buf.append(this.prefix);
         this.bufferOffset = this.buf.length();
      }

      this.appendPostfix = this.postfix != null;
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      StringBuilder buf = this.buf;
      buf.setLength(this.bufferOffset);
      buf.append(currentFieldValue.getValue());
      if (this.appendPostfix) {
         buf.append(this.postfix);
      }

      currentFieldValue.setValue(buf.toString());
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new PrePostfixGenerator.PrefixNodeParser(false, true, this));
      this.addNodeParser(new PrePostfixGenerator.PostfixNodeParser(false, true, this));
   }

   private class PostfixNodeParser extends AbstractParser {
      public PostfixNodeParser(boolean required, boolean used, PrePostfixGenerator parent) throws ConfigurationException {
         super(required, used, "postfix", parent, "Sets the postfix");
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         PrePostfixGenerator.this.postfix = node.getTextContent();
      }
   }

   private class PrefixNodeParser extends AbstractParser {
      public PrefixNodeParser(boolean required, boolean used, PrePostfixGenerator parent) throws ConfigurationException {
         super(required, used, "prefix", parent, "Sets the prefix");
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         PrePostfixGenerator.this.prefix = node.getTextContent();
      }
   }
}
