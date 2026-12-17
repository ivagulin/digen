package pdgf.output;

import java.io.IOException;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.HashMap;
import org.w3c.dom.DOMException;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.Output;
import pdgf.util.ElementFactory;

public class SplitOutputWrapper extends Output {
   public static final String ATTRIBUTE_NODE_PARSER_FIELD_I_DS = "fieldIDs";
   public static final String ATTRIBUTE_NODE_PARSER_ACTIVE = "active";
   protected Output[] outputs;
   protected RowDataDTO[][] perWorkerRowDataDTOs;
   private HashMap<Field, Integer>[] fieldsPerOutput;
   private boolean MODE_CLONE_ALL;
   private boolean MODE_CLONE_SOME;
   private boolean MODE_CLONE_NONE;

   public SplitOutputWrapper() throws ConfigurationException {
      super("Can split the contents of a RowDataDTO to multiple Output sub classes. (And therefore to multiple files)");
   }

   @Override
   protected void initStage2_NodeRelations() throws ConfigurationException, XmlException {
      if (!(this.getParent() instanceof Table)) {
         this.error(" this Output must be an table specific output and cannot be configured as project default output.");
      }

      SplitOutputWrapper.OutputNodeParser onp = (SplitOutputWrapper.OutputNodeParser)this.getNodeParser("output");
      if (onp != null && onp.isExecuted()) {
         this.outputs = onp.getOutputs().toArray(new Output[1]);

         try {
            this.fieldsPerOutput = getFieldIDs(onp.getFieldIDs(), (Table)this.getParent());
         } catch (ConfigurationException var5) {
            this.error(var5.getMessage());
         }

         onp.setOutputs(null);
         onp.setFieldIDs(null);
         if (this.outputs != null && this.outputs.length > 0) {
            for (int i = 0; i < this.outputs.length; i++) {
               try {
                  this.addChild(this.outputs[i]);
               } catch (InvalidElementException var4) {
                  this.error(var4.getMessage());
               }
            }

            super.initStage2_NodeRelations();
            return;
         }
      }

      onp.error(" is missing an valid child Output.");
   }

   private static HashMap<Field, Integer>[] getFieldIDs(ArrayList<String[]> fieldIDsPerOutput, Table parentTable) throws ConfigurationException {
      Project p = parentTable.getProject();
      HashMap<Field, Integer>[] result = new HashMap[fieldIDsPerOutput.size()];
      boolean fieldValid = false;
      String errMSG = null;

      for (int outputID = 0; outputID < result.length; outputID++) {
         String[] fieldsAsTextPerOutput = fieldIDsPerOutput.get(outputID);
         if (fieldsAsTextPerOutput == null) {
            result[outputID] = null;
         } else {
            HashMap<Field, Integer> fields = new HashMap<>();
            result[outputID] = fields;

            for (int j = 0; j < fieldsAsTextPerOutput.length; j++) {
               errMSG = null;
               fieldValid = false;
               String fieldText = null;
               String tableText = null;
               Table table = null;
               String[] tableField = fieldsAsTextPerOutput[j].trim().split(":");
               if (tableField.length == 1) {
                  table = parentTable;
                  fieldText = tableField[0];
               } else if (tableField.length == 2) {
                  tableText = tableField[0];
                  fieldText = tableField[1];
               } else {
                  errMSG = "Bad field format.";
               }

               if (tableText != null && (table = p.getTable(tableText)) == null) {
                  try {
                     int tableID = Integer.parseInt(tableText);
                     if (tableID < p.getTables().length) {
                        table = p.getTable(tableID);
                     } else {
                        errMSG = "A Table with ID: '" + tableID + "' does not exist";
                     }
                  } catch (NumberFormatException var17) {
                     errMSG = "A Table with name: '" + tableText + "' does not exist";
                  }
               }

               if (errMSG != null) {
                  throw new ConfigurationException(errMSG);
               }

               Field tmpField;
               if ((tmpField = table.getField(fieldText)) != null) {
                  if (fields.put(tmpField, j) != null) {
                     errMSG = "Dupplicate field '"
                        + tmpField.getName()
                        + "' with id "
                        + tmpField.getFieldID()
                        + ". Adding the same field twice is not permitted!";
                  } else {
                     fieldValid = true;
                  }

                  fieldValid = true;
               } else {
                  try {
                     int fieldID = Integer.parseInt(fieldText);
                     if (fieldID < parentTable.getFields().length) {
                        if (fields.put(parentTable.getField(fieldID), j) != null) {
                           errMSG = "Dupplicate field '"
                              + parentTable.getField(fieldID).getName()
                              + "' with id "
                              + fieldID
                              + ". Adding the same field twice is not permitted!";
                        } else {
                           fieldValid = true;
                        }
                     } else {
                        errMSG = "A Field with ID: '" + fieldID + "' does not exist in table: '" + table.getName() + "'";
                     }
                  } catch (NumberFormatException var16) {
                     errMSG = "A Field with name: '" + fieldsAsTextPerOutput[j] + "' does not exist in table: '" + table.getName() + "'";
                  }
               }

               if (!fieldValid) {
                  throw new ConfigurationException(errMSG);
               }
            }
         }
      }

      return result;
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      for (int i = 0; i < this.outputs.length; i++) {
         this.outputs[i].initialize(workers);
      }

      this.MODE_CLONE_ALL = true;
      this.MODE_CLONE_SOME = false;
      this.MODE_CLONE_NONE = true;
      this.perWorkerRowDataDTOs = new RowDataDTO[workers][];

      for (int workerID = 0; workerID < workers; workerID++) {
         RowDataDTO[] rowDataDTOs = new RowDataDTO[this.outputs.length];
         this.perWorkerRowDataDTOs[workerID] = rowDataDTOs;

         for (int outputID = 0; outputID < this.outputs.length; outputID++) {
            if (this.fieldsPerOutput[outputID] == null) {
               rowDataDTOs[outputID] = null;
               this.MODE_CLONE_NONE = false;
               this.MODE_CLONE_SOME = true;
            } else {
               this.MODE_CLONE_ALL = false;
               rowDataDTOs[outputID] = new RowDataDTO();
               rowDataDTOs[outputID].fieldValues = new FieldValueDTO[this.fieldsPerOutput[outputID].size()];
            }
         }
      }
   }

