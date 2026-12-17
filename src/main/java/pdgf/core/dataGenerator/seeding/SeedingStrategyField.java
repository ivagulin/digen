package pdgf.core.dataGenerator.seeding;

import pdgf.core.dbSchema.Field;

public class SeedingStrategyField extends SeedingStrategy {
   private long tableSeed;
   private long fieldSeed;
   private long[] updatedSeeds;

   public SeedingStrategyField(SeedingStrategy root, Field f) {
      super(root, f.getProject());
      int fieldID = f.getFieldID();
      int tableID = f.getParent().getTableID();
      this.tableSeed = root.tableSeeds[tableID];
      this.fieldSeed = root.fieldSeeds[tableID][fieldID];
      this.updatedSeeds = root.updatedSeeds[tableID][fieldID];
   }

   public long getTableSeed() {
      return this.tableSeed;
   }

   public long getFieldSeed() {
      return this.fieldSeed;
   }

   public long getUpdateSeed(int updateID) {
      return this.updatedSeeds[updateID];
   }

   public long getRowSeed(int updateID, long id) {
      return this.rng.nextLongForSeed(id, this.updatedSeeds[updateID]);
   }
}
