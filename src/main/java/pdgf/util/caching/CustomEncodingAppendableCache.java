package pdgf.util.caching;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.util.Arrays;
import org.apache.log4j.Logger;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dbSchema.Table;

public class CustomEncodingAppendableCache implements AppendableCache, MemoryAllocatorIF {
   private static final Logger log = Logger.getLogger(CustomEncodingAppendableCache.class);
   private static final boolean DIRECT_BYTE_BUFFER = false;
   private char[] charArrayBuf;
   private int count = 0;
   private int capacity = 16;
   private Charset charset;
   private CharsetEncoder encoder;
   private CharBuffer cb;
   protected ByteBuffer bb;
   private long p1;
   private long p2;
   private long p3;
   private long p4;
   private long p5;
   private long p6 = 7L;
   protected volatile boolean open = true;
   private long p7;
   private long p8;
   private long p9;
   private long p10;
   private long p11;
   private long p12 = 7L;
   private ByteBuffer empty = ByteBuffer.allocate(0);

   public CustomEncodingAppendableCache(Charset charset) {
      this(charset, null);
   }

   public CustomEncodingAppendableCache(Charset charset, MemoryManager mm) {
      if (mm != null) {
         mm.registerMemoryAllocator(this);
      }

      this.charset = charset;
      this.encoder = charset.newEncoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE);
      this.charArrayBuf = new char[this.capacity];
      this.cb = CharBuffer.wrap(this.charArrayBuf);
      this.bb = allocateByteBuffer((int)(this.encoder.maxBytesPerChar() * this.cb.length()));
   }

   private static ByteBuffer allocateByteBuffer(int size) {
      return ByteBuffer.allocate(size);
   }

   @Override
   public int getCapacity() {
      return this.capacity;
   }

   @Override
   public int length() {
      return this.count;
   }

   @Override
   public void clear() {
      this.count = 0;
   }

   public void close() throws IOException {
      this.open = false;
      this.bb = null;
      this.cb = null;
      this.charArrayBuf = null;
      this.encoder = null;
   }

   public boolean isClosed() {
      return !this.open;
   }

   private void ensureCapacity_(int minimumCapacity) {
      if (minimumCapacity - this.capacity > 0) {
         this.expand(minimumCapacity);
      }
   }

   void expand(int minimumCapacity) {
      int newCapacity = this.calcNewCapacity(minimumCapacity);
      this.charArrayBuf = Arrays.copyOf(this.charArrayBuf, newCapacity);
      this.cb = CharBuffer.wrap(this.charArrayBuf);
      this.bb = allocateByteBuffer((int)(this.encoder.maxBytesPerChar() * newCapacity));
      this.capacity = newCapacity;
   }

   public int calcNewCapacity(int minimumCapacity) throws OutOfMemoryError {
      int newCapacity = this.capacity * 2 + 2;
      if (newCapacity - minimumCapacity < 0) {
         newCapacity = minimumCapacity;
      }

      if (newCapacity < 0) {
         if (minimumCapacity < 0) {
            throw new OutOfMemoryError();
         }

         newCapacity = Integer.MAX_VALUE;
      }

      return newCapacity;
   }

   @Override
   public AppendableCache append(FieldValueDTO fvdto) {
      return this.append(fvdto.toString());
   }

   @Override
   public AppendableCache append(Object o) {
      return o instanceof StringBuilder ? this.append((StringBuilder)o) : this.append(o.toString());
   }

   public AppendableCache append(StringBuilder line) {
      int len = line.length();
      int newCount = this.count + len;
      if (newCount - this.capacity > 0) {
         this.expand(newCount);
      }

      line.getChars(0, len, this.charArrayBuf, this.count);
      this.count = newCount;
      return this;
   }

   @Override
   public AppendableCache append(String line) {
      int len = line.length();
      int newCount = this.count + len;
      if (newCount - this.capacity > 0) {
         this.expand(newCount);
      }

      line.getChars(0, len, this.charArrayBuf, this.count);
      this.count = newCount;
      return this;
   }

   @Override
   public AppendableCache append(char[] line, int start, int len) {
      int newCount = this.count + len;
      if (newCount - this.capacity > 0) {
         this.expand(newCount);
      }

      System.arraycopy(line, start, this.charArrayBuf, this.count, len);
      this.count = newCount;
      return this;
   }

   @Override
   public AppendableCache append(char[] line) {
      return this.append(line, 0, line.length);
   }

   @Override
   public AppendableCache append(char aChar) {
      if (this.count + 1 - this.capacity > 0) {
         this.expand(this.count + 1);
      }

      this.charArrayBuf[this.count++] = aChar;
      return this;
   }

   @Override
   public AppendableCache append(StringBuffer line) {
      int len = line.length();
      int newCount = this.count + len;
      if (newCount - this.capacity > 0) {
         this.expand(newCount);
      }

      line.getChars(0, len, this.charArrayBuf, this.count);
      this.count = newCount;
      return this;
   }

   @Override
   public AppendableCache append(CharSequence s) {
      return this.append(s, 0, s.length());
   }

   @Override
   public AppendableCache append(CharSequence line, int start, int end) {
      int len = line.length();
      int newCount = this.count + len;
      if (newCount - this.capacity > 0) {
         this.expand(newCount);
      }

      int i = start;

      for (int j = this.count; i < end; j++) {
         this.charArrayBuf[j] = line.charAt(i);
         i++;
      }

      this.count = newCount;
      return this;
   }

   @Override
   public AppendableCache append(boolean b) {
      if (b) {
         int count = this.count;
         int newCount = count + 4;
         if (newCount - this.capacity > 0) {
            this.expand(newCount);
         }

         this.charArrayBuf[count++] = 't';
         this.charArrayBuf[count++] = 'r';
         this.charArrayBuf[count++] = 'u';
         this.charArrayBuf[count++] = 'e';
         this.count = newCount;
      } else {
         int count = this.count;
         int newCount = count + 5;
         if (newCount - this.capacity > 0) {
            this.expand(newCount);
         }

         this.charArrayBuf[count++] = 'f';
         this.charArrayBuf[count++] = 'a';
         this.charArrayBuf[count++] = 'l';
         this.charArrayBuf[count++] = 's';
         this.charArrayBuf[count++] = 'e';
         this.count = newCount;
      }

      return this;
   }

   @Override
   public AppendableCache append(int value) {
      return this.append(Integer.toString(value));
   }

   @Override
   public AppendableCache append(long value) {
      return this.append(Long.toString(value));
   }

   @Override
   public AppendableCache append(float value) {
      return this.append(Float.toString(value));
   }

   @Override
   public AppendableCache append(double value) {
      return this.append(Double.toString(value));
   }

   @Override
   public AppendableCache append(AppendableCache o) {
      int len = o.length();
      int newCount = this.count + len;
      if (newCount - this.capacity > 0) {
         this.expand(newCount);
      }

      o.copyTo(this.charArrayBuf, this.count, len);
      return this;
   }

   public int flushToStream(FileOutputStream out) throws IOException {
      return this.count <= 0 ? 0 : this.flushToStream(out, this.encodeToByteBuffer());
   }

   protected int flushToStream(FileOutputStream out, ByteBuffer buf) throws IOException {
      int writtenBytes = buf.remaining();
      if (writtenBytes > 0) {
         if (buf.hasArray()) {
            int spos = buf.position();
            int slim = buf.limit();

            assert spos <= slim;

            int srem = spos <= slim ? slim - spos : 0;
            out.write(buf.array(), spos, srem);
            out.flush();
         } else {
            byte[] dst = new byte[buf.remaining()];
            buf.get(dst);
            out.write(dst);
            out.flush();
         }
      }

      this.clear();
      return writtenBytes;
   }

   @Override
   public int flushToChannel(WritableByteChannel outChannel) throws IOException {
      return this.count <= 0 ? 0 : this.flushToChannel(outChannel, this.encodeToByteBuffer());
   }

   protected int flushToChannel(WritableByteChannel outChannel, ByteBuffer buf) throws IOException {
      int writtenBytes = buf.remaining();
      if (writtenBytes > 0) {
         do {
            outChannel.write(buf);
         } while (buf.hasRemaining());
      }

      this.clear();
      return writtenBytes;
   }

   @Override
   public ByteBuffer flushToNewByteBuffer() {
      if (this.count > 0) {
         this.updateCharBuffer();

         try {
            ByteBuffer tmpBuf = this.encoder.encode(this.cb);
            this.clear();
            return tmpBuf;
         } catch (CharacterCodingException var2) {
            log.fatal(var2);
         }
      }

      return this.empty;
   }

   public byte[] getBytes() throws IOException {
      if (this.count > 0) {
         ByteBuffer buf = this.encodeToByteBuffer();
         byte[] rv = new byte[buf.remaining()];
         buf.get(rv);
         return rv;
      } else {
         return null;
      }
   }

   protected ByteBuffer encodeToByteBuffer() {
      this.updateCharBuffer();
      ((Buffer)this.bb).clear();
      this.encoder.reset();
      this.encoder.encode(this.cb, this.bb, true);
      ((Buffer)this.bb).flip();
      return this.bb;
   }

   public ByteBuffer getInternalByteBuffer() {
      return this.bb;
   }

   private final void updateCharBuffer() {
      ((Buffer)this.cb).rewind();
      ((Buffer)this.cb).limit(this.count);
   }

   @Override
   public long getMemorySize() {
      return this.capacity + this.bb.capacity();
   }

   public void debug() {
      System.out.println("'" + this.toString() + "'");
   }

   @Override
   public String toString() {
      return String.valueOf(this.charArrayBuf, 0, this.count);
   }

   @Override
   public Table getParentTable() {
      return null;
   }

   @Override
   public void copyTo(char[] foreignBuf, int offset, int length) {
      System.arraycopy(this.charArrayBuf, 0, foreignBuf, offset, length);
   }
}
