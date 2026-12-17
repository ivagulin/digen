package pdgf.core.dataGenerator.scheduler;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Logger;
import pdgf.common.NumberUtils;
import pdgf.common.events.UpdateProgress;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.CDCUpdateProducer;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dataGenerator.worker.UpdateRowWorker;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class UpdateScheduler extends Scheduler {
   private final Logger log = Logger.getLogger(UpdateScheduler.class);
   private static final int WORKUNIT_SIZE = Constants.CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE;
   private BlockingQueue<WorkUnit> updatesQueue;
   private AtomicLong rowsDone = new AtomicLong(0L);
   private long startRow = 0L;
   private long generatingRowCount;

   public UpdateScheduler() throws ConfigurationException {
      super(
         WORKUNIT_SIZE,
         ""
            + StaticHelper.d(
               "UHylbZu7lECwdrx1HjVEvLGnxvg3L9cQcCUeY5dI6BbyqWQed07cuIIFjSc+qlSmXtDaqyki01nyTPLW4uz+74QMzbk4bPMYPMXy+uk5DYo723HlhlnjXyeZ4jgXbwty3L+IUxQ6dNihXGbEa6CTN3F1uAABg2QSk4BhvzBf/6hMzzEH3cPgix6XW1RXflbHGlk7CB1DfRUHtFRiO2FUPlWd/m5HSQ2NnoivnZnkT9YO7qZhuoSet6QF/P2x/15RUW89Tfl+xUhrFF59f2FSyPJ7MeXg4cHExSsBqVQ="
            )
            + "",
         true
      );
   }

   @Override
   public WorkUnit getNextWorkunit(int workerID, WorkUnit workerDTO) {
      try {
         WorkUnit wu = this.updatesQueue.take();
         if (wu.updates[0].isLastUpdate()) {
            wu.pause = true;
            this.generationFinished();
         }

         this.rowsDone.addAndGet(wu.updates.length);
         return wu;
      } catch (InterruptedException var4) {
         this.log.fatal(var4);
         return null;
      }
   }

   @Override
   public void start() {
      super.start();
      this.rowsDone.set(0L);
      this.startRow = 0L;
      Partition schedWU = this.getCurrentSchedulerWU();
      int updateID = schedWU.updateID;
      long rowStart = schedWU.rowStart;
      int tableID = schedWU.tableID;
      Table table = this.getProject().getTable(tableID);
      UpdateBlackBox updateBB = table.getUpdateBlackBox();
      this.updatesQueue = Constants.BLOCKING_QUEUES_STRATEGY.getDefaultInstance(
         Constants.CONCURRENT_SCHED_QUEUE_SIZE_PER_WORKER * this.getWorkerCount(), WorkUnit.class
      );
      this.startTime = System.currentTimeMillis();
      CDCUpdateProducer producer = this.startWorkunitProducer(updateID, this.updatesQueue, this.getWorkunitSize(), this.getWorkerCount(), updateBB);
      this.generatingRowCount = producer.getGeneratedRows();
      producer.start();
      if (Constants.CONCURRENT_BENCHMARK_PRODUCER) {
         long benchTime = System.nanoTime();
         long count = 0L;

         try {
            while (true) {
               WorkUnit wu = this.updatesQueue.take();
               count++;
               if (wu.updates[0].isLastUpdate()) {
                  this.updatesQueue.put(wu);
                  break;
               }
            }
         } catch (InterruptedException var15) {
            var15.printStackTrace();
         }

         benchTime = System.nanoTime() - benchTime;
         long throughput = (long)((double)count * TimeUnit.SECONDS.toNanos(1L) / benchTime);
         this.log
            .info(
               ""
                  + StaticHelper.d("YuQihDKrXQQq43jpQOwMsZ0HtRkgDBI0m/AnO5nOxHAs4zhFY2SXAHu/Ad3x4JGPrw==")
                  + ""
                  + count
                  + ""
                  + StaticHelper.d("enU0q2WJoYjLEFciPSs=")
                  + ""
                  + NumberUtils.formatNanoTime(benchTime)
                  + ""
                  + StaticHelper.d("uYxqkRmex34A1ke3R8IfQUfAsYqO")
                  + ""
                  + throughput
            );
      }
   }

   private CDCUpdateProducer startWorkunitProducer(
      int updateID, BlockingQueue<WorkUnit> updatesQueue, int workunitSize, int workerCount, UpdateBlackBox updateBB
   ) {
      return updateBB.getUpdates(updateID, updatesQueue, workunitSize, workerCount);
   }

   @Override
   public void stop() {
      super.stop();
   }

   @Override
   public void pause() {
   }

   @Override
   public boolean isPauseSupported() {
      return false;
   }

   @Override
   public UpdateProgress getProgress() {
      if (this.schedulerWU != null) {
         int tableID = this.schedulerWU.tableID;
         if (tableID >= 0) {
            long curRow = this.rowsDone.get();
            long elapsedTime = 1L + (this.stopped ? this.stopTime - this.startTime : System.currentTimeMillis() - this.startTime);
            String tableName = this.getProject().getTable(tableID).getName();
            return new UpdateProgress(tableName, this.schedulerWU.updateID, this.startTime, elapsedTime, this.startRow, this.generatingRowCount, curRow);
         }
      }

      return null;
   }

   @Override
   public void schedulerWorkUnitChanged(Partition schedulerWU) throws ConfigurationException {
      super.schedulerWorkUnitChanged(schedulerWU);
      if (!this.getProject().getTable(schedulerWU.tableID).isIncrementalUpdate()) {
         throw new ConfigurationException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("lRwTNvWRB+iEbIhGes8VKM4JQd0xW3F5T6xGWTmhk5SSGszhm935Qon8ymxVEpNb1sKWMYA/aPbVlwb4u2fsIq9Z")
               + ""
               + Table.ATTRIBUTE_PARSER_type
               + ""
               + StaticHelper.d("NnadTNMYhgwgsCA=")
               + ""
               + Table.NODE_PARSER_table
               + ""
               + StaticHelper.d("LDk0lP2XwAaC")
               + ""
               + Table.ATTRIBUTE_PARSER_type
               + ""
               + StaticHelper.d("KddIUG89EkolQQ==")
               + ""
               + Table.Type.Update
               + ""
               + StaticHelper.d("1A4zmmhPVM3TnEKCHlh7m5bKmexlblQD3LWGwhla4OfASiI23sW/Ik79gRS7zj5GcEO7zg==")
               + ""
         );
      }
   }

   @Override
   public AbstractWorker getNewSchedulerWorker(Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      return new UpdateRowWorker(this.getWorkunitSize(), p, workerCount, workerID, scheduler, metaScheduler);
   }

   @Override
   public Class getSchedulerWorkerClass() {
      return UpdateRowWorker.class;
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.getParent() instanceof Table && !((Table)this.getParent()).isIncrementalUpdate()) {
         throw new ConfigurationException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("SU/UB+G1+BeM+NhY6T99S3b54Bm/MWr8TX+GE+y2F1MQFnRHQGCLU1BWqVDF4jiAs0nxrsY+qoiKfIHzl3pP7b7E")
               + ""
               + Table.ATTRIBUTE_PARSER_type
               + ""
               + StaticHelper.d("UsQHC0Vzpl8z+ko=")
               + ""
               + Table.NODE_PARSER_table
               + ""
               + StaticHelper.d("WVCBfNofSwtY")
               + ""
               + Table.ATTRIBUTE_PARSER_type
               + ""
               + StaticHelper.d("SYTbDnD9x3x3QA==")
               + ""
               + Table.Type.Update
               + ""
               + StaticHelper.d("6TdUZ0E3Uq/QER/axZGcBVmXp9L6R5kdqIlYNBIv+ghs4DJva9AogGiDbRlIyNplQCwmuQ==")
               + ""
         );
      }
   }

   @Override
   protected void initStage0_configParsers() {
   }

   @Override
   public long getFirstSortingIDForPartition(Partition wu) {
      return 0L;
   }
}
