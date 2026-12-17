package pdgf.generator;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.LongParser;
import pdgf.plugin.AbstractPDGFRandom;

public class AddRandomSecondsGenerator extends DateTimeGenerator {
   public static final String NODE_PARSER_min = "min";
   public static final String NODE_PARSER_min_desc = "minimum value of seconds to add";
   public static final String NODE_PARSER_max = "max";
   public static final String NODE_PARSER_max_desc = "maximum value of seconds to add";
   private static final String GENERATOR_AddRandomSeconds_desc = String.format(
      "Adds a random number (between [%s, %s] parameters) of seconds to a date retrieved by a reference.", "min", "max"
   );
   private long range;
   private long minInMilliseconds;
   private long maxInMilliseconds;
   private Reference sourceFieldReference;
   private long min = 0L;
   private long max = 0L;

   public AddRandomSecondsGenerator() throws ConfigurationException {
      super(GENERATOR_AddRandomSeconds_desc);
   }

   @Override
   public synchronized void initialize(int workers) throws ConfigurationException, XmlException {
      Controller.getInstance().getDataGenerator().registerMemoryAllocator(this);
      this.myParentTable = this.getParentField().getParent();
      this.minInMilliseconds = this.getMin() * 1000L;
      this.maxInMilliseconds = this.getMax() * 1000L;
      this.range = this.maxInMilliseconds - this.minInMilliseconds + 1L;
      this.sourceFieldReference = this.getReference(0);
      if (!this.sourceFieldReference.isIntraTupelReference()) {
         this.error(
            ((ReferenceIMPL)this.sourceFieldReference).getXmlNode(),
            " reference points to an foreign table. You must only specify fields of Table: '" + this.getParentField().getParent().getName() + "'"
         );
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws XmlException {
      this.sourceFieldReference.getReferencedValue(gc.getID(), gc.getUpdateID(), gc, currentFieldValue);
      Object tmp = currentFieldValue.getPlainValue();
      if (tmp instanceof Number) {
         long currentDate = ((Number)tmp).longValue() + this.getRandomSample(this.minInMilliseconds, this.maxInMilliseconds, rng);
         currentFieldValue.setBothValues(this.dfValue.setValue(currentDate));
      } else {
         this.notANumberError();
      }
   }

   private void notANumberError() throws XmlException {
      this.error("Reference " + this.sourceFieldReference + " did not contain a Number");
   }

   public void setMin(long value) {
      this.min = value;
   }

   public long getMin() {
      return this.min;
   }

   public void setMax(long value) {
      this.max = value;
   }

   public long getMax() {
      return this.max;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      super.initStage0_configParsers();
      this.setReferencesUsed(1, 1);
      this.addNodeParser(new LongParser(Long.MIN_VALUE, Long.MAX_VALUE, true, true, "min", "minimum value of seconds to add", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            AddRandomSecondsGenerator.this.setMin(theParsedValue);
         }
      });
      this.addNodeParser(new LongParser(Long.MIN_VALUE, Long.MAX_VALUE, true, true, "max", "maximum value of seconds to add", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            AddRandomSecondsGenerator.this.setMax(theParsedValue);
         }
      });
      this.getNodeParser("startDate").setRequired(false);
      this.getNodeParser("endDate").setRequired(false);
   }
}
