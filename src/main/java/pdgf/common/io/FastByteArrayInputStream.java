package pdgf.common.io;

import java.io.InputStream;

public class FastByteArrayInputStream extends InputStream {
   protected byte[] buf = null;
   protected int count = 0;
   protected int pos = 0;

   public FastByteArrayInputStream(byte[] buf, int count) {
      this.buf = buf;
      this.count = count;
   }

   @Override
   public final int available() {
      return this.count - this.pos;
   }

   @Override
   public final int read() {
      return this.pos < this.count ? this.buf[this.pos++] & 0xFF : -1;
   }

   @Override
   public final int read(byte[] b, int off, int len) {
      if (this.pos >= this.count) {
         return -1;
      } else {
         if (this.pos + len > this.count) {
            len = this.count - this.pos;
         }

         System.arraycopy(this.buf, this.pos, b, off, len);
         this.pos += len;
         return len;
      }
   }

   @Override
   public final long skip(long n) {
      if (this.pos + n > this.count) {
         n = this.count - this.pos;
      }

      if (n < 0L) {
         return 0L;
      } else {
         this.pos = (int)(this.pos + n);
         return n;
      }
   }
}
