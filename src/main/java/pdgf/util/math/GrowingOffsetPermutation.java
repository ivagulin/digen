package pdgf.util.math;

import java.util.Arrays;
import java.util.Random;
import pdgf.util.StaticHelper;
import pdgf.util.bitset.BitSetFactory;
import pdgf.util.bitset.MyBitSet;

public class GrowingOffsetPermutation {
   private final BijectivePermutation[] generationPermutations;
   private final long[] defaultDeleteOffsetSums;
   private final long[] defaultDeleteOffsets;
   private final long[] totalSizesPerGeneration;
   private final long[] generationPermutationsMAX;
   private static final boolean AVOID_OBJECT_CREATION = true;
   private final GrowingOffsetPermutation.InverseElement cachedElement;

   public GrowingOffsetPermutation(long[] maxValidIDsPerGeneration, long[] deleteOffsets, Random r) {
      long[] deleteOffsetSums = new long[maxValidIDsPerGeneration.length];
      long[] generationPermutationsMAX = new long[maxValidIDsPerGeneration.length];
      BijectivePermutation[] permutations = new BijectivePermutation[maxValidIDsPerGeneration.length];
      permutations[0] = BijectivePermutation.newInstance(maxValidIDsPerGeneration[0], r);
      generationPermutationsMAX[0] = maxValidIDsPerGeneration[0];
      deleteOffsetSums[0] = 0L;

      for (int i = 1; i < maxValidIDsPerGeneration.length; i++) {
         deleteOffsetSums[i] = deleteOffsetSums[i - 1] + deleteOffsets[i - 1];
         long permutationSize = maxValidIDsPerGeneration[i] - deleteOffsetSums[i];
         if (permutationSize < 0L) {
            throw new IllegalArgumentException(
               "Settings lead to degeneration of system. At generation " + i + ", more id's would be deleted than remaining existing id's available."
            );
         }

         permutations[i] = BijectivePermutation.newInstance(permutationSize, r);
         generationPermutationsMAX[i] = permutationSize;
      }

      this.totalSizesPerGeneration = maxValidIDsPerGeneration;
      this.defaultDeleteOffsets = deleteOffsets;
      this.defaultDeleteOffsetSums = deleteOffsetSums;
      this.generationPermutations = permutations;
      this.generationPermutationsMAX = generationPermutationsMAX;
      this.cachedElement = new GrowingOffsetPermutation.InverseElement(-1, -1L, -1);
   }

   public long getPermutation(long x, int generation) {
      long permVal = x;
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      long[] generationPermutationsMAX = this.generationPermutationsMAX;

      do {
         permVal = generationPermutations[generation].getPermutation(permVal);
         if (generation == 0) {
            return permVal;
         }

         permVal += defaultDeleteOffsets[--generation];
      } while (permVal < generationPermutationsMAX[generation]);

      return permVal + this.defaultDeleteOffsetSums[generation];
   }

   public GrowingOffsetPermutation.InverseElement getInversePermutationOffsets(long x, int generation, long[][] additionalOffsets) {
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      int startGen = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGen];
      int lastOffsetID = -1;
      int lastGeneration = startGen;
      int currentGen = startGen;

