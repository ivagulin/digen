package pdgf.core.dataGenerator;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.log4j.Logger;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dbSchema.Table;
import pdgf.util.StaticHelper;
import pdgf.util.math.BijectivePermutation;

public class CDCUpdateProducer extends Thread {
   private static final Logger log = Logger.getLogger(CDCUpdateProducer.class);
   private static final boolean DEBUG = false;
   private Thread self;
   private final BlockingQueue<WorkUnit> queue;
   protected final AtomicBoolean finished = new AtomicBoolean(false);
   protected final int updateID;
   private final int workUnitSize;
   private Update[] updates;
   private int updatesCache_pos = 0;
   private int workerCount;
   protected UpdateBlackBox ubb;
   public long currentSortingID;

   public CDCUpdateProducer(UpdateBlackBox ubb, int updateID, BlockingQueue<WorkUnit> q, int suggestMaxWorkunitSize, int workers) {
      super(
         ""
            + StaticHelper.d("+bdxscap1Eg7V0YBGcT86yQ3zBnUGEk=")
            + ""
            + (ubb.getTable() != null ? ubb.getTable().getName() : "" + StaticHelper.d("7aA3c39QXQPDyA==") + "")
            + ""
            + StaticHelper.d("7BUCylbsQPjk")
            + ""
            + updateID
            + ""
            + StaticHelper.d("w6M/EvQKkk79bRGoMEJhPINtTK6dJwLn")
            + ""
      );
      this.setPriority(pdgf.util.Constants.CONCURRENT_PRODUCER_PRIORITY);
      this.setDaemon(false);
      this.currentSortingID = 0L;
      this.ubb = ubb;
      this.queue = q;
      this.self = this;
      this.updateID = updateID;
      this.workerCount = workers;
      this.workUnitSize = calcAdaptiveWorkUnitSize(ubb, updateID, suggestMaxWorkunitSize, workers);
      this.updates = new Update[this.workUnitSize];
   }

   private static int calcAdaptiveWorkUnitSize(UpdateBlackBox ubb, int updateID, int suggestedWUSize, int workerCount) {
      long rowsInUpdated = ubb.getRowsInUpdate(updateID);
      int workUnitSize = suggestedWUSize;
      if (rowsInUpdated < workerCount) {
         workUnitSize = 1;
      } else if (rowsInUpdated / (suggestedWUSize * workerCount) < 5L) {
         workUnitSize = (int)(rowsInUpdated / (workerCount * 5));
         workUnitSize = workUnitSize < 1 ? 1 : workUnitSize;
      }

      return workUnitSize;
   }

   public UpdateBlackBox.RowIDProvider getRowIdMappigProvider() {
      if (this.getClass() != CDCUpdateProducer.class) {
         throw new IllegalAccessError(
            ""
               + StaticHelper.d("AVlRWjzYGcAG8te7Ytq3Cjm/")
               + ""
               + this.getClass().getName()
               + ""
               + StaticHelper.d("FGY2e73M+JoNooCjLzdLZIgvxXeZJ7xkbKrGzyAhqvyuiQQwrexIsYJZLlocoS3ltvIAEIYhhjSeB3tGZzR9p+Rpf5wKLAzo")
               + ""
         );
      } else {
         return CDCUpdateProducer.DefaultRowIDProivder.INSTANCE;
      }
   }

   public boolean finished() {
      return this.finished.get();
   }

