package pdgf.util.caching.fileWriter;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import pdgf.Controller;
import pdgf.output.FileOutputSkeleton;

class DefaultOutputFileWriterIMPL extends OutputFileWriter {
   public DefaultOutputFileWriterIMPL(FileOutputSkeleton parent, String fileName, boolean append, Charset charset, int bufferSize, int workerCount) throws IOException, FileNotFoundException {
      super(
         parent, fileName, append, initThreadLineBuffers(charset, workerCount, Controller.getInstance().getDataGenerator()), charset, bufferSize, workerCount
      );
   }

   @Override
   public void directWrite(Object o) throws IOException {
      if (this.open) {
         ByteBuffer buf = this.getCharset().encode(String.valueOf(o));
         if (buf != null) {
            while (buf.hasRemaining()) {
               this.writtenBytes = this.writtenBytes + this.channel.write(buf);
            }
         }
      }
   }

   @Override
   public long getWrittenBytes() {
      return this.writtenBytes;
   }

   @Override
   public OutputFileWriter setFirstRow(long firstRowID) throws IOException {
      return this;
   }

   @Override
   public void flush() {
   }

   @Override
   public void notifyEntryFinished(int threadID, long sortingID) throws IOException {
      this.writtenBytes = this.writtenBytes + this.perThreadOutputBuilderCache[threadID].flushToChannel(this.channel);
   }
}
