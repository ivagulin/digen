package pdgf.util.io.resources.file;

import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.ReadableByteChannel;
import java.nio.channels.WritableByteChannel;
import java.nio.channels.FileChannel.MapMode;
import java.util.concurrent.atomic.AtomicLong;

public class FakeWriteFileChannel extends FileChannel {
   private AtomicLong writtenBytes = new AtomicLong();

   public long getWrittenBytes() {
      return this.writtenBytes.get();
   }

   @Override
   public int read(ByteBuffer dst) throws IOException {
      return 0;
   }

   @Override
   public long read(ByteBuffer[] dsts, int offset, int length) throws IOException {
      return 0L;
   }

   @Override
   public int write(ByteBuffer src) throws IOException {
      int bytes = src.remaining();
      ((Buffer)src).position(src.limit());
      this.writtenBytes.addAndGet(bytes);
      return bytes;
   }

   @Override
   public long write(ByteBuffer[] srcs, int offset, int length) throws IOException {
      long size = 0L;

      for (ByteBuffer byteBuffer : srcs) {
         size += byteBuffer.remaining();
         ((Buffer)byteBuffer).position(byteBuffer.limit());
      }

      this.writtenBytes.addAndGet(size);
      return size;
   }

   @Override
   public long position() throws IOException {
      return 0L;
   }

   @Override
   public FileChannel position(long newPosition) throws IOException {
      return null;
   }

   @Override
   public long size() throws IOException {
      return 0L;
   }

   @Override
   public FileChannel truncate(long size) throws IOException {
      return null;
   }

   @Override
   public void force(boolean metaData) throws IOException {
   }

   @Override
   public long transferTo(long position, long count, WritableByteChannel target) throws IOException {
      return 0L;
   }

   @Override
   public long transferFrom(ReadableByteChannel src, long position, long count) throws IOException {
      return 0L;
   }

   @Override
   public int read(ByteBuffer dst, long position) throws IOException {
      return 0;
   }

   @Override
   public int write(ByteBuffer src, long position) throws IOException {
      return 0;
   }

   @Override
   public MappedByteBuffer map(MapMode mode, long position, long size) throws IOException {
      return null;
   }

   @Override
   public FileLock lock(long position, long size, boolean shared) throws IOException {
      return null;
   }

   @Override
   public FileLock tryLock(long position, long size, boolean shared) throws IOException {
      return null;
   }

   @Override
   protected void implCloseChannel() throws IOException {
   }
}