   @Override
   public void run() {
      UpdateBlackBox ubb = this.ubb;
      Table table = ubb.getTable();
      int table_ID = table.getTableID();
      int updateID = this.updateID;
      long maxIDLastUpdate = updateID > 0 ? ubb.getMaxID(updateID - 1) : -1L;
      long maxRowIDLastUpdate = updateID > 0 ? ubb.getMaxRowID(updateID - 1) : -1L;
      if (updateID == 0) {
         long historicalSize = ubb.getRowsInUpdate(updateID);
         if (pdgf.util.Constants.VALIDATE_MODE && pdgf.util.Constants.VALIDATE_MODE_VERBOSE) {
            log.warn(
               ""
                  + StaticHelper.d("ENLXUUfWjg/YIgw3TjKoj1cXdX1qVa14yaH14MueCcCsNYnwgVku")
                  + ""
                  + updateID
                  + ""
                  + StaticHelper.d("/45JLk7jpUjLAmJVu7foobM7C0fnKQ==")
                  + ""
                  + historicalSize
                  + ""
                  + StaticHelper.d("DuNRiwj7lHdZUmQVjGKpgK8aU0cMO/pVzQ==")
                  + ""
                  + 0
                  + ""
                  + StaticHelper.d("0IPfNxZ7mb3DUTZKXZpFJrs=")
                  + ""
                  + table_ID
                  + ""
                  + StaticHelper.d("m8+ZqxVUXTPIT643ma7DJIOa4ldxmx6FnZ4=")
                  + ""
                  + historicalSize
            );
         }

         this.generateOnlyNewUpdates(ubb, updateID, maxIDLastUpdate, -1L, historicalSize, table_ID);
      } else {
         UpdateBlackBox.ACTION action = null;
         long rowsInUpdate = ubb.getRowsInUpdate(updateID);
         long newIDsThisUpdate = ubb.getNewIDsCountInUpdate(updateID);
         if (table.getNewPercentage() == 100.0) {
            if (pdgf.util.Constants.VALIDATE_MODE && pdgf.util.Constants.VALIDATE_MODE_VERBOSE) {
               log.warn(
                  ""
                     + StaticHelper.d("J5IJTTyV/wD5DsRVU+BbKy/ldAbrbAvfU36whwt5z7QmqZXjdBjj")
                     + ""
                     + updateID
                     + ""
                     + StaticHelper.d("T8KcMHilf+meFcIAnYmXB4UqaEH23w==")
                     + ""
                     + rowsInUpdate
                     + ""
                     + StaticHelper.d("ilgR0A9iE6eGXGugUXveQ6Nkv5CocM2z8g==")
                     + ""
                     + maxIDLastUpdate
                     + ""
                     + StaticHelper.d("VObY8jgBQNgxi4pwgBvudSQ=")
                     + ""
                     + table_ID
                     + ""
                     + StaticHelper.d("BAK59dd2XwTH3P8iIA9hG7HYWoqktPIdpOo=")
                     + ""
                     + newIDsThisUpdate
               );
            }

            this.generateOnlyNewUpdates(ubb, updateID, maxIDLastUpdate, maxRowIDLastUpdate, rowsInUpdate, table_ID);
         } else {
            long changeIDsThisUpdate = ubb.getChangedIDsCountInUpdate(updateID);
            BijectivePermutation perm = ubb.getUpdateLinesPermutation(updateID);
            long changedOffset = newIDsThisUpdate + changeIDsThisUpdate;
            long newPos = 0L;

            for (long currentRow = 0L; currentRow < rowsInUpdate; currentRow++) {
               long permVal = perm.getPermutation(currentRow);
               long getActionIDIDX;
               if (permVal < newIDsThisUpdate) {
                  getActionIDIDX = newPos++;
                  action = UpdateBlackBox.ACTION.ACTION_NEW;
               } else if (permVal >= newIDsThisUpdate && permVal < changedOffset) {
                  getActionIDIDX = permVal - newIDsThisUpdate;
                  action = UpdateBlackBox.ACTION.ACTION_CHANGE;
               } else {
                  getActionIDIDX = permVal - changedOffset;
                  action = UpdateBlackBox.ACTION.ACTION_DELETE;
               }

               Update tmpUp = ubb.getNewUpdateObject(action, updateID, currentRow, rowsInUpdate, maxRowIDLastUpdate, table_ID, getActionIDIDX);
               this.enqueueUpdate(tmpUp);
            }
         }
      }

      this.finishUpdate();
      this.finished.set(true);
      if (pdgf.util.Constants.SELF_MONITORING_ENABLED) {
         String key = this.getClass().getName() + '#' + table.getName();
         SelfMonitoring.instance().storeThreadInfo(key);
         key = this.getClass().getName() + "" + StaticHelper.d("BRhhypbT/gaWVKxc") + "";
         SelfMonitoring.instance().storeThreadInfo(key);
      }
   }

   public long getGeneratedRows() {
      return this.ubb.getRowsInUpdate(this.updateID);
   }

