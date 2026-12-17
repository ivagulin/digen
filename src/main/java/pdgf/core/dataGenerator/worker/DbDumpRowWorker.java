package pdgf.core.dataGenerator.worker;

import java.io.IOException;
import org.apache.log4j.Logger;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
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

public final class DbDumpRowWorker extends AbstractWorker {
   private final Logger log = Logger.getLogger(DbDumpRowWorker.class);
   private static final boolean DEBUG = false;
   private long workUnitRowStart;
   private long workUnitRowStop;
   private int lastTableID = Integer.MIN_VALUE;
   private int currentTableID = Integer.MIN_VALUE;
   private Table currentTable = null;
   private RowDataDTO rowData;
   private Field[] currentFields;
   private FieldValueDTO[][] fieldValuesPerRowData;
   private FieldValueDTO[] fieldValues;
   private Update currentUpdate;
   private int[] currentFieldUpdateIDs__;
   private long currentID;
   private UpdateBlackBox updateBB;
   private long currentUpdateID = -1L;

   public DbDumpRowWorker(int workUnitSize, Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      super(workUnitSize, p, workerCount, workerID, scheduler, metaScheduler);
   }

   @Override
   protected final void doWorkUnit(WorkUnit batch) throws IOException {
      for (int i = 0; i < batch.subWus.length; i++) {
         WorkUnit workUnit = batch.subWus[i];
         if (workUnit.tableID < 0) {
            throw new RuntimeException(
               "" + StaticHelper.d("z+h+uUtE+kGl15JqLXMq9kobyaQqZ7L0KCux7+zEBFDZtHT+qY3UoT9Vf8kHEt06U5GJGBw+WiL8s27Su7dJLRYPmvDOJfEh1HK6") + ""
            );
         }

         this.lastTableID = this.currentTableID;
         this.currentTableID = workUnit.tableID;
         this.workUnitRowStart = workUnit.rowStart;
         this.workUnitRowStop = workUnit.rowStop;
         this.generateRows(workUnit, batch.sortingID);
      }

      this.flush(batch.sortingID);
   }

   private final void generateRows(WorkUnit workUnit, long sortingID) throws IOException {
      int pos = 0;

      for (long currentRowID = this.workUnitRowStart; currentRowID <= this.workUnitRowStop; currentRowID++) {
         if (!this.running) {
            return;
         }

         this.currentUpdate = this.createUpdate(workUnit.id, workUnit.updateID, currentRowID);
         this.currentID = this.currentUpdate.getId();
         this.fieldValues = this.fieldValuesPerRowData[pos];
         this.rowData = this.rowDataDTOCache[pos];
         this.rowData.set(currentRowID, this.fieldValues, this.currentUpdate);
         this.generationContext_cached.setCurRowAndUpdate(currentRowID, this.currentUpdate);
         this.generateRow();
         this.append(this.rowData, sortingID);
         pos++;
      }
   }

   private final void generateRow() {
      int updateID = this.currentUpdate.getUpdateID();
      long id = this.currentUpdate.getId();
      int[] fieldUpdateIDs = this.currentUpdate.getFieldUpdateIDs();

      for (int currentFieldId = 0; currentFieldId < this.currentFields.length; currentFieldId++) {
         FieldValueDTO curFieldValueDTO = this.fieldValues[currentFieldId];
         int currentFieldUpdateID = fieldUpdateIDs[currentFieldId];
         curFieldValueDTO.reset();
         curFieldValueDTO.setUpdateInfo(updateID, currentFieldUpdateID);
         this.currentFields[currentFieldId].getGenerator().getNextValue(id, currentFieldUpdateID, this.generationContext_cached, curFieldValueDTO);
      }
   }

   private Update createUpdate(long id, int updateID, long currentRowID) {
      if (this.lastTableID < 0 || this.currentTableID != this.lastTableID) {
         this.currentUpdateID = -1L;
         this.currentTable = this.project.getTable(this.currentTableID);
         this.updateBB = this.currentTable.getUpdateBlackBox();
         this.currentFields = this.currentTable.getFields();
         this.fieldValuesPerRowData = this.getFieldValueDTOs(this.currentTableID);
      }

      if (this.currentUpdateID != updateID) {
         this.currentUpdateID = updateID;
      }

      Update newUpdate = this.updateBB.getUpdate(id, updateID);
      newUpdate.initialize(this.updateBB);
      newUpdate.setInUpdateRowID(currentRowID);
      return newUpdate;
   }

   @Override
   protected void initialize_() {
   }

   @Override
   public WorkUnit getNewWorkUnit() {
      return new WorkUnit();
   }
}
