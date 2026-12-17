package pdgf.core.parser;

import java.text.ParseException;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class BooleanParser<Parent extends Element> extends AbstractParser<Parent> {
   protected boolean parsedBooleanValue = false;

   public BooleanParser(boolean required, boolean used, String nodeTag, String desc, Parent parent) throws ConfigurationException {
      super(required, used, nodeTag, parent, desc);
   }

   @Override
   protected void parse(Node node) throws XmlException {
      String nodeText = null;
      if (node != null && (nodeText = node.getTextContent()) != null && !nodeText.isEmpty()) {
         if (!nodeText.equalsIgnoreCase("" + StaticHelper.d("t7mdxzxUcd4/NV+vRw==") + "") && (nodeText.length() != 1 || nodeText.charAt(0) != '0')) {
            if (!nodeText.equalsIgnoreCase("" + StaticHelper.d("2Mdybm7Wqp5vAOVu") + "") && (nodeText.length() != 1 || nodeText.charAt(0) != '1')) {
               try {
                  this.parsedBooleanValue = StaticHelper.parsePropertiesTerm(
                        nodeText, this.getParserParent(), this.getParserParent().getProject().getXMLProperties()
                     )
                     == 1.0;
               } catch (ParseException var4) {
                  this.error(
                     ""
                        + StaticHelper.d("W5e6VtklZwjvCyO9ITLsvGeRdZFqUiXulIRTC4Nr5JPgCkFevsWnRM+Eh6Xfy/lvrqA=")
                        + ""
                        + nodeText
                        + ""
                        + StaticHelper.d("GGtCflLe1Ihx8F8=")
                        + ""
                        + var4.getMessage()
                  );
               }
            } else {
               this.parsedBooleanValue = true;
            }
         } else {
            this.parsedBooleanValue = false;
         }
      } else if (this.isRequired()) {
         this.error(node, "" + StaticHelper.d("rLola6gfAyJsiVUCOgOHSzuv9WDetcZDmhFp") + "");
      }
   }

   public boolean getParsedValue() {
      return this.parsedBooleanValue;
   }

   @Override
   public void retrieveParsedValues() throws XmlException, ConfigurationException {
      this.retrieveParsedValues(this.getParsedValue());
   }

   public abstract void retrieveParsedValues(boolean var1) throws XmlException, ConfigurationException;

   @Override
   public String[] getAllowedValues() {
      return new String[]{Boolean.toString(true), Boolean.toString(false), "" + StaticHelper.d("4KBsOLPiLQ4l") + "", "" + StaticHelper.d("aUwdUmmS3d/v") + ""};
   }
}
