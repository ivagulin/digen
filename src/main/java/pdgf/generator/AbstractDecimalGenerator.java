package pdgf.generator;

import java.math.RoundingMode;
import java.util.Arrays;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.io.generator.DoubleFormaterWriteable;
import pdgf.util.io.generator.DoubleWriteable;
import pdgf.util.io.generator.Writeable;

public abstract class AbstractDecimalGenerator extends Generator {
   private static final boolean DOUBLE_TO_SCALED_LONG = true;
   public static final String NODE_PARSER_decimalPlaces = "decimalPlaces";
   public static final String NODE_PARSER_decimalPlaces_desc = "Used to format the calculation result. Example: calculation result 3.644345345;  decimalPlaces=3;  formated result -> 3.642";
   public static final String NODE_PARSER_roundPlainValue_desc = "Do rounding to specified 'decimalPlaces' on generated value. If false: retain full precision. Generators using this generators output (e.g. by reference or another ComputeGenerator) will work with the full precision value. If true, other generators will work with the rounded value. Only available if 'decimalPlaces' parameter is specified.";
   public static final String NODE_PARSER_operator = "operator";
   public static final String NODE_PARSER_roundPlainValue = "roundPlainValue";
   public static final String NAN = "NAN";
   public static final String NODE_PARSER_roundPlainValue_roundingMode = "roundingMode";
   private int decimalPlaces;
   RandomValueXY.LongToDoubleFormatWriteable ltdfw;
   private DoubleFormaterWriteable formatedDoubleValue = null;
   private final DoubleWriteable unformatedDoubleValue = new DoubleWriteable();
   private boolean formatDoubleValue = false;
   private boolean roundPlainValue = true;
   private RoundingMode roundingMode = Constants.DEFAULT_ROUNDING_MODE;

   public AbstractDecimalGenerator(String description) throws ConfigurationException {
      super(description);
   }

   protected void setResult(double numberResult, FieldValueDTO currentFieldValue) {
      Writeable result;
      if (this.isFormatDoubleValue()) {
         if (this.isRoundPlainValue()) {
            int decimalPlaces = this.getDecimalPlaces();
            RoundingMode roundingMode = this.getRoundingMode();
            result = this.ltdfw.setValue(NumberUtils.doubleToScaledLongFast(numberResult, decimalPlaces, roundingMode));
         } else {
            result = this.getFormatedWriteable().setValue(numberResult);
         }
      } else {
         result = this.getUnFormatedWriteable().setValue(numberResult);
      }

      currentFieldValue.setBothValues(result);
   }

   public boolean isFormatDoubleValue() {
      return this.formatDoubleValue;
   }

   public int getDecimalPlaces() {
      return this.decimalPlaces;
   }

   public void setDecimalPlaces(int decimalPlaces) {
      this.decimalPlaces = decimalPlaces;
      this.formatDoubleValue = true;
      this.setFormatedWriteable(DoubleFormaterWriteable.getDoubleFormater(decimalPlaces, this.getRoundingMode()));
      this.ltdfw = new RandomValueXY.LongToDoubleFormatWriteable(decimalPlaces);
   }

   public void setFormatedWriteable(DoubleFormaterWriteable doubleFormater) {
      this.formatedDoubleValue = doubleFormater;
   }

   public DoubleFormaterWriteable getFormatedWriteable() {
      return this.formatedDoubleValue;
   }

   public DoubleWriteable getUnFormatedWriteable() {
      return this.unformatedDoubleValue;
   }

   public void setRoundingMode(RoundingMode rm) {
      this.roundingMode = rm;
   }

   public RoundingMode getRoundingMode() {
      return this.roundingMode;
   }

   public void setRoundPlainValue(boolean roundPlainValue) {
      this.roundPlainValue = roundPlainValue;
   }

   public boolean isRoundPlainValue() {
      return this.roundPlainValue;
   }

   @Override
   protected final void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new AbstractDecimalGenerator.DecimalPlacesParser(this));
      this._initStage0_configParsers();
   }

   protected abstract void _initStage0_configParsers() throws ConfigurationException;

   public class DecimalPlacesParser extends LongParser<AbstractDecimalGenerator> {
      public DecimalPlacesParser(AbstractDecimalGenerator parent) throws ConfigurationException {
         this(
            0L,
            2147483647L,
            false,
            true,
            "decimalPlaces",
            "number of decimal places of output. Example: places=2 -> output: 3.64; places=3 -> 3.642. Default: noLimit",
            parent
         );
      }

      public DecimalPlacesParser(long min, long max, boolean isRequired, boolean isUsed, String nodeTag, String desc, AbstractDecimalGenerator parent) throws ConfigurationException {
         super(min, max, isRequired, isUsed, nodeTag, desc, parent);
         AbstractParser roundPlainValueParser = new BooleanParser<AbstractDecimalGenerator>(
            false,
            true,
            "roundPlainValue",
            "Do rounding of generated double. if decimalPlaces attribute is specified. Default rounding mode is: "
               + Constants.DEFAULT_ROUNDING_MODE
               + ". Default for '"
               + "roundPlainValue"
               + "' is:"
               + AbstractDecimalGenerator.this.roundPlainValue,
            parent
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               this.getParserParent().setRoundPlainValue(value);
            }
         };
         AbstractParser roundingModeParser = new StringParser<AbstractDecimalGenerator>(
            false,
            true,
            "roundingMode",
            "Set rounding mode.  Default rounding mode is: "
               + Constants.DEFAULT_ROUNDING_MODE
               + " Possible values: "
               + Arrays.toString((Object[])RoundingMode.values()),
            parent
         ) {
            @Override
            public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
               try {
                  this.getParserParent().setRoundingMode(RoundingMode.valueOf(value));
               } catch (IllegalArgumentException var3) {
                  this.error(
                     "Rounding mode '"
                        + value
                        + "' does not exist. Default: '"
                        + Constants.DEFAULT_ROUNDING_MODE
                        + "'. Allowed values are: "
                        + Arrays.toString((Object[])this.getAllowedValues())
                  );
               }
            }

            private String[] calcAllowedVals() {
               RoundingMode[] r = RoundingMode.values();
               String[] rm = new String[r.length];

               for (int i = 0; i < rm.length; i++) {
                  rm[i] = r[i].name();
               }

               return rm;
            }

            @Override
            public String[] getAllowedValues() {
               return this.calcAllowedVals();
            }
         };
         this.addSubAttrParser(roundPlainValueParser);
         this.addSubAttrParser(roundingModeParser);
      }

      @Override
      public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
         this.getParserParent().setDecimalPlaces((int)value);
      }
   }
}
