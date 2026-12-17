package pdgf.core.parser;

import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public abstract class StringParser<Parent extends Element> extends AbstractParser<Parent> {
   private static final long serialVersionUID = 4672931748924731828L;
   private String text = null;

   public String getText() {
      return this.text;
   }

   public StringParser(boolean isRequired, boolean isUsed, String Node_PARSER_Name, String Node_PARSER_Name_description, Parent parent) throws ConfigurationException {
      super(isRequired, isUsed, Node_PARSER_Name, parent, Node_PARSER_Name_description);
   }

   @Override
   public void parse(Node node) throws XmlException {
      this.text = node.getTextContent();
      if (this.text == null || this.text.isEmpty()) {
         this.text = "" + StaticHelper.d("3zDFo3pz3Uw=") + "";
         if (this.isRequired()) {
            this.error(
               node,
               (this.isAttrParser() ? "" + StaticHelper.d("nv/9t5/Qlmvr3Npgo2x8V4M=") + "" : "" + StaticHelper.d("yUOf+rdzI7I3qA+J") + "")
                  + ""
                  + StaticHelper.d("q3Gi+O+i0zLR")
                  + ""
                  + this.getName()
                  + ""
                  + StaticHelper.d("hEfIQMPDkXTgSJmSOlLqPtKvPY3eKGSIoUMIDW5JbBB2HS83o3JdZJjAeSdceao=")
                  + ""
            );
         }
      }
   }

   @Override
   public void retrieveParsedValues() throws XmlException, ConfigurationException {
      this.retrieveParsedValues(this.text);
   }

   public abstract void retrieveParsedValues(String var1) throws XmlException, ConfigurationException;
}
