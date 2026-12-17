package pdgf.util.caching;

import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.WritableByteChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dbSchema.Table;

public class ReflectiveStringBuilderEncodigAppendableCache implements AppendableCache, MemoryAllocatorIF {
   private long p1;
   private long p2;
   private long p3;
   private long p4;
   private long p5;
   private long p6 = 7L;
   protected boolean open = true;
   private long p7;
   private long p8;
   private long p9;
   private long p10;
   private long p11;
   private long p12 = 7L;
   private StringBuilder sb;
   private static Field getValueField;
   private static boolean DIRECT_BYTE_BUFFER = false;
   private Charset charset;
   private CharsetEncoder encoder;
   private CharBuffer cb;
   protected ByteBuffer bb;
   private int lastCapacity = 0;
   private int sbSize = 0;

   public ReflectiveStringBuilderEncodigAppendableCache() {
   }

   public ReflectiveStringBuilderEncodigAppendableCache(Charset charset) {
      this(charset, null);
   }

   public ReflectiveStringBuilderEncodigAppendableCache(Charset charset, MemoryManager mm) {
      if (mm != null) {
         mm.registerMemoryAllocator(this);
      }

      this.sb = new StringBuilder();
      this.charset = charset;
      this.encoder = charset.newEncoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE);
   }

   private static ByteBuffer allocateByteBuffer(int size) {
      return DIRECT_BYTE_BUFFER ? ByteBuffer.allocateDirect(size) : ByteBuffer.allocate(size);
   }

   public void close() throws IOException {
      this.bb = null;
      this.cb = null;
      this.encoder = null;
   }

   private char[] getInternalChars___() {
      try {
         return (char[])getValueField.get(this.sb);
      } catch (IllegalArgumentException var2) {
         var2.printStackTrace();
      } catch (IllegalAccessException var3) {
         var3.printStackTrace();
      }

      return null;
   }

   @Override
   public AppendableCache append(FieldValueDTO fvdto) {
      Object o;
      if ((o = fvdto.getValue()) != null) {
         if (o instanceof AppendableCacheAware) {
            ((AppendableCacheAware)o).toString(this);
         } else {
            this.sb.append(o.toString());
         }
      }

      return this;
   }

   @Override
   public AppendableCache append(Object o) {
      if (o == null) {
         return this;
      } else {
         if (o instanceof AppendableCacheAware) {
            ((AppendableCacheAware)o).toString(this);
         } else {
            this.sb.append(o.toString());
         }

         return this;
      }
   }

   @Override
   public AppendableCache append(String str) {
      this.sb.append(str);
      return this;
   }

   @Override
   public AppendableCache append(StringBuffer otherSb) {
      this.sb.append(otherSb);
      return this;
   }

   @Override
   public AppendableCache append(CharSequence s) {
      this.sb.append(s);
      return this;
   }

   @Override
   public AppendableCache append(CharSequence s, int start, int end) {
      this.sb.append(s, start, end);
      return this;
   }

   @Override
   public AppendableCache append(char[] str) {
      this.sb.append(str);
      return this;
   }

   @Override
   public AppendableCache append(char[] str, int offset, int len) {
      this.sb.append(str, offset, len);
      return this;
   }

   @Override
   public AppendableCache append(boolean b) {
      this.sb.append(b);
      return this;
   }

   @Override
   public AppendableCache append(char c) {
      this.sb.append(c);
      return this;
   }

   @Override
   public AppendableCache append(int i) {
      this.sb.append(i);
      return this;
   }

   @Override
   public AppendableCache append(long lng) {
      this.sb.append(lng);
      return this;
   }

   @Override
   public AppendableCache append(float f) {
      this.sb.append(f);
      return this;
   }

   @Override
   public AppendableCache append(double d) {
      this.sb.append(d);
      return this;
   }

   public int flushToStream(FileOutputStream out) throws IOException {
      return this.sb.length() <= 0 ? 0 : this.flushToStream(out, this.encodeToByteBuffer());
   }

   protected int flushToStream(FileOutputStream out, ByteBuffer buf) throws IOException {
      int writtenBytes = buf.remaining();
      if (buf.hasArray()) {
         out.write(buf.array());
         out.flush();
      } else {
         byte[] dst = new byte[buf.limit()];
         buf.get(dst);
         out.write(dst);
         out.flush();
      }

      this.clear();
      return writtenBytes;
   }

   @Override
   public int flushToChannel(WritableByteChannel outChannel) throws IOException {
      return this.sb.length() <= 0 ? 0 : this.flushToChannel(outChannel, this.encodeToByteBuffer());
   }

   protected int flushToChannel(WritableByteChannel outChannel, ByteBuffer buf) throws IOException {
      int writtenBytes = buf.remaining();

      do {
         outChannel.write(buf);
      } while (buf.hasRemaining());

      this.clear();
      return writtenBytes;
   }

   @Override
   public ByteBuffer flushToNewByteBuffer() {
      if (this.sb.length() > 0) {
         this.updateCharBuffer();

         try {
            ByteBuffer tmpBuf = this.encoder.encode(this.cb);
            this.clear();
            return tmpBuf;
         } catch (CharacterCodingException var2) {
         }
      }

      return null;
   }

   @Override
   public void clear() {
      this.sb.setLength(0);
   }

   public byte[] getBytes() throws IOException {
      if (this.sb.length() > 0) {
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
      int newCap = this.sb.capacity();
      if (newCap != this.lastCapacity) {
         this.lastCapacity = newCap;

         try {
            this.cb = CharBuffer.wrap((char[])getValueField.get(this.sb));
         } catch (IllegalArgumentException var3) {
            var3.printStackTrace();
         } catch (IllegalAccessException var4) {
            var4.printStackTrace();
         }

         this.bb = allocateByteBuffer((int)(this.encoder.maxBytesPerChar() * newCap));
      }

      ((Buffer)this.cb).rewind();
      ((Buffer)this.cb).limit(this.sb.length());
   }

   public static byte[] encode(char achar) {
      return encode(new char[]{achar}, Charset.defaultCharset());
   }

   public static byte[] encode(char achar, Charset cs) {
      return encode(new char[]{achar}, cs);
   }

   public static byte[] encode(char[] line) {
      return encode(line, Charset.defaultCharset());
   }

   public static byte[] encode(char[] line, Charset cs) {
      ByteBuffer buffer = cs.encode(CharBuffer.wrap(line, 0, line.length));
      return buffer.array();
   }

   public static ByteBuffer encodeToByteBuff(char[] line, Charset cs) {
      return cs.encode(CharBuffer.wrap(line, 0, line.length));
   }

   @Override
   public Table getParentTable() {
      return null;
   }

   @Override
   public long getMemorySize() {
      return (int)(this.sb.length() + this.sb.length() * this.encoder.maxBytesPerChar());
   }

   @Override
   public String toString() {
      return this.sb.toString();
   }

   public ByteBuffer encodeToByteBuff(Object line) {
      return this.encodeToByteBuff(line.toString().toCharArray());
   }

   public ByteBuffer encodeToByteBuff(char[] line) {
      return this.charset.encode(CharBuffer.wrap(line, 0, line.length));
   }

   @Override
   public int length() {
      return this.sb.length();
   }

   @Override
   public int getCapacity() {
      return this.sb.capacity();
   }

   @Override
   public AppendableCache append(AppendableCache o) {
      this.sb.append(o);
      return this;
   }

   @Override
   public void copyTo(char[] foreignBuf, int offset, int len) {
      this.sb.getChars(0, len, foreignBuf, offset);
   }

   static {
      Class f = StringBuilder.class.getSuperclass();

      try {
         getValueField = f.getDeclaredField("value");
         getValueField.setAccessible(true);
      } catch (Exception var2) {
      }
   }
}
