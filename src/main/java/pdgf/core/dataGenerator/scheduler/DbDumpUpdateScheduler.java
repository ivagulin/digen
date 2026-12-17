package pdgf.core.dataGenerator.scheduler;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Logger;
import pdgf.common.events.UpdateProgress;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dataGenerator.worker.DbDumpRowWorker;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.NotSupportedException;
import pdgf.core.parser.BooleanParser;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.bitset.MyBitSet;

public class DbDumpUpdateScheduler extends Scheduler {
   private static final boolean DEBUG = false;
   private static final String NODE_PARSER_excludeDeletedIds = "" + StaticHelper.d("eSGYATwI5zFwSBf0rsievIAkGGvXpzR7eQ==") + "";
   private static final String NODE_PARSER_excludeDeletedIds_desc = ""
      + StaticHelper.d("hHIj1eBEjM3+ouHL90mlV+noLdA7Vu8Jf9IkixEcA9HNZbAm8n6mtTy7VWWeJJ/yf5A1JAyQsFjIO7tjDzAU6ASerwkFFmIFtjLiVOI=")
      + "";
   private final Logger log = Logger.getLogger(DefaultScheduler.class);
   private BlockingQueue<WorkUnit> updatesQueue = null;
   private boolean withoutDeletedIDs;
   private DbDumpUpdateScheduler.DbDumpProducer producer;
   private AtomicLong rowsDone = new AtomicLong(0L);
   private long generatingRowCount;
   private int deletedIDsCache_tableID = -1;
   private int deletedIDsCache_lastUpdateID = 0;
   private MyBitSet deletedIDsCache = null;

   public DbDumpUpdateScheduler() throws ConfigurationException {
      super(
         Constants.CONCURRENT_SCHED_DEFAULT_WORKUNIT_SIZE,
         ""
            + StaticHelper.d(
               "Fgs4f8mEVLp/CfDAmSoiRYL2oX2pSnkdeozT3zwUCW4zQwVntx13HCKIL4eqg4Ce5fEOgQQzXa2hToj0l/ZwfLVB2K23cioRr2DOrvlBYjWLQgMV/ZEackrFNwQsfETRMhHkg1evp0BbR1MHC3XlIdVHCs+364Eq/LN5SU7FX+bqKAkTL1HzQmOGNGZiPXlbAFcLmNljEkKN2eyTk9tAzmMZACGd"
            )
            + "",
         true
      );
   }

   @Override
   public WorkUnit getNextWorkunit(int workerID, WorkUnit workerWU) {
      try {
         WorkUnit wu = this.updatesQueue.take();
         if (wu.updates != null && wu.updates[0].isLastUpdate()) {
            wu.pause = true;
            this.generationFinished();
         } else {
            this.rowsDone.addAndGet(wu.subWus.length);
         }

         return wu;
      } catch (InterruptedException var4) {
         this.log.fatal(var4);
         return null;
      }
   }

   @Override
   public void start() {
      super.start();
      if (this.updatesQueue == null) {
         this.updatesQueue = Constants.BLOCKING_QUEUES_STRATEGY.getDefaultInstance(
            Constants.CONCURRENT_SCHED_QUEUE_SIZE_PER_WORKER * this.getWorkerCount(), WorkUnit.class
         );
      }

      Partition schedulerWU = this.getCurrentSchedulerWU();
      this.generatingRowCount = DbDumpUpdateScheduler.DbDumpProducer.getRowsInUpdate(
         schedulerWU.updateID, this.getProject().getTable(schedulerWU.tableID).getUpdateBlackBox(), this.withoutDeletedIDs
      );
      this.producer = new DbDumpUpdateScheduler.DbDumpProducer(
         this.updatesQueue, this.getWorkunitSize(), this.getWorkerCount(), this.getProject(), schedulerWU.tableID, schedulerWU.updateID, this.withoutDeletedIDs
      );
      this.producer.start();
   }

   @Override
   public boolean isPauseSupported() {
      return false;
   }

   @Override
   public void stop() throws NotSupportedException {
      if (this.producer != null) {
         this.producer.stopMe();
      }

      super.stop();
   }

   @Override
   public void pause() throws NotSupportedException {
      throw new NotSupportedException("" + StaticHelper.d("C9Y2b1es+QwEbZmF0n5pq/1/fwiLyw6A3CVvoEbuBaDkXDVOp1r/tw==") + "");
   }

