package pdgf.core.dataGenerator.worker;

import org.apache.log4j.Logger;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public final class UpdateRowWorker extends AbstractWorker {
   private final Logger log = Logger.getLogger(UpdateRowWorker.class);
   private static final boolean DEBUG = false;
   private int lastTableID = Integer.MIN_VALUE;
   private Table currentTable = null;
   private Field[] currentFields_Cache;
   private FieldValueDTO[][] FvDTOPerRowData_cache;
   private UpdateBlackBox currentUpdateBB = null;

   public UpdateRowWorker(int workUnitMaxSize, Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      super(workUnitMaxSize, p, workerCount, workerID, scheduler, metaScheduler);
   }

   @Override
   protected final void doWorkUnit(WorkUnit wu) throws Exception {
      if (wu.tableID >= 0) {
         throw new RuntimeException(
            ""
               + StaticHelper.d(
                  "Chj0cX/5t+GpXvjW3pd2nMShyR3pqrG6kfsHUKaPGTPU7oG4Qt5ETN2B6q9dkjL2csfBcjfqMX6LrJWtzRkTzZlgxp+w0Gg87D2iG8o5+coRT4NOGc1wlOP1TSBHGuhXXRRpklwvy0UDd2ufsvBE0rWMJtPxzX62Ie07aaJD9w=="
               )
               + ""
         );
      } else {
         Update[] updates = wu.updates;
         RowDataDTO[] localRDTOs = this.rowDataDTOCache;
         GenerationContext generationContext = this.generationContext_cached;

         for (int i = 0; i < updates.length; i++) {
            if (!this.running) {
               return;
            }

            Update currentUpdate = updates[i];
            int currentTableID = currentUpdate.getTableID();
            if (this.lastTableID < 0 || currentTableID != this.lastTableID) {
               this.currentTable = this.project.getTable(currentTableID);
               this.currentUpdateBB = this.currentTable.getUpdateBlackBox();
               this.currentFields_Cache = this.currentTable.getFields();
               this.FvDTOPerRowData_cache = this.getFieldValueDTOs(currentTableID);
               this.lastTableID = currentTableID;
            }

            Field[] currentFields = this.currentFields_Cache;
            int lastFieldIDinTable = currentFields.length;
            currentUpdate.initialize(this.currentUpdateBB);
            int[] currentFieldUpdateIDs = currentUpdate.getFieldUpdateIDs();
            long currentRowID = currentUpdate.getInUpdateRowID();
            int updateID = currentUpdate.getUpdateID();
            long currentID = currentUpdate.getId();
            FieldValueDTO[] fieldValues = this.FvDTOPerRowData_cache[i];
            RowDataDTO rowData = localRDTOs[i];
            rowData.set(currentRowID, fieldValues, currentUpdate);
            generationContext.setCurRowAndUpdate(currentRowID, currentUpdate);

            for (int fieldID = 0; fieldID < lastFieldIDinTable; fieldID++) {
               FieldValueDTO currFieldValue = fieldValues[fieldID];
               int fieldUpdateID = currentFieldUpdateIDs[fieldID];
               currFieldValue.setUpdateInfo(updateID, fieldUpdateID);
               currentFields[fieldID].getGenerator().getNextValue(currentID, fieldUpdateID, generationContext, currFieldValue);
            }

            this.append(rowData, wu.sortingID);
         }

         this.flush(wu.sortingID);
      }
   }

   @Override
   protected void initialize_() {
   }

   @Override
   public WorkUnit getNewWorkUnit() {
      return new WorkUnit();
   }
}