      while (true) {
         long deleteOffset = defaultDeleteOffsets[currentGen];
         result = generationPermutations[currentGen].getInversePermutation(result);
         if (result < deleteOffset) {
            return new GrowingOffsetPermutation.InverseElement(currentGen, result, 0);
         }

         long tmp = result - deleteOffset;

         for (int offsetArrayID = 0; offsetArrayID < additionalOffsets.length; offsetArrayID++) {
            long offset = additionalOffsets[offsetArrayID][currentGen];
            if (tmp < offset) {
               lastOffsetID = offsetArrayID + 1;
               lastGeneration = currentGen;
               break;
            }

            tmp -= offset;
         }

         if (currentGen >= generation) {
            return new GrowingOffsetPermutation.InverseElement(lastGeneration, result, lastOffsetID);
         }

         result -= deleteOffset;
         currentGen++;
      }
   }

   public GrowingOffsetPermutation.InverseElement getInversePermutationOffsets_cachedObj(long x, int generation, long[][] additionalOffsets) {
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      int startGen = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGen];
      int lastOffsetID = -1;
      int lastGeneration = startGen;
      int currentGen = startGen;

      while (true) {
         long deleteOffset = defaultDeleteOffsets[currentGen];
         result = generationPermutations[currentGen].getInversePermutation(result);
         if (result < deleteOffset) {
            return this.cachedElement.set(currentGen, result, 0);
         }

         long tmp = result - deleteOffset;

         for (int offsetArrayID = 0; offsetArrayID < additionalOffsets.length; offsetArrayID++) {
            long offset = additionalOffsets[offsetArrayID][currentGen];
            if (tmp < offset) {
               lastOffsetID = offsetArrayID + 1;
               lastGeneration = currentGen;
               break;
            }

            tmp -= offset;
         }

         if (currentGen >= generation) {
            return this.cachedElement.set(lastGeneration, result, lastOffsetID);
         }

         result -= deleteOffset;
         currentGen++;
      }
   }

   public GrowingOffsetPermutation.InverseElement getInversePermutationOffsets(long x, int generation, long[] additionalOffsets) {
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      int startGen = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGen];
      int lastOffsetID = -1;
      int lastGeneration = startGen;

      for (int currentGen = startGen; currentGen <= generation; currentGen++) {
         result = generationPermutations[currentGen].getInversePermutation(result);
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (result < deleteOffset) {
            return new GrowingOffsetPermutation.InverseElement(currentGen, result, 0);
         }

         long tmp = result - deleteOffset;
         long offset = additionalOffsets[currentGen];
         if (tmp < offset) {
            lastOffsetID = 1;
            lastGeneration = currentGen;
         }

         if (currentGen >= generation) {
            break;
         }

         result -= deleteOffset;
      }

      return new GrowingOffsetPermutation.InverseElement(lastGeneration, result, lastOffsetID);
   }

   public GrowingOffsetPermutation.InverseElement getInversePermutationOffsets_cachedObj(long x, int generation, long[] additionalOffsets) {
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      int startGen = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGen];
      int lastOffsetID = -1;
      int lastGeneration = startGen;

      for (int currentGen = startGen; currentGen <= generation; currentGen++) {
         result = generationPermutations[currentGen].getInversePermutation(result);
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (result < deleteOffset) {
            return this.cachedElement.set(currentGen, result, 0);
         }

         long tmp = result - deleteOffset;
         long offset = additionalOffsets[currentGen];
         if (tmp < offset) {
            lastOffsetID = 1;
            lastGeneration = currentGen;
         }

         if (currentGen >= generation) {
            break;
         }

         result -= deleteOffset;
      }

      return this.cachedElement.set(lastGeneration, result, lastOffsetID);
   }

   public GrowingOffsetPermutation.InverseElement getInversePermutation(long x, int generation) {
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      int startGen = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGen];

      int currentGen;
      for (currentGen = startGen; currentGen <= generation; currentGen++) {
         long tmp = generationPermutations[currentGen].getInversePermutation(result);
         result = tmp;
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (tmp < deleteOffset) {
            return new GrowingOffsetPermutation.InverseElement(currentGen, tmp);
         }

         if (currentGen < generation) {
            result = tmp - deleteOffset;
         }
      }

      return new GrowingOffsetPermutation.InverseElement(currentGen - 1, result);
   }

   public GrowingOffsetPermutation.InverseElement getInversePermutation_cachedObj(long x, int generation) {
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      int startGen = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGen];

      int currentGen;
      for (currentGen = startGen; currentGen <= generation; currentGen++) {
         long tmp = generationPermutations[currentGen].getInversePermutation(result);
         result = tmp;
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (tmp < deleteOffset) {
            return new GrowingOffsetPermutation.InverseElement(currentGen, tmp);
         }

         if (currentGen < generation) {
            result = tmp - deleteOffset;
         }
      }

      return this.cachedElement.set(currentGen - 1, result);
   }

   public long getInversePermutationInGeneration(long x, int generation) {
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      int startGeneration = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGeneration];

      for (int currentGen = startGeneration; currentGen <= generation; currentGen++) {
         long tmp = this.generationPermutations[currentGen].getInversePermutation(result);
         result = tmp;
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (tmp < deleteOffset) {
            return currentGen == generation ? tmp : -1L;
         }

         if (currentGen < generation) {
            result = tmp - deleteOffset;
         }
      }

      return result;
   }

   public boolean isInGenerationOffset(long x, int generation) {
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      int startGeneration = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGeneration];

      for (int currentGen = startGeneration; currentGen <= generation; currentGen++) {
         long tmp = generationPermutations[currentGen].getInversePermutation(result);
         result = tmp;
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (tmp < deleteOffset) {
            return currentGen == generation;
         }

         if (currentGen < generation) {
            result = tmp - deleteOffset;
         }
      }

      return false;
   }

   public boolean isInAnyGenerationOffset(long x, int generation) {
      long[] defaultDeleteOffsets = this.defaultDeleteOffsets;
      BijectivePermutation[] generationPermutations = this.generationPermutations;
      int startGeneration = this.getStartGeneration(x);
      long result = x - this.defaultDeleteOffsetSums[startGeneration];

      for (int currentGen = startGeneration; currentGen <= generation; currentGen++) {
         long tmp = generationPermutations[currentGen].getInversePermutation(result);
         result = tmp;
         long deleteOffset = defaultDeleteOffsets[currentGen];
         if (tmp < deleteOffset) {
            return true;
         }

         if (currentGen < generation) {
            result = tmp - deleteOffset;
         }
      }

      return false;
   }

   private int getStartGeneration(long x) {
      long[] totalSizesPerGeneration = this.totalSizesPerGeneration;
      int startGen = totalSizesPerGeneration.length - 1;

      while (startGen > 0 && x < totalSizesPerGeneration[startGen - 1]) {
         startGen--;
      }

      return startGen;
   }

   public BijectivePermutation[] getInternalPermutations() {
      return this.generationPermutations;
   }

   public long getPermutationSize(int generation) {
      return this.generationPermutationsMAX[generation];
   }

   public long[] getTotalSizesPerGeneration() {
      long[] copy = new long[this.totalSizesPerGeneration.length];
      System.arraycopy(this.totalSizesPerGeneration, 0, copy, 0, this.totalSizesPerGeneration.length);
      return copy;
   }

   public static void main(String[] args) {
      int generations = 100;
      long initSize = 40L;
      long growthFactor = 3L;
      long[] sizesPerGen = new long[generations];
      sizesPerGen[0] = initSize;

      for (int i = 1; i < generations; i++) {
         sizesPerGen[i] = sizesPerGen[i - 1] + growthFactor;
      }

      long[] offsets = new long[sizesPerGen.length];
      Arrays.fill(offsets, 2L);
      GrowingOffsetPermutation gp = new GrowingOffsetPermutation(sizesPerGen, offsets, new Random(1242L));
      MyBitSet delIDs = BitSetFactory.getBitSet();

      for (int gen = 0; gen < generations; gen++) {
         System.out.println("Generation: " + gen + " max: " + sizesPerGen[gen] + " offset: " + (gen > 0 ? offsets[gen - 1] : 0L));

         for (int j = 0; j < gp.getInternalPermutations()[gen].getMax(); j++) {
            int val = (int)gp.getPermutation(j, gen);
            GrowingOffsetPermutation.InverseElement invPerm = gp.getInversePermutation(val, gen);
            System.out
               .print(
                  " p: "
                     + j
                     + "->"
                     + val
                     + "("
                     + (gen > 0 ? val + offsets[gen - 1] : val)
                     + ")"
                     + "->"
                     + invPerm.permutationResult
                     + "("
                     + invPerm.generation
                     + ")"
                     + (delIDs.get(val) ? " !!!wasAlreadyDeleted!" : "")
                     + " isIn(anny)Offset? "
                     + gp.isInAnyGenerationOffset(val, gen)
               );
            if (j < offsets[gen]) {
               delIDs.set(val);
               System.out
                  .print(
                     " del -> verify: "
                        + invPerm.permutationResult
                        + "("
                        + invPerm.generation
                        + ")"
                        + "<"
                        + offsets[gen]
                        + ":"
                        + (invPerm.permutationResult < offsets[gen])
                  );
            }

            System.out.println();
         }
      }

      for (int gen = 0; gen < generations; gen++) {
         System.out.println("Generation: " + gen + " max: " + sizesPerGen[gen]);

         for (int id = 0; id < sizesPerGen[gen]; id++) {
            GrowingOffsetPermutation.InverseElement invPerm = gp.getInversePermutation(id, gen);
            System.out
               .println(
                  "ID="
                     + id
                     + " inv:"
                     + invPerm.permutationResult
                     + "(gen:"
                     + invPerm.generation
                     + ")\tdel? : "
                     + delIDs.get(id)
                     + "\t isInAnyGenOffset? "
                     + gp.isInAnyGenerationOffset(id, gen)
                     + " \t isInGenerationOffset? "
                     + gp.isInGenerationOffset(id, gen)
                     + "\t getInversePermutationInGeneration:"
                     + gp.getInversePermutationInGeneration(id, gen)
               );
         }
      }
   }

   public class InverseElement {
      public int generation;
      public long permutationResult;
      public int offsetArrayID;

      public InverseElement(int generation, long element) {
         this.generation = generation;
         this.permutationResult = element;
      }

      public InverseElement(int generation, long element, int offsetArrayID) {
         this.generation = generation;
         this.permutationResult = element;
         this.offsetArrayID = offsetArrayID;
      }

      protected GrowingOffsetPermutation.InverseElement set(int generation, long element, int offsetArrayID) {
         this.generation = generation;
         this.permutationResult = element;
         this.offsetArrayID = offsetArrayID;
         return this;
      }

      protected GrowingOffsetPermutation.InverseElement set(int generation, long element) {
         this.generation = generation;
         this.permutationResult = element;
         return this;
      }

      @Override
      public int hashCode() {
         int hash = 217 + (int)(this.permutationResult ^ this.permutationResult >>> 32);
         hash = 31 * hash + this.offsetArrayID;
         return 31 * hash + this.generation;
      }

      @Override
      public boolean equals(Object obj) {
         if (!(obj instanceof GrowingOffsetPermutation.InverseElement)) {
            return false;
         } else {
            GrowingOffsetPermutation.InverseElement other = (GrowingOffsetPermutation.InverseElement)obj;
            return other.generation == this.generation && other.offsetArrayID == this.offsetArrayID && other.permutationResult == this.permutationResult;
         }
      }

      @Override
      public String toString() {
         return StaticHelper.toString_(this);
      }
   }
}