   @Override
   public UpdateProgress getProgress() throws NotSupportedException {
      if (this.rowsDone != null && this.schedulerWU != null) {
         long currentRow = this.rowsDone.get();
         long elapsedTime = 1L + (this.stopped ? this.stopTime - this.startTime : System.currentTimeMillis() - this.startTime);
         String tableName = this.getProject().getTable(this.schedulerWU.tableID).getName();
         return new UpdateProgress(tableName, this.schedulerWU.updateID, this.startTime, elapsedTime, 0L, this.generatingRowCount, currentRow);
      } else {
         return null;
      }
   }

   @Override
   public AbstractWorker getNewSchedulerWorker(Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      return new DbDumpRowWorker(this.getWorkunitSize(), p, workerCount, workerID, scheduler, metaScheduler);
   }

   @Override
   public Class getSchedulerWorkerClass() {
      return DbDumpRowWorker.class;
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new BooleanParser(false, true, NODE_PARSER_excludeDeletedIds, NODE_PARSER_excludeDeletedIds_desc, this) {
         @Override
         public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
            DbDumpUpdateScheduler.this.withoutDeletedIDs = value;
         }
      });
   }

   @Override
   public long getFirstSortingIDForPartition(Partition wu) {
      return 0L;
   }

   static class DbDumpProducer extends Thread {
      WorkUnit[] batch;
      int batch_pos = 0;
      private int sortingID;
      private int workUnitSize;
      private BlockingQueue<WorkUnit> queue;
      AtomicBoolean finished = new AtomicBoolean(false);
      private boolean notStoped = true;
      private int workerCount;
      private Project project;
      private int tableID;
      private int updateID;
      private boolean withoutDeleted;

      public DbDumpProducer(BlockingQueue<WorkUnit> q, int workUnitSize, int workers, Project p, int tableID, int updateID, boolean withoutDeleted) {
         this.setPriority(pdgf.util.Constants.CONCURRENT_PRODUCER_PRIORITY);
         this.setDaemon(false);
         this.queue = q;
         this.workUnitSize = workUnitSize;
         this.workerCount = workers;
         this.project = p;
         this.tableID = tableID;
         this.updateID = updateID;
         this.withoutDeleted = withoutDeleted;
         this.batch = new WorkUnit[workUnitSize];
         this.setName(this.getClass().getName());
      }

      public void stopMe() {
         this.notStoped = false;
      }

      public boolean finished() {
         return this.finished.get();
      }

      @Override
      public void run() {
         this.sortingID = 0;
         this.notStoped = true;
         this.finished.set(false);
         UpdateBlackBox updateBB = this.project.getTable(this.tableID).getUpdateBlackBox();
         long maxID = updateBB.getMaxID(this.updateID);
         long time = System.currentTimeMillis();
         long currentRow = 0L;

         for (long id = 0L; id <= maxID && this.notStoped; id++) {
            if (!this.withoutDeleted || !updateBB.isAlreadyDeleted(id, this.updateID)) {
               WorkUnit wu = new WorkUnit(id, currentRow, this.tableID, this.updateID, currentRow, currentRow);
               currentRow++;
               this.enqueue(wu);
            }
         }

         time = System.currentTimeMillis() - time + 1L;
         this.finish();
         this.finished.set(true);
      }

      public static long getRowsInUpdate(int updateID, UpdateBlackBox updateBB, boolean withoutDeleted) {
         return withoutDeleted ? updateBB.getExistingIDsCount(updateID) : updateBB.getMaxID(updateID);
      }

      protected void enqueue(WorkUnit u) {
         this.batch[this.batch_pos++] = u;
         if (this.batch_pos == this.workUnitSize) {
            try {
               this.queue.put(new WorkUnit((long)(this.sortingID++), this.batch));
            } catch (InterruptedException var3) {
               var3.printStackTrace();
            }

            this.batch = new WorkUnit[this.workUnitSize];
            this.batch_pos = 0;
         }
      }

      protected void finish() {
         if (this.batch_pos > 0) {
            WorkUnit[] lastUpdates = new WorkUnit[this.batch_pos];
            System.arraycopy(this.batch, 0, lastUpdates, 0, this.batch_pos);

            try {
               this.queue.put(new WorkUnit((long)(this.sortingID++), lastUpdates));
            } catch (InterruptedException var4) {
            }
         }

         Update[] poisonPill = new Update[]{new Update(true)};

         try {
            for (int i = 0; i < this.workerCount; i++) {
               WorkUnit wu = new WorkUnit((long)(this.sortingID++), poisonPill);
               wu.pause = true;
               this.queue.put(wu);
            }
         } catch (InterruptedException var5) {
         }

         this.batch = new WorkUnit[this.workUnitSize];
         this.batch_pos = 0;
      }
   }
}
