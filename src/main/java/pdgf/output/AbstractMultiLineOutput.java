package pdgf.output;

import java.io.IOException;
import java.util.ArrayList;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.CustomEncodingAppendableCache;
import pdgf.util.concurrent.PaddedLong;

public abstract class AbstractMultiLineOutput extends FileOutputSkeleton {
   private CustomEncodingAppendableCache[] buffers;
   protected ArrayList<ArrayList<String>>[] lineBuffers;
   private PaddedLong[] lineBuffersBatchPos;

   public AbstractMultiLineOutput(String s) throws ConfigurationException {
      super(s);
   }

   @Override
   protected void initialize_(int workerCount) throws ConfigurationException, XmlException, IOException {
      this.buffers = new CustomEncodingAppendableCache[workerCount];
      this.lineBuffers = new ArrayList[workerCount];
      this.lineBuffersBatchPos = new PaddedLong[workerCount];

      for (int i = 0; i < this.buffers.length; i++) {
         this.buffers[i] = new CustomEncodingAppendableCache(this.charset);
         this.lineBuffers[i] = new ArrayList<>();
         this.lineBuffersBatchPos[i] = new PaddedLong();
      }
   }

   @Override
   public void append(RowDataDTO r, long sortingID, int threadID) throws IOException {
      CustomEncodingAppendableCache buf = this.buffers[threadID];
      buf.clear();
      ArrayList<ArrayList<String>> lineBuffer = this.lineBuffers[threadID];
      ArrayList<String> subList = new ArrayList<>();
      lineBuffer.add(subList);
      this.assembleMultiLine(r, buf, subList, threadID);
   }

   @Override
   public void flush(long sortingID, int threadID) throws IOException {
      if (this.currentFileWriter != null) {
         this.preFlush(sortingID, threadID);
      }

      super.flush(sortingID, threadID);
   }

   protected void preFlush(long sortingID, int threadID) {
      AppendableCache finalCache = this.currentFileWriter.getOutputBuilderCache(sortingID, threadID);
      ArrayList<ArrayList<String>> lineBuffer = this.lineBuffers[threadID];
      this.postProcessAssembledLines(sortingID, threadID, lineBuffer);

      for (int i = 0; i < lineBuffer.size(); i++) {
         ArrayList<String> sublines = lineBuffer.get(i);

         for (int j = 0; j < sublines.size(); j++) {
            finalCache.append(sublines.get(j));
         }
      }

      lineBuffer.clear();
   }

   public static void finishLine(CustomEncodingAppendableCache buf, ArrayList<String> lines) {
      lines.add(buf.toString());
      buf.clear();
   }

   abstract void assembleMultiLine(RowDataDTO var1, CustomEncodingAppendableCache var2, ArrayList<String> var3, int var4);

   abstract void postProcessAssembledLines(long var1, int var3, ArrayList<ArrayList<String>> var4);

   @Override
   protected void assembleLine(RowDataDTO r, AppendableCache buffer, int threadID) throws IOException {
   }

   @Override
   protected void tableChanged_(int newTableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
   }
}
