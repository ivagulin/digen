package pdgf.output;

import java.io.IOException;
import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.core.exceptions.NotSupportedException;
import pdgf.core.parser.OutputNodeParser;
import pdgf.plugin.Output;
import pdgf.util.caching.sort.FakeRDTOSortingCacheImpl;
import pdgf.util.caching.sort.RDTOSortingCacheIF;

public class SortedOutputWrapper extends Output {
   protected static final Logger log = Logger.getLogger(SortedOutputWrapper.class);
   private RDTOSortingCacheIF cache;
   protected Output childOutput;
   private boolean closed = true;

   public SortedOutputWrapper() throws ConfigurationException {
      super("Sorts incoming RowDataDTOs by rowID and forwards them to an underlying output");
   }

   @Override
   protected void initStage2_NodeRelations() throws ConfigurationException, XmlException {
      OutputNodeParser onp = (OutputNodeParser)this.getNodeParser("output");
      if (onp.isExecuted() && (this.childOutput = onp.getOutput()) != null) {
         onp.setOutput(null);

         try {
            this.addChild(this.childOutput);
         } catch (InvalidElementException var3) {
            throw new ConfigurationException(var3);
         }

         super.initStage2_NodeRelations();
      } else {
         throw new XmlException(onp.getParserNodeInfo() + " is missing an valid child Output.");
      }
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.childOutput.setWorkersCount(1);
   }

   @Override
   public void open() throws IOException, ConfigurationException {
      this.childOutput.setWorkersCount(1);
      if (this.cache != null) {
         this.cache.close();
      }

      if (this.getWorkersCount() <= 1) {
         this.cache = new FakeRDTOSortingCacheImpl(this.childOutput, this);
         this.childOutput.open();
         this.closed = false;
      } else {
         throw new NotSupportedException("This feature is currently not supported");
      }
   }

   @Override
   public void close() throws IOException {
      if (!this.closed && !this.childOutput.isClosed()) {
         if (this.cache != null) {
            this.cache.close();
            this.cache = null;
         }

         this.childOutput.close();
      }

      this.closed = true;
   }

   @Override
   public boolean isClosed() {
      return this.closed;
   }

   @Override
   public void append(RowDataDTO r, long sortingID, int threadID) throws IOException {
      this.cache.put(r, sortingID);
   }

   @Override
   public void flush(long sortingID, int workerID) throws IOException {
   }

   public void flush__() throws IOException {
   }

   @Override
   public void tableChanged(int tableID, int newTableUpdateID, long firstRowID) {
      try {
         this.cache.flushByForce(true);
      } catch (IOException var6) {
         log.fatal(var6);
      }

      this.childOutput.tableChanged(tableID, newTableUpdateID, firstRowID);
      this.cache.open(firstRowID);
   }

   public long getWritenBytes() {
      return ((FileOutputIF)this.childOutput).getWritenBytes();
   }

   public String getOutputDir() {
      return ((FileOutputIF)this.childOutput).getOutputDir();
   }

   public String getCurrentlyActiveFile() {
      return ((FileOutputIF)this.childOutput).getCurrentlyActiveFile();
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new OutputNodeParser<>(true, true, "output", Project.NODE_PARSER_output_desc, this));
   }
}
