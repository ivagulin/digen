package pdgf.common.io;

import java.io.IOException;
import java.io.Writer;

public class StringBuilderWriter extends Writer {
   private StringBuilder buf;

   public StringBuilderWriter() {
      this.buf = new StringBuilder();
      this.lock = this.buf;
   }

   public StringBuilderWriter(int initialSize) {
      if (initialSize < 0) {
         throw new IllegalArgumentException("Negative buffer size");
      } else {
         this.buf = new StringBuilder(initialSize);
         this.lock = this.buf;
      }
   }

   @Override
   public void write(int c) {
      this.buf.append((char)c);
   }

   @Override
   public void write(char[] cbuf, int off, int len) {
      if (off < 0 || off > cbuf.length || len < 0 || off + len > cbuf.length || off + len < 0) {
         throw new IndexOutOfBoundsException();
      } else if (len != 0) {
         this.buf.append(cbuf, off, len);
      }
   }

   @Override
   public void write(String str) {
      this.buf.append(str);
   }

   @Override
   public void write(String str, int off, int len) {
      this.buf.append(str.substring(off, off + len));
   }

   public StringBuilderWriter append(CharSequence csq) {
      if (csq == null) {
         this.write("null");
      } else {
         this.write(csq.toString());
      }

      return this;
   }

   public StringBuilderWriter append(CharSequence csq, int start, int end) {
      CharSequence cs = (CharSequence)(csq == null ? "null" : csq);
      this.write(cs.subSequence(start, end).toString());
      return this;
   }

   public StringBuilderWriter append(char c) {
      this.write(c);
      return this;
   }

   @Override
   public String toString() {
      return this.buf.toString();
   }

   public String flushToString() {
      String tmp = this.buf.toString();
      this.buf.setLength(0);
      return tmp;
   }

   public StringBuilder getBuffer() {
      return this.buf;
   }

   @Override
   public void flush() {
   }

   @Override
   public void close() throws IOException {
   }

   public void clear() {
      this.buf.setLength(0);
   }
}
