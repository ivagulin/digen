package pdgf.core.dataGenerator.worker;

import org.apache.log4j.Logger;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public final class RowWorker extends AbstractWorker {
   private final Logger log = Logger.getLogger(RowWorker.class);
   private static final boolean DEBUG = false;
   private int lastTableID = Integer.MIN_VALUE;
   private Table currentTable_c = null;
   private Generator[] currentGens_c;
   private FieldValueDTO[][] currentFvDTOsPerRowData_c;

   public RowWorker(int workUnitMaxSize, Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      super(workUnitMaxSize, p, workerCount, workerID, scheduler, metaScheduler);
   }

   @Override
   protected final void doWorkUnit(WorkUnit workUnitwu) throws Exception {
      int currentTableID = workUnitwu.tableID;
      if (currentTableID < 0) {
         throw new RuntimeException("" + StaticHelper.d("K+xRbEt1p9f2R0jfkLXHHVeilGeWzk5knzZuVxmXTmo6g/kgBMyQwjlcVHFPdj9e2cj14xGd+gZJ") + "");
      } else {
         long workUnitRowStart = workUnitwu.rowStart;
         long workUnitRowStop = workUnitwu.rowStop;
         int updateID = workUnitwu.updateID;
         long sortingID = workUnitwu.sortingID;
         this.checkCache(currentTableID);
         GenerationContext generationContext = this.generationContext_cached;
         generationContext.setUpdateID(updateID);
         FieldValueDTO[][] fvDTOsPerRowDTO = this.currentFvDTOsPerRowData_c;
         Generator[] generators = this.currentGens_c;
         int lastFieldIDinTable = generators.length;
         RowDataDTO[] rDTOs = this.rowDataDTOCache;
         int posInWorkunitArrays = 0;

         for (long currentRowID = workUnitRowStart; currentRowID <= workUnitRowStop; currentRowID++) {
            if (!this.running) {
               return;
            }

            FieldValueDTO[] fvDTOs = fvDTOsPerRowDTO[posInWorkunitArrays];
            RowDataDTO rowData = rDTOs[posInWorkunitArrays];
            rowData.set(currentRowID, fvDTOs);
            generationContext.setRowIDinfo(currentRowID, currentRowID);

            for (int currentFieldId = 0; currentFieldId < lastFieldIDinTable; currentFieldId++) {
               FieldValueDTO currFieldValueDto = fvDTOs[currentFieldId];
               currFieldValueDto.reset();
               generators[currentFieldId].getNextValue(currentRowID, updateID, generationContext, currFieldValueDto);
            }

            this.append(rowData, sortingID);
            posInWorkunitArrays++;
         }

         this.flush(sortingID);
      }
   }

   private void checkCache(int currentTableID) {
      if (currentTableID != this.lastTableID || this.lastTableID < 0) {
         this.lastTableID = currentTableID;
         this.currentTable_c = this.project.getTable(currentTableID);
         Field[] fields = this.currentTable_c.getFields();
         Generator[] gens = new Generator[fields.length];

         for (int i = 0; i < gens.length; i++) {
            gens[i] = fields[i].getGenerator();
         }

         this.currentGens_c = gens;
         this.currentFvDTOsPerRowData_c = this.getFieldValueDTOs(currentTableID);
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