   protected void generateOnlyNewUpdates(UpdateBlackBox ubb, int updateID, long maxIDLastUpdate, long maxROWIDLastUpdate, long rowsInUpdate, int table_ID) {
      UpdateBlackBox.ACTION action = UpdateBlackBox.ACTION.ACTION_NEW;
      long lastID = maxIDLastUpdate + rowsInUpdate;
      if (pdgf.util.Constants.VALIDATE_MODE && pdgf.util.Constants.VALIDATE_MODE_VERBOSE) {
         log.warn(
            ""
               + StaticHelper.d("hHAu7wWHaWXV9lZMN274j9Gb03P0tVdm6SyTgX+e/EzOh2OkQuQM9bUv/tghTKgtbdUyDy0g+fiNdtYV")
               + ""
               + updateID
               + ""
               + StaticHelper.d("YV8s+8pTtulOw/XfHbmP88SA6WTCeQo=")
               + ""
               + rowsInUpdate
               + ""
               + StaticHelper.d("Rz7dLQR154YXlmvibSWw3PNG17dsOhoMp1k=")
               + ""
               + maxIDLastUpdate
               + ""
               + StaticHelper.d("ksDow8Mh81jeySVetkpT59U=")
               + ""
               + lastID
               + ""
               + StaticHelper.d("AT8ANG0lOOak8pE2WEJWcwXwWTTKFz63yw==")
               + ""
               + (maxIDLastUpdate + 1L)
               + ""
               + StaticHelper.d("G/y4cmadOtJMFg==")
               + ""
               + lastID
               + ""
               + StaticHelper.d("6108nSyHkE2L")
               + ""
         );
      }

      long row = 0L;

      for (long id = maxIDLastUpdate + 1L; id <= lastID; id++) {
         if (pdgf.util.Constants.VALIDATE_MODE && updateID != ubb.getNewInWhichUpdateID(id)) {
            throw new IllegalArgumentException(
               ""
                  + StaticHelper.d("wmRfRlMrV0vQhbYs3oMbnhZ23VgSqR6i/dz1OM20QT/2TTHV92qojFoeEjOX3YG9UKKf4RezubYBmn6IBeEMSoZyshxtdTfRzx0=")
                  + ""
                  + ""
                  + StaticHelper.d("4h3ToGuAFDZXs9ED9uNL+j94jJfo")
                  + ""
                  + id
                  + ""
                  + StaticHelper.d("eqw5v33svY1eYIcmZ2oN1WTa1VSSgrrsgUqhvKTR4/0f4GMtYuKF/AdwQCbKlGlx1/XP7IlE+d5AJIjO")
                  + ""
                  + updateID
                  + ""
                  + StaticHelper.d("rwpG/g+wJ18O+8II")
                  + ""
                  + ubb.getNewInWhichUpdateID(id)
                  + ""
                  + StaticHelper.d("Z2OTurZ+9pNPGP7GkGS5jFQNJOc/Vj3NLU4kiHy9f3k9etoxiUY=")
                  + ""
                  + ""
                  + StaticHelper.d("GC6qVR8rLnavMmbjm3hBi44=")
                  + ""
                  + maxIDLastUpdate
                  + ""
                  + StaticHelper.d("YunDI+VqDHGm2MxFnN4MsIc=")
                  + ""
                  + lastID
                  + ""
                  + StaticHelper.d("EOily3HFnp4NXJSrdF488sMVwAaXxqwMlrhk")
                  + ""
                  + ubb.getNewIDsCountInUpdate(updateID)
                  + ""
                  + StaticHelper.d("nXOL/DSP0tGn")
                  + ""
                  + ubb
            );
         }

         Update tmpUp = ubb.getNewUpdateObject(id, action, updateID, row++, rowsInUpdate, maxROWIDLastUpdate, table_ID);
         if (pdgf.util.Constants.VALIDATE_MODE) {
            Update verify = ubb.getUpdate(id, updateID);
            if (!verify.equals(tmpUp)) {
               throw new IllegalArgumentException(
                  ""
                     + StaticHelper.d("UUCJs60/fZOjDXB1QTNWbEJSlusBZ9i5oZffcE9TPytVE1TVxxcAJA81kfnV6kMKNYM7BOQPXxkbP3Jon6+iih6iZ2+n47doC6Q=")
                     + ""
                     + ""
                     + StaticHelper.d("+pUQd4DnMEDq9npetB7VlH/VRzCu6+ms0CzdO5Yeki2Eak/890srRMdrgPZTxWWkB6dr9cRXgh0KfSTsR3VWuGPyCX0Bqq8/MA==")
                     + ""
                     + id
                     + ""
                     + StaticHelper.d("GB0AIQ0qta9G3b1RuFHGARc=")
                     + ""
                     + updateID
                     + ""
                     + StaticHelper.d("OPMBqNgUFhQ3aw1B")
                     + ""
                     + ubb.getNewInWhichUpdateID(id)
                     + ""
                     + StaticHelper.d("4XISzlO5A3KxgGnrkeIiXm8v8FeSAzbCNsRdigwE02LSKRpZnkQ=")
                     + ""
                     + ""
                     + StaticHelper.d("crNo+xhWG3BYqj1+ID8KOLE=")
                     + ""
                     + maxIDLastUpdate
                     + ""
                     + StaticHelper.d("OCAuz6v2v80vXAs/cfMFBTY=")
                     + ""
                     + lastID
                     + ""
                     + StaticHelper.d("UyVbQhoeooO6ANuuevVUfGTPicCrw7BHWE18")
                     + ""
                     + ubb.getNewIDsCountInUpdate(updateID)
                     + ""
                     + StaticHelper.d("WBBLe2pBT+/P59XDjR8vQP5RRC5bdup8LA==")
                     + ""
                     + tmpUp
                     + ""
                     + StaticHelper.d("wYSxO+LWFMmmJB6mEXFp8uuBfyLrZJ9Pp2YT2fVaFl2YVwqqPOg=")
                     + ""
                     + verify
                     + ""
                     + StaticHelper.d("GbPgwZsIbOiq")
                     + ""
                     + ubb
               );
            }
         }

         this.enqueueUpdate(tmpUp);
      }
   }

