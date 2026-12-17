package pdgf.core.parser;

import java.text.ParseException;
import org.w3c.dom.DOMException;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class LongParser<Parent extends Element> extends AbstractParser<Parent> {
   private static final long serialVersionUID = -55864408339955439L;
   protected long paredLongValue = -2147483648L;
   private long parserMin;
   private long parserMax;

   public long getParserMin() {
      return this.parserMin;
   }

   public void setParserMin(long parserMin) {
      this.parserMin = parserMin;
   }

   public long getParserMax() {
      return this.parserMax;
   }

   public void setParserMax(long parserMax) {
      this.parserMax = parserMax;
   }

   public LongParser(long min, long max, boolean isRequired, boolean isUsed, String nodeTag, String desc, Parent parent) throws ConfigurationException {
      super(isRequired, isUsed, nodeTag, parent, desc);
      this.parserMax = max;
      this.parserMin = min;
   }

   @Override
   protected void parse(Node node) throws XmlException {
      long l = -2147483648L;
      String text = node.getTextContent();
      boolean valid = false;
      if (text != null && !text.isEmpty()) {
         try {
            l = parseStringToLong(text, this.getParserParent());
            valid = true;
         } catch (DOMException var7) {
            this.error(node, var7.getMessage(), var7);
         } catch (ParseException var8) {
            this.error(node, var8.getMessage(), var8);
         }

         if (!StaticHelper.validateRange(this.parserMin, this.parserMax, l)) {
            StringBuilder errMsg = new StringBuilder();
            errMsg.append(XMLUtil.getXmlNodePath(node));
            errMsg.append("" + StaticHelper.d("4uihLv7dvrDhHyz64dkke36M5TwN9CGbUrgMXuw26deyW88++2g9jgvP58aIoxIZ/yA=") + "");
            errMsg.append(this.parserMin);
            errMsg.append("" + StaticHelper.d("4QQVXasgSXcWmQ==") + "");
            errMsg.append(this.parserMax);
            errMsg.append("" + StaticHelper.d("sN+qZBg4Wz4HqNFMpKmIMUBPSvGwyw==") + "");
            errMsg.append(l);
            throw new XmlException(errMsg.toString());
         }
      } else if (this.isRequired()) {
         StringBuilder errMsg = new StringBuilder();
         errMsg.append("" + StaticHelper.d("Wx99w9Tq3Suhpb7oHMR1qrYRLh4z3Wwl4HSe+Ga234al1/ZfJlaz5SGEAeYdCL0FIWwJHdT0") + "")
            .append(this.parserMin)
            .append("" + StaticHelper.d("Tzrd5UCaybEJgw==") + "")
            .append(this.parserMax)
            .append("" + StaticHelper.d("fvnrPdnVNDMi15zybw6TBjq+TpQ=") + "");
         errMsg.append(node.getNodeName());
         errMsg.append("" + StaticHelper.d("6/ZoePt0WznV/qP1AQ==") + "");
         errMsg.append(node.getNodeName());
         errMsg.append("" + StaticHelper.d("jEZXox+KMhnBxJS96VVW/1W6Xt7nTA==") + "").append(l);
         this.error(node, errMsg.toString());
      }

      this.setParsedValue(l);
   }

   public static long parseStringToLong(String text, Element parent) throws ParseException {
      return (long)Math.floor(StaticHelper.parsePropertiesTerm(text, parent, parent.getProject().getXMLProperties()));
   }

   public void setParsedValue(long value) {
      this.paredLongValue = value;
   }

   public long getParsedValue() {
      return this.paredLongValue;
   }

   @Override
   public void retrieveParsedValues() throws XmlException, ConfigurationException {
      this.retrieveParsedValues(this.getParsedValue());
   }

   public abstract void retrieveParsedValues(long var1) throws XmlException, ConfigurationException;
}