   @Override
   public void append(RowDataDTO rdto, long sortingID, int threadID) throws IOException {
      RowDataDTO[] perWorkerRDTOs = this.perWorkerRowDataDTOs[threadID];
      if (this.MODE_CLONE_ALL) {
         for (int j = 0; j < this.outputs.length; j++) {
            this.outputs[j].append(rdto, sortingID, threadID);
         }
      } else {
         if (this.MODE_CLONE_SOME) {
            for (int j = 0; j < this.outputs.length; j++) {
               if (perWorkerRDTOs[j] == null) {
                  this.outputs[j].append(rdto, sortingID, threadID);
               }
            }
         }

         for (FieldValueDTO fieldValueDTO : rdto.fieldValues) {
            Field field = fieldValueDTO.getField();

            for (int outputId = 0; outputId < this.outputs.length; outputId++) {
               Integer pos;
               if (perWorkerRDTOs[outputId] != null && (pos = this.fieldsPerOutput[outputId].get(field)) != null) {
                  perWorkerRDTOs[outputId].fieldValues[pos] = fieldValueDTO;
               }
            }
         }

         for (int i = 0; i < this.outputs.length; i++) {
            if (perWorkerRDTOs[i] != null) {
               perWorkerRDTOs[i].row = rdto.row;
               this.outputs[i].append(perWorkerRDTOs[i], sortingID, threadID);
            }
         }
      }
   }

   @Override
   public void flush(long sortingID, int workerID) throws IOException {
      for (Output out : this.outputs) {
         out.flush(sortingID, workerID);
      }
   }

   @Override
   public void open() throws IOException, ConfigurationException {
      for (int i = 0; i < this.outputs.length; i++) {
         this.outputs[i].open();
      }
   }

   @Override
   public void close() throws IOException {
      for (int i = 0; i < this.outputs.length; i++) {
         this.outputs[i].close();
      }
   }

   @Override
   public void tableChanged(int tableID, int newTableUpdateID, long firstRowID) {
      for (int i = 0; i < this.outputs.length; i++) {
         this.outputs[i].tableChanged(tableID, newTableUpdateID, firstRowID);
      }
   }

   @Override
   public boolean isClosed() {
      return this.outputs[0].isClosed();
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new SplitOutputWrapper.OutputNodeParser(true, true, "output", Project.NODE_PARSER_output_desc, this));
   }

   public class OutputNodeParser extends AbstractParser {
      private ArrayList<Output> outputs = new ArrayList<>();
      private ArrayList<String[]> fieldIDs = new ArrayList<>();

      public OutputNodeParser(boolean required, boolean used, String name, String desc, Element parent) throws ConfigurationException {
         super(required, used, name, parent, desc, Output.class);
      }

      @Override
      public void parse(Node node) throws XmlException, ConfigurationException {
         Node activeNode = null;

         try {
            activeNode = XMLUtil.getXmlNodeAttribute(node, "active");
         } catch (XmlException var10) {
         }

         if (this.isOutputActive(activeNode)) {
            String[] fieldIDsAsText = null;

            try {
               String text = XMLUtil.getXmlNodeAttributeValue(node, "fieldIDs");
               fieldIDsAsText = text.trim().split(",");
            } catch (XmlException var9) {
            }

            this.fieldIDs.add(fieldIDsAsText);
            ArrayList<Node> nodeBackup = new ArrayList<>();
            Node n = node.getAttributes().getNamedItem("fieldIDs");
            if (n != null) {
               nodeBackup.add(n);
            }

            if (activeNode != null) {
               nodeBackup.add(activeNode);
            }

            for (Node toRemove : nodeBackup) {
               node.getAttributes().removeNamedItem(toRemove.getNodeName());
            }

            Output tmp = ElementFactory.instance().getElementInstance(node, Output.class, this.getParserParent(), Element.CONFIG_FILE_GENERATION);

            for (Node toAdd : nodeBackup) {
               node.getAttributes().setNamedItem(toAdd);
            }

            this.outputs.add(tmp);
         }
      }

      private boolean isOutputActive(Node activeNode) throws XmlException {
         boolean active = true;
         String activeString;
         if (activeNode != null && (activeString = activeNode.getNodeValue()) != null) {
            if (!activeString.equalsIgnoreCase("false") && (activeString.length() != 1 || activeString.charAt(0) != '0')) {
               if (!activeString.equalsIgnoreCase("true") && (activeString.length() != 1 || activeString.charAt(0) != '1')) {
                  try {
                     active = SplitOutputWrapper.this.evaluateStringToFloorLong(activeString) == 1L;
                  } catch (DOMException var5) {
                  } catch (ParseException var6) {
                     this.error("Could not determine the boolean value of:'" + activeString + "'. " + var6.getMessage());
                  }
               } else {
                  active = true;
               }
            } else {
               active = false;
            }
         }

         return active;
      }

      public ArrayList<Output> getOutputs() {
         return this.outputs;
      }

      public void setOutputs(Object object) {
         this.outputs = null;
      }

      public ArrayList<String[]> getFieldIDs() {
         return this.fieldIDs;
      }

      public void setFieldIDs(Object object) {
         this.fieldIDs = null;
      }
   }
}