   protected void enqueueUpdate(Update u) {
      this.updates[this.updatesCache_pos++] = u;
      if (this.updatesCache_pos == this.workUnitSize) {
         try {
            this.queue.put(new WorkUnit(this.currentSortingID++, this.updates));
         } catch (InterruptedException var3) {
            log.fatal(var3);
         }

         this.updates = new Update[this.workUnitSize];
         this.updatesCache_pos = 0;
      }
   }

   protected void finishUpdate() {
      if (this.updatesCache_pos > 0) {
         Update[] lastUpdates = new Update[this.updatesCache_pos];
         System.arraycopy(this.updates, 0, lastUpdates, 0, this.updatesCache_pos);

         try {
            this.queue.put(new WorkUnit(this.currentSortingID++, lastUpdates));
         } catch (InterruptedException var3) {
         }
      }

      Update[] poisonPill = new Update[]{new Update(true)};

      try {
         for (int i = 0; i < this.workerCount; i++) {
            this.queue.put(new WorkUnit(this.currentSortingID++, poisonPill));
         }
      } catch (InterruptedException var4) {
      }

      this.updates = new Update[this.workUnitSize];
      this.updatesCache_pos = 0;
   }

   private static class DefaultRowIDProivder implements UpdateBlackBox.RowIDProvider {
      private static final CDCUpdateProducer.DefaultRowIDProivder INSTANCE = new CDCUpdateProducer.DefaultRowIDProivder();

      @Override
      public long getRowID(long id, int updateID, UpdateBlackBox.ACTION action, UpdateBlackBox updateBB) {
         if (updateBB.getClass() != UpdateBlackBox.class) {
            throwInvalidInstanceExecption(updateBB);
         }

         updateBB.validateUpdateID(updateID);
         if (updateID == 0) {
            return id;
         } else {
            BijectivePermutation perm = updateBB.getUpdateLinesPermutation(updateID);
            long newOffset = updateBB.getNewIDsCountInUpdate(updateID);
            long row = -1L;
            switch (action) {
               case ACTION_NEW:
                  row = this.newCase(id, updateID, updateBB, perm, newOffset);
                  break;
               case ACTION_CHANGE:
                  row = this.changeCase(id, updateID, updateBB, perm, newOffset);
                  break;
               case ACTION_DELETE:
                  row = this.deleteCase(id, updateID, updateBB, perm, newOffset);
                  break;
               default:
                  this.throwInvalidActionException(updateBB);
            }

            if (row < 0L) {
               this.throwIllegalRowException(id, updateID, action, updateBB, row);
            }

            return row;
         }
      }

