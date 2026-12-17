package pdgf.common.util;

public class BigByteArray {
   byte[] small;
   byte[][] big;
   int big_x_max;
   long size;

   public BigByteArray(long size) {
      this.size = size;
      if (size <= 2147483647L) {
         this.big_x_max = 0;
         this.big = new byte[this.big_x_max + 1][];
         this.big[this.big_x_max] = new byte[(int)size];
      } else {
         this.big_x_max = (int)(size / 2147483647L);
         this.big = new byte[this.big_x_max][];
         System.out.println("big_x_max " + this.big_x_max);

         for (int i = 0; i < this.big_x_max; i++) {
            System.out.println("i: " + i);
            this.big[i] = new byte[Integer.MAX_VALUE];
         }

         this.big[this.big_x_max] = new byte[(int)(size % 2147483647L)];
      }
   }

   public long length() {
      return this.size;
   }

   public byte get(long index) {
      if (index >= this.size) {
         throw new ArrayIndexOutOfBoundsException("Index: " + index + " is to big! max: " + this.size);
      } else {
         int x = (int)(index / 2147483647L);
         int y = (int)(index % 2147483647L);
         return this.big[x][y];
      }
   }

   public void set(long index, byte value) {
      int x = (int)(index / 2147483647L);
      int y = (int)(index % 2147483647L);
      this.big[x][y] = value;
   }

   public static void main(String[] args) {
      BigByteArray test = new BigByteArray(2147483647L);

      for (long i = 0L; i < test.length(); i++) {
         test.set(i, (byte)2);
      }
   }
}
