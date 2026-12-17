package pdgf.util.caching.fileWriter;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.Charset;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.caching.sort.ByteBufferSortingCacheIF;
import pdgf.util.caching.sort.SkipListByteBuferSortingCacheImpl_n;

public class SkipListSortOutputFileWriterIMPL extends OutputFileWriter implements SortedFileWriterIF {
   private static final Logger log = Logger.getLogger(SkipListSortOutputFileWriterIMPL.class);
   private ByteBufferSortingCacheIF sortingCache = null;

   public SkipListSortOutputFileWriterIMPL(FileOutputSkeleton parent, String fileName, boolean append, Charset charset, int bufferSize, int workerCount) throws IOException, FileNotFoundException {
      super(
         parent, fileName, append, initThreadLineBuffers(charset, workerCount, Controller.getInstance().getDataGenerator()), charset, bufferSize, workerCount
      );
      this.initSortingCache();
   }

   protected void initSortingCache() {
      this.sortingCache = new SkipListByteBuferSortingCacheImpl_n(this.fileName, this.bufferSize, this.channel);
   }

   @Override
   public long getWrittenBytes() {
      return this.sortingCache.getWrittenBytes() + this.writtenBytes;
   }

   @Override
   public void close(Object footer) throws IOException {
      if (this.open) {
         this.sortingCache.close(false);
      }

      super.close(footer);
   }

   @Override
   public OutputFileWriter setFirstRow(long firstRowID) throws IOException {
      if (!this.sortingCache.isOpen()) {
         this.sortingCache.open(firstRowID);
      } else {
         this.sortingCache.reSetFirstKey(firstRowID);
      }

      return this;
   }

   @Override
   public void flush() {
      this.sortingCache.flush();
   }

   @Override
   public void notifyEntryFinished(int threadID, long sortingID) throws IOException {
      this.sortingCache.put(this.perThreadOutputBuilderCache[threadID].flushToNewByteBuffer(), sortingID, sortingID);
   }
}