      private long deleteCase(long id, int updateID, UpdateBlackBox updateBB, BijectivePermutation perm, long newOffset) {
         long changedOffset = newOffset + updateBB.getChangedIDsCountInUpdate(updateID);
         long permIDX2 = updateBB.getDeletedPerm().getInversePermutation(id, updateID - 1).permutationResult;
         permIDX2 += changedOffset;
         return perm.getInversePermutation(permIDX2);
      }

      private long changeCase(long id, int updateID, UpdateBlackBox updateBB, BijectivePermutation perm, long newOffset) {
         long permIDX = updateBB.getDeletedPerm().getInversePermutation(id, updateID - 1).permutationResult - updateBB.getDeletedPerm_offsets()[updateID - 1];
         permIDX += newOffset;
         return perm.getInversePermutation(permIDX);
      }

      private long newCase(long id, int updateID, UpdateBlackBox updateBB, BijectivePermutation perm, long newOffset) {
         long destPos = id - updateBB.getMaxID(updateID - 1) - 1L;
         long rowsInUpdate = updateBB.getRowsInUpdate(updateID);
         if (newOffset == rowsInUpdate) {
            return destPos;
         } else {
            long newPos = 0L;

            for (long currentRow = 0L; currentRow < rowsInUpdate; currentRow++) {
               long permVal = perm.getPermutation(currentRow);
               if (permVal < newOffset && newPos++ == destPos) {
                  return currentRow;
               }
            }

            return -1L;
         }
      }

      public void throwIllegalRowException(long id, int updateID, UpdateBlackBox.ACTION action, UpdateBlackBox updateBB, long row) {
         UpdateBlackBox.ActionTupel at = updateBB.getLastAction(id, updateID);
         throw new IllegalArgumentException(
            updateBB.getNodeInfo()
               + ""
               + StaticHelper.d("IXZzL1iYqsyyZwvYpDkW4TOZDq4YOYAtIoZ/oOB4vvJkjbkyrpIqcFBiTvqalbOblS8cagvVOwTU/fJXAeSpz+yn")
               + ""
               + row
               + ""
               + StaticHelper.d("zWeGU1jXxdT1Relscg==")
               + ""
               + id
               + ""
               + StaticHelper.d("cylxbE+OVcINYK0O2rEEOQzwKw==")
               + ""
               + updateID
               + ""
               + StaticHelper.d("MPVgRLSB2kXMfiY3YucPLnM=")
               + ""
               + action.name()
               + ""
               + StaticHelper.d("c1ljIwRSCWyK06aUNDVAaAPpF5nkIRm1HT3wNQ==")
               + ""
               + at.getUpdateID()
               + ""
               + StaticHelper.d("NNO/mjkpiwm7rNHKKruMFJM=")
               + ""
               + at.getAction().name()
               + ""
               + StaticHelper.d("54Sj4FfzaiyI")
               + ""
         );
      }

      public void throwInvalidActionException(UpdateBlackBox updateBB) {
         throw new IllegalArgumentException(
            updateBB.getNodeInfo()
               + ""
               + StaticHelper.d("BWWagIDwqXoHkkB2hSa5L6C42TamPz246cCdOPrOD/Yg77/KOl3o/xwPaCAt8WHag4b5OdsK5goRCr0HVlVkVqjgfq80MpAqyuSjkQi7YHJC8hw=")
               + ""
         );
      }

      public static void throwInvalidInstanceExecption(UpdateBlackBox updateBB) throws IllegalAccessError {
         throw new IllegalAccessError(
            ""
               + StaticHelper.d("MtyL1RrCkc1ABdM6z2KvtEqe6tRejN7nMn4mmfqhI4mfTK3wYvdj2V2tCREyFPDhjpwnz44M8V0wPdvz")
               + ""
               + UpdateBlackBox.class.getSimpleName()
               + ""
               + StaticHelper.d("MUF9NUEN6wEe+oBD9VV3uyYTAAASR7D637Anq1+WBqnlxCCteg==")
               + ""
               + updateBB.getClass().getName()
         );
      }
   }
}
