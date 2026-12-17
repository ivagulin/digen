package pdgf.core.parser;

import java.text.ParseException;
import org.w3c.dom.DOMException;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class DoubleParser<Parent extends Element> extends AbstractParser<Parent> {
   private double value = Double.NaN;
   private double parserMin;
   private double parserMax;

   public double getParserMin() {
      return this.parserMin;
   }

   public void setParserMin(long parserMin) {
      this.parserMin = parserMin;
   }

   public double getParserMax() {
      return this.parserMax;
   }

   public void setParserMax(long parserMax) {
      this.parserMax = parserMax;
   }

   public DoubleParser(double min, double max, boolean isRequired, boolean isUsed, String nodeTag, String desc, Parent parent) throws ConfigurationException {
      super(isRequired, isUsed, nodeTag, parent, desc);
      this.parserMax = max;
      this.parserMin = min;
   }

   @Override
   protected void parse(Node node) throws XmlException {
      String text = node.getTextContent();
      boolean valid = false;
      double d = Double.NaN;
      if (text != null && !text.isEmpty()) {
         try {
            d = StaticHelper.parsePropertiesTerm(node.getTextContent(), this.getParserParent(), this.getParserParent().getProject().getXMLProperties());
            valid = true;
         } catch (DOMException var7) {
            this.error(node, var7.getMessage(), var7);
         } catch (ParseException var8) {
            this.error(node, var8.getMessage(), var8);
         }

         if (!valid || !StaticHelper.validateRange(this.parserMin, this.parserMax, d)) {
            StringBuilder errMsg = new StringBuilder();
            errMsg.append(XMLUtil.getXmlNodePath(node));
            errMsg.append("" + StaticHelper.d("YB34uKU5rWR5JPuV30B3sDB8r/01GO4BDwLTu/qCg9iVt80EvcRLRSPPwymksjKjwDQ=") + "");
            errMsg.append(this.parserMin);
            errMsg.append("" + StaticHelper.d("N7lQrQcQ4JfphQ==") + "");
            errMsg.append(this.parserMax);
            errMsg.append("" + StaticHelper.d("bPo2d4zlyk3ZeRRNbvJVKSToicU6ng==") + "");
            errMsg.append(d).append("" + StaticHelper.d("iNY8nB9eJegxI8JR02O/3AXQ5eM=") + "").append(text);
            throw new XmlException(errMsg.toString());
         }
      } else if (this.isRequired()) {
         StringBuilder errMsg = new StringBuilder();
         errMsg.append("" + StaticHelper.d("ou/oyfTxNENv0hwLA8TYok09BvbZwLpIS2JDvFfXTYlc+emiO8NzsZ2vWg==") + "");
         errMsg.append(node.getNodeName());
         errMsg.append("" + StaticHelper.d("JYh+n8SI+XKvK5Ws5g==") + "");
         errMsg.append(node.getNodeName());
         errMsg.append('>');
         this.error(node, errMsg.toString());
      }

      this.setParsedValue(d);
   }

   private void setParsedValue(double value) {
      this.value = value;
   }

   public double getParsedValue() {
      return this.value;
   }

   @Override
   public void retrieveParsedValues() throws XmlException, ConfigurationException {
      this.retrieveParsedValues(this.getParsedValue());
   }

   public abstract void retrieveParsedValues(double var1) throws XmlException, ConfigurationException;
}
