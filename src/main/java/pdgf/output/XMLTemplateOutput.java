package pdgf.output;

import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;

public class XMLTemplateOutput extends FileOutputSkeleton {
   private static final Logger log = Logger.getLogger(XMLTemplateOutput.class);
   private static final String NODE_PARSER_TemplateParser = "template";
   private String template_source = null;

   public XMLTemplateOutput() throws ConfigurationException {
      super(
         "Simplistic template based output. Just specify a xml template string and insert generated fields using format specifiers. http://docs.oracle.com/javase/7/docs/api/java/util/Formatter.html. Example:<customer id=\"%s\">\\n\t  <name>\\n\t\t<first>%s</first>\\n\t    <last>%s</last>\\n\t  </name>\\n\t  <age>%d</age>\\n\t </customer>\\n"
      );
   }

   @Override
   protected void initialize_(int workerCount) throws XmlException {
   }

   @Override
   protected void assembleLine(RowDataDTO r, AppendableCache encodingCharLineCache, int threadID) {
      FieldValueDTO[] fieldvalues = r.getFieldValuesList();
      String formatedString = String.format(this.template_source, fieldvalues);
      encodingCharLineCache.append(formatedString);
      encodingCharLineCache.append(NEW_LINE);
   }

   @Override
   protected void tableChanged_(int tableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
   }

   @Override
   protected void configParsers_() throws ConfigurationException {
      this.addNodeParser(new XMLTemplateOutput.TemplateParser(true, true, this));
      this.getNodeParser("header").setRequired(true);
      this.getNodeParser("footer").setRequired(true);
   }

   private class TemplateParser extends AbstractParser<Element> {
      public TemplateParser(boolean isRequired, boolean b, Element output) throws ConfigurationException {
         super(isRequired, b, "template", output, "xml format template");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         XMLTemplateOutput.this.template_source = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         if (XMLTemplateOutput.this.template_source == null || XMLTemplateOutput.this.template_source.isEmpty()) {
            this.error(node, " template is empty! ");
         }

         if (Constants.DEBUG) {
            XMLTemplateOutput.log.debug("TEMPLATE: " + XMLTemplateOutput.this.template_source);
         }
      }
   }
}
