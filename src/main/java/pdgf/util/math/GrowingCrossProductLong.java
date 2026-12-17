package pdgf.util.math;

import pdgf.util.Constants;

public class GrowingCrossProductLong extends GrowingCrossProduct {
   private final long partA;
   private final long partB;
   private final long partC;
   private final long partD;
   private final double partAD;
   private long histSize;

   GrowingCrossProductLong(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      super(start_left, start_right, growth_left, growth_right, generations);
      if (checkOverflow(start_left, start_right, growth_left, growth_right, generations)) {
         throw new ArithmeticException("long mult overflow. Re");
      } else {
         this.histSize = start_left * start_right;
         this.partA = -growth_left * start_right - start_left * growth_right;
         this.partB = start_left * start_left * growth_right * growth_right
            - 2L * start_left * growth_left * start_right * growth_right
            + growth_left * growth_left * start_right * start_right;
         this.partC = 4L * growth_left * growth_right;
         this.partD = 2L * growth_left * growth_right;
         this.partAD = (double)this.partA / this.partD;
      }
   }

   @Override
   public GrowingCrossProduct.Pair getPair(long id) {
      long left;
      long right;
      if (id < this.start_left * this.start_right) {
         left = id / this.start_right;
         right = id % this.start_right;
      } else {
         long generation = this.getGeneration(id);
         long sizePreviousGen = this.getTotalSize(generation - 1L);
         long leftPreviousGenSize = this.getLeftSize(generation - 1L);
         long rightPreviousGenSize = this.getRightSize(generation - 1L);
         long rightCurrentGenSize = rightPreviousGenSize + this.growth_right;
         long x = id - sizePreviousGen;
         long leftPartOffset = leftPreviousGenSize * this.growth_right;
         if (Constants.VALIDATE_MODE
            && (
               id < 0L
                  || sizePreviousGen < 0L
                  || leftPreviousGenSize < 0L
                  || rightPreviousGenSize < 0L
                  || rightCurrentGenSize < 0L
                  || x < 0L
                  || leftPartOffset < 0L
            )) {
            throw new ArithmeticException(
               "Over-/underflow.\nid: "
                  + id
                  + "\nsizePreviousGen: "
                  + sizePreviousGen
                  + "\nleftPreviousGenSize: "
                  + leftPreviousGenSize
                  + "\nrightPreviousGenSize: "
                  + rightPreviousGenSize
                  + "\nrightCurrentGenSize: "
                  + rightCurrentGenSize
                  + "\nx: "
                  + x
                  + "\nleftPartOffset: "
                  + leftPartOffset
                  + "\n"
                  + this
            );
         }

         if (x < leftPartOffset) {
            left = x % leftPreviousGenSize;
            right = x / leftPreviousGenSize + rightPreviousGenSize;
         } else {
            x -= leftPartOffset;
            left = x / rightCurrentGenSize + leftPreviousGenSize;
            right = id % rightCurrentGenSize;
         }
      }

      return new GrowingCrossProduct.Pair(left, right);
   }

   @Override
   public long getGeneration(long id) {
      if (id < this.histSize) {
         return 0L;
      } else {
         double G = this.partAD + Math.sqrt(this.partB + this.partC * id) / this.partD + 1.0;
         return (long)Math.floor(G);
      }
   }

   @Override
   public long getLeftSize(long generation) {
      return this.start_left + this.growth_left * generation;
   }

   @Override
   public long getRightSize(long generation) {
      return this.start_right + this.growth_right * generation;
   }

   @Override
   public long getTotalSize(long generation) {
      return (this.start_left + this.growth_left * generation) * (this.start_right + this.growth_right * generation);
   }

   private static long getTotalSize_(long start_left, long start_right, long growth_left, long growth_right, long generation) {
      return (start_left + growth_left * generation) * (start_right + growth_right * generation);
   }

   static boolean checkOverflow(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      long left = start_left + growth_left * generations;
      long right = start_right + growth_right * generations;
      if (checkMultOverflow(left, right)) {
         return true;
      } else {
         long maxID = getTotalSize_(start_left, start_right, growth_left, growth_right, generations);
         long part1 = start_left + growth_left * generations;
         long part2 = start_right + growth_right * generations;
         return checkMultOverflow(part1, part2) ? true : checkMultOverflow(4L * growth_left * growth_right, maxID);
      }
   }

   private static boolean checkMultOverflow(long a, long b) {
      return b == 0L || a >= Long.MAX_VALUE / b;
   }

   @Override
   public String toString() {
      return super.toString()
         + "\npartA: "
         + this.partA
         + "\npartB: "
         + this.partB
         + "\npartC: "
         + this.partC
         + "\npartD: "
         + this.partD
         + "\npartAD:"
         + this.partAD;
   }
}
