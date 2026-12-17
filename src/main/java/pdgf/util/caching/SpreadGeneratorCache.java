package pdgf.util.caching;

import java.util.concurrent.locks.ReentrantLock;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dbSchema.Field;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.SpreadGenerator;

public class SpreadGeneratorCache {
   private static final int referenceType;
   private static final ReferenceMap spreadCache;
   private ReentrantLock lock = new ReentrantLock();
   private SpreadGenerator sg = new SpreadGenerator();
   private static final SpreadGeneratorCache me;

   private SpreadGeneratorCache() {
   }

   public static SpreadGeneratorCache instance() {
      return me;
   }

   public long[] getSpread(int updateID, Field field, int count, long range) throws SpreadGeneratorCache.CacheOverflowException {
      SpreadGeneratorCache.IntTripple key = new SpreadGeneratorCache.IntTripple(updateID, field.getFieldID(), field.getParent().getTableID());
      this.lock.lock();

      long[] spread;
      try {
         spread = (long[])spreadCache.get(key);
         if (spread == null) {
            spread = this.getTimeSpread(updateID, field, count, range);
            spreadCache.put(key, spread);
         }
      } finally {
         this.lock.unlock();
      }

      return spread;
   }

   private long[] getTimeSpread(int updateID, Field field, int count, long range) throws SpreadGeneratorCache.CacheOverflowException {
      AbstractPDGFRandom rng = field.getNewElementRng(1234L);
      SeedingStrategy seedStrat = field.getProject().getSeedingStrategy();
      rng.setSeed(seedStrat.getUpdateSeed(updateID, field.getFieldID(), field.getParent().getTableID()));

      try {
         return this.sg.spread(count, range, 1L, range / count, rng);
      } catch (OutOfMemoryError var9) {
         throw new SpreadGeneratorCache.CacheOverflowException("Count ' " + count + " to big. Ran out of memory.", var9);
      }
   }

   public long getRequiredStorageSize(long count) {
      return this.sg.getRequiredStorageSize(count);
   }

   static {
      int selectedType = 2;
      String p = System.getProperty("SpreadGeneratorCache.ReferenceType");
      if (p != null) {
         try {
            int num = Integer.parseInt(p);
            if (num >= 0 && num < 3) {
               selectedType = num;
            }
         } catch (NumberFormatException var3) {
         }
      }

      referenceType = selectedType;
      spreadCache = new ReferenceMap(0, referenceType);
      me = new SpreadGeneratorCache();
   }

   public static class CacheOverflowException extends Exception {
      public CacheOverflowException(String msg, Throwable e) {
         super(msg, e);
      }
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
         } else if (!(o instanceof SpreadGeneratorCache.IntTripple)) {
            return false;
         } else {
            SpreadGeneratorCache.IntTripple that = (SpreadGeneratorCache.IntTripple)o;
            return this.x == that.x && this.y == that.y && this.z == that.z;
         }
      }

      @Override
      public int hashCode() {
         return ((527 + this.x) * 31 + this.y) * 31 + this.z;
      }

      @Override
      public String toString() {
         return "x: " + this.x + " y: " + this.y + " z: " + this.z;
      }
   }
}
