package pdgf.generator;

import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.AppendableCacheAware;
import pdgf.util.io.generator.DoubleWriteable;
import pdgf.util.io.generator.LongWriteable;
import pdgf.util.io.generator.Writeable;
import pdgf.util.io.generator.WriteableLong;

public class RandomValueXY extends Generator {
   public static final int TYPE_IS_STRING = 0;
   public static final int TYPE_IS_LONG = 1;
   public static final String NODE_PARSER_X = "x";
   public static final String NODE_PARSER_Y = "y";
   public static final String NODE_PARSER_CacheLastValue = "cacheLastValue";
   private boolean cache = false;
   private long x;
   private long y;
   private int decimalPlaces = Integer.MIN_VALUE;
   private long range;
   private boolean useDecimalPlaces;
   private int pow10DecimalPlaces;
   private final LongWriteable longValue = new LongWriteable();
   private final DoubleWriteable doubleValue = new DoubleWriteable();
   private RandomValueXY.LongToDoubleFormatWriteable decimalPlaceValue;

   public RandomValueXY() throws ConfigurationException {
      super(
         "The notation random value [x .. y] represents a random value between x and y inclusively, with a mean of (x+y)/2, and with the same number of digits of precision as shown. For example, [0.01 .. 100.00] has 10,000 unique values, whereas [1..100] has only 100 unique values."
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.range = this.y - this.x + 1L;
      this.useDecimalPlaces = this.decimalPlaces > 0;
      if (this.useDecimalPlaces) {
         this.pow10DecimalPlaces = NumberUtils.pow(10, this.decimalPlaces);
         this.decimalPlaceValue = new RandomValueXY.LongToDoubleFormatWriteable(this.decimalPlaces);
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      long randValue = this.getRandomSample(this.x, this.y, rng);
      if (this.useDecimalPlaces) {
         currentFieldValue.setBothValues(this.decimalPlaceValue.setValue(randValue));
      } else {
         currentFieldValue.setBothValues(this.longValue.setValue(randValue));
      }
   }

   public int getDecimalPlaces() {
      return this.decimalPlaces;
   }

   public void setDecimalPlaces(int decimalPlaces) {
      this.decimalPlaces = decimalPlaces;
   }

   public void setX_I(long x_I) {
      this.x = x_I;
   }

   public long getX_I() {
      return this.x;
   }

   public void setY_I(long y_I) {
      this.y = y_I;
   }

   public long getY_I() {
      return this.y;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new RandomValueXY.XNodeParser(true, true, this));
      this.addNodeParser(new RandomValueXY.YNodeParser(true, true, this));
   }

   public static class LongToDoubleFormatWriteable
      extends Number
      implements AppendableCacheAware,
      WriteableLong,
      Comparable<RandomValueXY.LongToDoubleFormatWriteable> {
      long value;
      private String valueToString;
      private double pow10DecimalPlaces_d;
      private int decimalPlaces;
      private int pow10DecimalPlaces_i;
      private float pow10DecimalPlaces_f;

      public LongToDoubleFormatWriteable(int decimalPlaces) {
         this.decimalPlaces = decimalPlaces;
         this.pow10DecimalPlaces_i = NumberUtils.pow(10, decimalPlaces);
         this.pow10DecimalPlaces_d = this.pow10DecimalPlaces_i;
         this.pow10DecimalPlaces_f = this.pow10DecimalPlaces_i;
      }

      public RandomValueXY.LongToDoubleFormatWriteable setValue(double value) {
         this.value = (long)(value * this.pow10DecimalPlaces_d);
         this.valueToString = null;
         return this;
      }

      public RandomValueXY.LongToDoubleFormatWriteable setValue(long value) {
         this.value = value;
         this.valueToString = null;
         return this;
      }

      @Override
      public int intValue() {
         return (int)this.value / this.pow10DecimalPlaces_i;
      }

      @Override
      public long longValue() {
         return this.value / this.pow10DecimalPlaces_i;
      }

      @Override
      public float floatValue() {
         return (float)this.value / this.pow10DecimalPlaces_f;
      }

      @Override
      public double doubleValue() {
         return this.value / this.pow10DecimalPlaces_d;
      }

      @Override
      public boolean equals(Object obj) {
         return obj instanceof Number ? this.value == ((Number)obj).doubleValue() : false;
      }

      @Override
      public int hashCode() {
         long bits = Double.doubleToLongBits(this.value);
         return (int)(bits ^ bits >>> 32);
      }

      public int compareTo(RandomValueXY.LongToDoubleFormatWriteable o) {
         return this.compare(this.value, o.value);
      }

      public int compare(double x, double y) {
         return x < y ? -1 : (x == y ? 0 : 1);
      }

      @Override
      public String toString() {
         if (this.valueToString == null) {
            this.valueToString = this.__toString();
         }

         return this.valueToString;
      }

      private String __toString() {
         return this.decimalPlaces <= 0 ? Long.toString(this.value) : new String(NumberUtils.longToNumberWithDecimalPlaces(this.value, this.decimalPlaces));
      }

      @Override
      public void toString(AppendableCache a) {
         a.append(this.toString());
      }

      @Override
      public Writeable clone() throws CloneNotSupportedException {
         return (Writeable)super.clone();
      }
   }

   private class XNodeParser extends AbstractParser<Element> {
      public XNodeParser(boolean req, boolean used, RandomValueXY randomValueXY) throws ConfigurationException {
         super(
            req,
            used,
            "x",
            randomValueXY,
            "X part of [x .. y] represents a random value between x and y inclusively, with a mean of (x+y)/2, and with the same number of digits of precision as shown. For example, [0.01 .. 100.00] has 10,000 unique values"
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String tmp = node.getTextContent();
         if (tmp != null && !tmp.isEmpty()) {
            int pointLocation = tmp.indexOf(46);
            if (pointLocation == -1) {
               RandomValueXY.this.setX_I(StaticHelper.getXMLNodeTextContentAsLong(node, Long.MIN_VALUE, Long.MAX_VALUE, this.getParserParent()));
            } else {
               RandomValueXY.this.decimalPlaces = Math.max(RandomValueXY.this.decimalPlaces, tmp.length() - pointLocation - 1);

               try {
                  RandomValueXY.this.setX_I(Long.parseLong(tmp.substring(0, pointLocation) + tmp.substring(pointLocation + 1, tmp.length())));
               } catch (NumberFormatException var6) {
                  StringBuilder errMsg = new StringBuilder();
                  errMsg.append(RandomValueXY.this.getNodeInfo());
                  errMsg.append('<');
                  errMsg.append(this.getName());
                  errMsg.append(">  must be a number between: ");
                  errMsg.append(Long.MIN_VALUE);
                  errMsg.append(" and ");
                  errMsg.append(Long.MAX_VALUE);
                  errMsg.append("\n Value was: ");
                  errMsg.append(node.getNodeValue());
                  throw new XmlException(errMsg.toString());
               }
            }
         } else if (this.isRequired()) {
            throw new XmlException(RandomValueXY.this.getNodeInfo() + "<" + this.getName() + "> must not be empty.");
         }
      }
   }

   private class YNodeParser extends AbstractParser<Element> {
      public YNodeParser(boolean b, boolean used, RandomValueXY randomValueXY) throws ConfigurationException {
         super(
            b,
            used,
            "y",
            randomValueXY,
            "Y part of [x .. y] represents a random value between x and y inclusively, with a mean of (x+y)/2, and with the same number of digits of precision as shown. For example, [0.01 .. 100.00] has 10,000 unique values"
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String tmp = node.getTextContent();
         if (tmp != null && !tmp.isEmpty()) {
            int pointLocation = tmp.indexOf(46);
            if (pointLocation == -1) {
               RandomValueXY.this.setY_I(StaticHelper.getXMLNodeTextContentAsLong(node, Long.MIN_VALUE, Long.MAX_VALUE, this.getParserParent()));
            } else {
               RandomValueXY.this.decimalPlaces = Math.max(RandomValueXY.this.decimalPlaces, tmp.length() - pointLocation - 1);

               try {
                  RandomValueXY.this.setY_I(Long.parseLong(tmp.substring(0, pointLocation) + tmp.substring(pointLocation + 1, tmp.length())));
               } catch (NumberFormatException var6) {
                  StringBuilder errMsg = new StringBuilder();
                  errMsg.append(RandomValueXY.this.getNodeInfo());
                  errMsg.append('<');
                  errMsg.append(this.getName());
                  errMsg.append(">  must be a number between: ");
                  errMsg.append(Long.MIN_VALUE);
                  errMsg.append(" and ");
                  errMsg.append(Long.MAX_VALUE);
                  errMsg.append("\n Value was: ");
                  errMsg.append(node.getNodeValue());
                  throw new XmlException(errMsg.toString());
               }
            }
         } else if (this.isRequired()) {
            throw new XmlException(RandomValueXY.this.getNodeInfo() + "<" + this.getName() + "> must not be empty.");
         }
      }
   }
}
