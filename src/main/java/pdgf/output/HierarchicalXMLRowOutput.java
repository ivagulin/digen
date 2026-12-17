package pdgf.output;

import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.generator.BuildListGenerator;
import pdgf.generator.ForGenerator;
import pdgf.util.caching.AppendableCache;
import pdgf.util.io.generator.NamedArrayList;

public class HierarchicalXMLRowOutput extends FileOutputSkeleton {
   private static final Logger log = Logger.getLogger(HierarchicalXMLRowOutput.class);
   private static final String NODE_PARSER_TemplateParser = "template";
   private String template_source = null;

   public HierarchicalXMLRowOutput() throws ConfigurationException {
      super(
         "Prototype of a hierarchical xml output. It does not produce XML-Attribute values and will write all values as separate nodes. You can annotate list producing generators like "
            + ForGenerator.class.getSimpleName()
            + " or "
            + BuildListGenerator.class.getSimpleName()
            + " with a "
            + "listName"
            + " attribute, which will be used as a xml node name. Non-List generators can be annotated using the "
            + Element.ATTRIBUTE_PARSER_ID
            + " attribute, which will also serve as XML-Node name. If you see a <null> node, you forgot the annotation!"
      );
   }

   @Override
   protected void initialize_(int workerCount) throws XmlException {
   }

   @Override
   protected void assembleLine(RowDataDTO r, AppendableCache buffer, int threadID) {
      FieldValueDTO[] fields = r.fieldValues;
      String tableName = fields[0].getField().getParent().getName();
      int depth = 0;
      this.printNodeStart(tableName, buffer, depth++);
      buffer.append(NEW_LINE);

      for (int i = 0; i < fields.length; i++) {
         FieldValueDTO f = fields[i];
         Object value = f.getValue();
         if (value instanceof NamedArrayList) {
            NamedArrayList list = (NamedArrayList)value;
            this.writeList(buffer, list, depth);
         } else {
            this.printNodeOneLine(f.getField().getName(), f.toString(), buffer, depth);
         }
      }

      this.printNodeEnd(tableName, buffer, --depth);
      buffer.append(NEW_LINE);
   }

   private void printTabs(AppendableCache buffer, int depth) {
      for (int i = 0; i < depth; i++) {
         buffer.append('\t');
      }
   }

   private void writeList(AppendableCache buffer, NamedArrayList list, int depth) {
      this.printNodeStart(list.getName(), buffer, depth);
      buffer.append(NEW_LINE);

      for (int i = 0; i < list.size(); i++) {
         Object item = list.get(i);
         String itemName = list.getElementName(i);
         itemName = itemName == null ? "null" : itemName;
         if (item instanceof NamedArrayList) {
            this.writeList(buffer, (NamedArrayList)item, depth + 1);
         } else {
            this.printNodeOneLine(itemName, item.toString(), buffer, depth + 1);
         }
      }

      this.printNodeEnd(list.getName(), buffer, depth);
      buffer.append(NEW_LINE);
   }

   private void printNodeOneLine(String itemName, String itemValue, AppendableCache buffer, int depth) {
      this.printNodeStart(itemName, buffer, depth);
      buffer.append(itemValue);
      this.printNodeEnd(itemName, buffer, 0);
      buffer.append(NEW_LINE);
   }

   private void printNodeStart(String itemName, AppendableCache buffer, int depth) {
      this.printTabs(buffer, depth);
      buffer.append("<");
      buffer.append(itemName);
      buffer.append(">");
   }

   private void printNodeEnd(String itemName, AppendableCache buffer, int depth) {
      this.printTabs(buffer, depth);
      buffer.append("</");
      buffer.append(itemName);
      buffer.append(">");
   }

   @Override
   protected void tableChanged_(int tableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
   }

   @Override
   protected void configParsers_() throws ConfigurationException {
      this.getNodeParser("header").setRequired(true);
      this.getNodeParser("footer").setRequired(true);
   }
}
