package pdgf.util.caching;

import java.util.WeakHashMap;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dbSchema.Field;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.SpreadGenerator;

public class SpreadGeneratorCache_old {
   private static final transient WeakHashMap<SpreadGeneratorCache_old.IntTripple, long[]> spreadCache = new WeakHashMap<>();
   private SpreadGenerator sg = new SpreadGenerator();
   private static final SpreadGeneratorCache_old me = new SpreadGeneratorCache_old();

   private SpreadGeneratorCache_old() {
   }

   public static SpreadGeneratorCache_old instance() {
      return me;
   }

   public long[] getSpread(int updateID, Field field, int count, long range) {
      SpreadGeneratorCache_old.IntTripple key = new SpreadGeneratorCache_old.IntTripple(updateID, field.getFieldID(), field.getParent().getTableID());
      synchronized (spreadCache) {
         long[] spread = spreadCache.get(key);
         if (spread == null) {
            spread = this.getTimeSpread(updateID, field, count, range);
            spreadCache.put(key, spread);
         }

         return spread;
      }
   }

   private long[] getTimeSpread(int updateID, Field field, int count, long range) {
      AbstractPDGFRandom rng = field.getNewElementRng(1234L);
      SeedingStrategy seedStrat = field.getProject().getSeedingStrategy();
      rng.setSeed(seedStrat.getUpdateSeed(updateID, field.getFieldID(), field.getParent().getTableID()));
      return this.sg.spread(count, range, 1L, range / count, rng);
   }

   public long getRequiredStorageSize(long count) {
      return this.sg.getRequiredStorageSize(count);
   }

   private class IntTripple {
      private int x;
      private int y;
      private int z;
      static final long LONG_MASK = 4294967295L;

      public IntTripple(int x, int y, int z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }

      @Override
      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            SpreadGeneratorCache_old.IntTripple that = (SpreadGeneratorCache_old.IntTripple)o;
            if (this.x != that.x) {
               return false;
            } else {
               return this.y != that.y ? false : this.z == that.z;
            }
         } else {
            return false;
         }
      }

      @Override
      public int hashCode() {
         int hashCode = 0;
         hashCode = (int)(31 * hashCode + (this.x & 4294967295L));
         hashCode = (int)(31 * hashCode + (this.y & 4294967295L));
         return (int)(31 * hashCode + (this.z & 4294967295L));
      }
   }
}
