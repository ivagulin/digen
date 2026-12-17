package pdgf.core.dataGenerator.seeding;

import pdgf.core.dbSchema.Table;

public class SeedingStrategyTable extends SeedingStrategy {
   private long tableSeed;
   private long[] fieldSeeds;
   private long[][] updatedSeeds;

   public SeedingStrategyTable(SeedingStrategy root, Table t) {
      super(root, t.getProject());
      int tableID = t.getTableID();
      this.tableSeed = root.tableSeeds[tableID];
      this.fieldSeeds = root.fieldSeeds[tableID];
      this.updatedSeeds = root.updatedSeeds[tableID];
   }

   public long getTableSeed() {
      return this.tableSeed;
   }

   public long getFieldSeed(int fieldID) {
      return this.fieldSeeds[fieldID];
   }

   public long getUpdateSeed(int updateID, int fieldID) {
      return this.updatedSeeds[fieldID][updateID];
   }

   public long getRowSeed(int updateID, long id, int fieldID) {
      return this.rng.nextLongForSeed(id, this.updatedSeeds[fieldID][updateID]);
   }
}
