package pdgf.plugin;

import java.io.IOException;
import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;

public abstract class Output extends Element<Element> implements PDGFPlugin {
   private static final Logger log = Logger.getLogger(Output.class);
   public static final String NODE_PARSER_output = "output";
   private static final String ATTRIBUTE_NODE_PARSER_ACTIVE = "active";
   private boolean isDefaultOutput = false;
   private boolean isActive = true;
   private int outputID;
   private int workersCount;

   public Output(String description) throws ConfigurationException {
      super("output", description, null, Element.CONFIG_FILE_GENERATION);
   }

   @Override
   protected final void initStage0_configParsers_() throws ConfigurationException {
      this.addAttrParser(new BooleanParser(false, true, "active", "Boolean flag if this output is active/used", this) {
         @Override
         public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
            Output.this.isActive = value;
         }
      });
      this.initStage0_configParsers();
   }

   protected abstract void initStage0_configParsers() throws ConfigurationException;

   @Override
   protected void initStage3_Referenzes() throws XmlException {
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
      this.workersCount = workers;
   }

   public abstract void append(RowDataDTO var1, long var2, int var4) throws IOException;

   public abstract void flush(long var1, int var3) throws IOException;

   public abstract void open() throws IOException, ConfigurationException;

   public abstract void close() throws IOException;

   public abstract void tableChanged(int var1, int var2, long var3);

   public void isDefaultOutput(boolean isDefaultOutput) {
      this.isDefaultOutput = isDefaultOutput;
   }

   public boolean isDefaultOutput() {
      return this.isDefaultOutput;
   }

   public void setOutputID(int outputID) {
      this.outputID = outputID;
   }

   public int getOutputID() {
      return this.outputID;
   }

   public int getWorkersCount() {
      return this.workersCount;
   }

   public void setWorkersCount(int workersCount) {
      this.workersCount = workersCount;
   }

   public abstract boolean isClosed();

   public boolean isActive() {
      return this.isActive;
   }
}
