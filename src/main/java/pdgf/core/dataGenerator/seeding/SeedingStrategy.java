package pdgf.core.dataGenerator.seeding;

import java.util.MissingFormatArgumentException;
import org.apache.log4j.Logger;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.StaticHelper;
import pdgf.util.random.PdgfDefaultRandom;

public class SeedingStrategy {
   private static final Logger log = Logger.getLogger(SeedingStrategy.class);
   protected AbstractPDGFRandom rng;
   private Project p;
   protected long projectSeed;
   protected long[] tableSeeds;
   protected long[][] fieldSeeds;
   protected long[][][] updatedSeeds;

   public SeedingStrategy(SeedingStrategy root, Project p) {
      this.p = p;
      this.projectSeed = root.projectSeed;
      this.rng = p.getNewElementRng(this.projectSeed);
      this.tableSeeds = root.tableSeeds;
      this.fieldSeeds = root.fieldSeeds;
      this.updatedSeeds = root.updatedSeeds;
   }

   public SeedingStrategy(Project p) {
      this.p = p;
      this.initialize(p);
   }

   public SeedingStrategy getSeedingStrategy(SeedingScope s, int... params) throws MissingFormatArgumentException {
      switch (s) {
         case PROJECT:
            return new SeedingStrategy(this, this.p);
         case TABLE:
            if (params != null && params.length >= 1) {
               int tID = params[0];
               return new SeedingStrategyTable(this, this.p.getTable(tID));
            }

            throw new MissingFormatArgumentException(
               "" + StaticHelper.d("OETkNBRGFiK2nF9KYwVxxQzA") + "" + s.name() + "" + StaticHelper.d("3wLbb7jlIELKhnUXeOpC0MKwBpb5StyB1PM7eSkzyW7mwqQ=") + ""
            );
         case FIELD:
            if (params != null && params.length >= 2) {
               int tID = params[0];
               int fID = params[1];
               return new SeedingStrategyField(this, this.p.getTable(tID).getField(fID));
            }

            throw new MissingFormatArgumentException(
               ""
                  + StaticHelper.d("kLF4fwskoRJtOm7cPxvZroIb")
                  + ""
                  + s.name()
                  + ""
                  + StaticHelper.d("h4iBt6FpBOiE7ffhoy5te/3nuQuCIwa3BN+JZVpcH3JSGGCXbWQdmHwbvT7o0PjQEw==")
                  + ""
            );
         default:
            throw new RuntimeException("" + StaticHelper.d("tR+NwVLjNyZSmyGjcKNB5t1JdtJ6mJohedjAGUSu24HwN0AHpzOaam4rvgZAQcN2gj8lIgv3rsPI6Yrdd42b5Jsetg==") + "");
      }
   }

   private void initialize(Project p) {
      this.projectSeed = p.getSeed();
      this.rng = p.getNewElementRng(this.projectSeed);
      Table[] tables = p.getTables();
      this.tableSeeds = new long[tables.length];
      this.fieldSeeds = new long[tables.length][];
      this.updatedSeeds = new long[tables.length][][];

      for (int i = 0; i < tables.length; i++) {
         this.initTable(tables[i]);
      }
   }

   private void initTable(Table table) {
      int tableID = table.getTableID();
      Field[] fields = table.getFields();
      this.fieldSeeds[tableID] = new long[fields.length];
      this.updatedSeeds[tableID] = new long[fields.length][];
      int tableLastUpdateID;
      if (table.isIncrementalUpdate()) {
         tableLastUpdateID = table.getUpdateLastID() + 1;
         if (tableLastUpdateID < 0) {
            log.fatal(
               ""
                  + StaticHelper.d("GqtsA9+cvfa/Tqqkp9W001DU0PUny5Y=")
                  + ""
                  + table.getName()
                  + ""
                  + StaticHelper.d("A8A1leizAeFc9wf8QZ/HUMY+09ej2lTNNJzf")
                  + ""
                  + table.getUpdateLastID()
            );
         }
      } else {
         tableLastUpdateID = 1;
      }

      long tableSeed;
      if (table.getSameSeedAsTable() != null) {
         tableSeed = this.rng.nextLongForSeed(table.getSameSeedAsTable().getTableID(), this.projectSeed);
      } else {
         tableSeed = this.rng.nextLongForSeed(tableID, this.projectSeed);
      }

      this.tableSeeds[tableID] = tableSeed;

      for (int j = 0; j < fields.length; j++) {
         int fieldID = fields[j].getFieldID();
         long tmpFieldSeed = this.rng.nextLongForSeed(fieldID, tableSeed);
         this.fieldSeeds[tableID][fieldID] = tmpFieldSeed;
         this.updatedSeeds[tableID][fieldID] = new long[tableLastUpdateID];

         for (int updateID = 0; updateID < tableLastUpdateID; updateID++) {
            long tmpUpdateSeed = this.rng.nextLongForSeed(updateID, tmpFieldSeed);
            this.updatedSeeds[tableID][fieldID][updateID] = tmpUpdateSeed;
         }
      }
   }

   public long getProjectSeed() {
      return this.projectSeed;
   }

   public long getTableSeed(int tableID) {
      return this.tableSeeds[tableID];
   }

   public long getFieldSeed(int fieldID, int tableID) {
      return this.fieldSeeds[tableID][fieldID];
   }

   public long getUpdateSeed(int updateID, int fieldID, int tableID) {
      return this.updatedSeeds[tableID][fieldID][updateID];
   }

   public long getRowSeed(int updateID, long id, int fieldID, int tableID) {
      return this.rng.nextLongForSeed(id, this.updatedSeeds[tableID][fieldID][updateID]);
   }

   public static long getGenericSeed(long rootSeed, long... levelIDs) {
      if (levelIDs == null) {
         return rootSeed;
      } else {
         long curSeed = rootSeed;
         long[] arr$ = levelIDs;
         int len$ = levelIDs.length;

         for (int i$ = 0; i$ < len$; i$++) {
            Long i = arr$[i$];
            curSeed = PdgfDefaultRandom.nextLongForSeed_(i, curSeed);
         }

         return curSeed;
      }
   }
}
