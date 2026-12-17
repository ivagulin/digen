package pdgf.core.dataGenerator.scheduler;

import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import pdgf.common.events.UpdateProgress;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dataGenerator.worker.RowWorker;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.NotSupportedException;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class DefaultScheduler extends Scheduler {
   private final boolean DEBUG = false;
   private final Logger log = Logger.getLogger(DefaultScheduler.class);
   private static final int WORKUNIT_SIZE = Constants.CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE;
   private AtomicLong curRow = new AtomicLong(0L);
   private Table currentTable = null;

   public DefaultScheduler() throws ConfigurationException {
      super(
         WORKUNIT_SIZE,
         ""
            + StaticHelper.d(
               "uOxz77cEQG3eHO5byrEfTqrLqu+dxU1vxCCbpZ4jww5KshEuJSFAKd28/c7hRw/tLOUG8rTslW8RwPSSJuxMjI96foXZIdOdIvkootx0p1p3kHVV/aD5HPHoJJOJVA9Buf4/zC3g4FVOIoYgYoeWozDOTQ=="
            )
            + ""
            + Constants.CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE
            + ""
            + StaticHelper.d("lRtIOjXbP5K7aU293tyHRrPM7jq9NEgXXuLO/OYZL050kFbA897jMpASTVMveCRrEoDq0hTUppbuIuoVX+12OA/Cv+KZHDDs84pXN3WF8L6xu8AZ")
            + "",
         false
      );
   }

   @Override
   public WorkUnit getNextWorkunit(int workerID, WorkUnit wu) {
      Partition schedWU = this.schedulerWU;
      long wuFirstRow = this.curRow.getAndAdd(WORKUNIT_SIZE);
      if (wuFirstRow <= schedWU.rowStop && !this.stopped) {
         long wuLastRow = wuFirstRow + WORKUNIT_SIZE - 1L;
         if (wuLastRow > schedWU.rowStop) {
            wuLastRow = schedWU.rowStop;
         }

         wu.set(schedWU.tableID, schedWU.updateID, wuFirstRow, wuLastRow, this.calculateSortingID(wuFirstRow));
      } else {
         wu.set(schedWU.tableID, schedWU.updateID, -1L, -1L);
         wu.pause = true;
         this.generationFinished(schedWU);
      }

      return wu;
   }

   protected void generationFinished(Partition schedWU) {
      if (this.finishedWorkers.incrementAndGet() == this.workerCount) {
         this.stopped = true;
         this.stopTime = System.currentTimeMillis();
         if (this.log.isEnabledFor(Level.DEBUG)) {
            this.log
               .debug(
                  ""
                     + StaticHelper.d("xZYSYMcgZB7dqex1yuouXv5ngZ5vwwTzMqbGIOF64Q==")
                     + ""
                     + schedWU.rowStop
                     + ""
                     + StaticHelper.d("VwEb+/Bg8Ki+da9dcB6yCDuSqFFD8HHa+Qp59g==")
                     + ""
                     + schedWU.rowStop * this.getProject().getTable(schedWU.tableID).getFields().length * 1000L / (this.stopTime - this.startTime + 1L)
               );
         }

         Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
               DefaultScheduler.this.metascheduler.schedulerFinishedSignal();
            }
         });
         t.setPriority(Constants.CONCURRENT_SCHEDULER_SIGNALR_PRIORITY);
         t.start();
      }
   }

   @Override
   public void start() {
      super.start();
   }

   @Override
   public boolean isPauseSupported() {
      return false;
   }

   @Override
   public void stop() throws NotSupportedException {
      this.stopped = true;
   }

   @Override
   public void pause() throws NotSupportedException {
      throw new NotSupportedException("" + StaticHelper.d("oux0yVkdl1HzQU/EIL6FbFqE4rd5SQ9FqVOo5/+FaRgCnbOkHO3gRg==") + "");
   }

   @Override
   public UpdateProgress getProgress() throws NotSupportedException {
      if (this.curRow != null && this.schedulerWU != null) {
         int tableID = this.schedulerWU.tableID;
         if (tableID < 0) {
            return null;
         } else {
            long currentRow = this.curRow.get();
            long elapsedTime = 1L + (this.stopped ? this.stopTime - this.startTime : System.currentTimeMillis() - this.startTime);
            String tableName = this.getProject().getTable(tableID).getName();
            return new UpdateProgress(
               tableName, this.schedulerWU.updateID, this.startTime, elapsedTime, this.schedulerWU.rowStart, this.schedulerWU.rowStop, currentRow
            );
         }
      } else {
         return null;
      }
   }

   @Override
   public void schedulerWorkUnitChanged(Partition schedulerWU) throws ConfigurationException {
      super.schedulerWorkUnitChanged(schedulerWU);
      this.curRow.set(schedulerWU.rowStart);
   }

   @Override
   public long getFirstSortingIDForPartition(Partition schedulerWU) {
      return this.calculateSortingID(schedulerWU.rowStart);
   }

   private long calculateSortingID(long currentRow) {
      return currentRow / WORKUNIT_SIZE;
   }

   @Override
   public Class getSchedulerWorkerClass() {
      return RowWorker.class;
   }

   @Override
   public AbstractWorker getNewSchedulerWorker(Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      return new RowWorker(this.getWorkunitSize(), p, workerCount, workerID, scheduler, metaScheduler);
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   protected void initStage0_configParsers() {
   }
}
