package pdgf.generator;

import java.text.SimpleDateFormat;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.generator.DateFormaterWriteable;

public class FormatNumberAsDateGenerator extends Generator {
   private String outputDateFormatString;
   DateFormaterWriteable dfValue;

   public FormatNumberAsDateGenerator() throws ConfigurationException {
      super("Formats a number as date value");
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      long generatedNumber = 0L;
      Object val = currentFieldValue.getPlainValue();
      if (val instanceof Number) {
         generatedNumber = ((Number)val).longValue();
      } else {
         this.error("plainValue of subgenerator was not a number!");
      }

      currentFieldValue.setBothValues(this.dfValue.setValue(generatedNumber));
   }

   private void setOutputDateFormatString(String formatString) {
      this.outputDateFormatString = formatString;
      this.dfValue = DateFormaterWriteable.getDateFormater(new SimpleDateFormat(this.outputDateFormatString));
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new StringParser(true, true, "outputFormat", DateTimeGenerator.NODE_PARSER_outputFormat_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            FormatNumberAsDateGenerator.this.setOutputDateFormatString(value);
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
