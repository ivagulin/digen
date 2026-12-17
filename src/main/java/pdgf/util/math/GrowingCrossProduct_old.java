package pdgf.util.math;

public class GrowingCrossProduct_old extends GrowingCrossProduct {
   public GrowingCrossProduct_old(long start_left, long start_right, long growth_left, long growth_right, long generations) {
      super(start_left, start_right, growth_left, growth_right, generations);
      long left = start_left + growth_left * generations;
      long right = start_right + growth_right * generations;
      long result = left * right;
      if (left != 0L && result / left != right) {
         throw new ArithmeticException("long overflow");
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
      if (id < this.start_left * this.start_right) {
         return 0L;
      } else {
         long a = this.start_left;
         long b = this.start_right;
         long A = this.growth_left;
         long B = this.growth_right;
         double G = (-A * b - a * B + Math.sqrt(a * a * B * B - 2L * a * A * b * B + A * A * b * b + 4L * A * B * id)) / (2L * A * B) + 1.0;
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
}
