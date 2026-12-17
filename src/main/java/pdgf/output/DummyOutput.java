package pdgf.output;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.concurrent.atomic.AtomicLong;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Output;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class DummyOutput extends Output implements FileOutputIF {
   private AtomicLong bytes = new AtomicLong(1L);
   private boolean closed;

   public DummyOutput() throws ConfigurationException {
      super("Does nothing. Data is not safed or cached in any way. All methods are empty. Return values are allways true.");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.bytes = new AtomicLong(1L);
      this.closed = false;
   }

   @Override
   public void append(RowDataDTO r, long sortingID, int threadID) throws IOException {
      for (FieldValueDTO fvdto : r.fieldValues) {
         this.bytes.addAndGet(StaticHelper.countBytes(fvdto.getValue()));
      }
   }

   public void write(RowDataDTO r) throws IOException {
      for (FieldValueDTO fvdto : r.fieldValues) {
         this.bytes.addAndGet(StaticHelper.countBytes(fvdto.getValue()));
      }
   }

   @Override
   public void flush(long sortingID, int workerID) throws IOException {
   }

   @Override
   public void close() {
      this.closed = true;
   }

   @Override
   public boolean isClosed() {
      return this.closed;
   }

   @Override
   public void tableChanged(int tableID, int newTableUpdateID, long firstRowID) {
   }

   @Override
   protected void initStage0_configParsers() {
   }

   @Override
   public long getWritenBytes() {
      return this.bytes.get();
   }

   @Override
   public String getOutputDir() {
      return "dummy";
   }

   public String getCurrentlyActiveFilePath() {
      return "dummy";
   }

   @Override
   public String getCurrentlyActiveFile() {
      return "dummy.txt";
   }

   @Override
   public void open() throws IOException {
   }

   @Override
   public Charset getCharset() {
      return Constants.DEFAULT_CHARSET;
   }
}
