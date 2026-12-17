package pdgf.core.dataGenerator.worker;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Output;
import pdgf.util.StaticHelper;

public abstract class AbstractWorker extends Thread {
   private final Logger log = Logger.getLogger(AbstractWorker.class);
   protected transient volatile boolean running = false;
   public transient volatile boolean hasDied = false;
   protected transient volatile boolean paused = false;
   private ReentrantLock pauseLock = new ReentrantLock();
   private Condition resumeCondition = this.pauseLock.newCondition();
   protected MetaScheduler metaScheduler;
   protected int nodeID;
   protected int workerCount;
   protected int workerID;
   protected GenerationContext generationContext_cached = new GenerationContext();
   private Output output;
   protected DataGenerator dg;
   protected SchedulerIF scheduler;
   protected SeedingStrategy seeding;
   protected Project project;
   private WorkUnit defaultWorkUnit;
   protected boolean logStatistics = true;
   protected long workerStartTime;
   private long timeElapsedWorker;
   private long timeElepasedWU;
   private int workUnitMaxSize;
   protected RowDataDTO[] rowDataDTOCache;
   private FieldValueDTO[][][] fieldValueDTOCache;
   public Throwable callerStackTrace;
   private long workCounter = 0L;

   public AbstractWorker(int workUnitMaxSize, Project p, int workerCount, int workerID, SchedulerIF scheduler, MetaScheduler metaScheduler) throws ConfigurationException {
      this.setProject(p);
      this.setPriority(pdgf.util.Constants.CONCURRENT_WORKER_PRIORITY);
      this.setDaemon(false);
      this.workerCount = workerCount;
      this.workerID = workerID;
      this.scheduler = scheduler;
      this.metaScheduler = metaScheduler;
      this.setName("" + StaticHelper.d("bGtSkb15kgSJD8Uq78s=") + "" + workerID + "" + StaticHelper.d("xaGbAK7VsB6A") + "" + workerCount);
      this.workUnitMaxSize = workUnitMaxSize;
      this.fieldValueDTOCache = new FieldValueDTO[p.getTables().length][][];
   }

   public void initialize() throws ConfigurationException {
      this.paused = false;
      this.defaultWorkUnit = this.getNewWorkUnit();
      this.nodeID = this.project.getNodeNumber();
      this.seeding = this.project.getSeedingStrategy();
      RowDataDTO[] tmp = new RowDataDTO[this.workUnitMaxSize];

      for (int i = 0; i < tmp.length; i++) {
         tmp[i] = new RowDataDTO();
      }

      this.rowDataDTOCache = tmp;
      this.initialize_();
   }

   public abstract WorkUnit getNewWorkUnit();

   protected abstract void initialize_();

   @Override
   public void run() {
      this.running = true;
      this.log
         .debug(
            ""
               + StaticHelper.d("ysr4bXAK7wlOAD6avis=")
               + ""
               + this.nodeID
               + ""
               + StaticHelper.d("gAdQQIXInAZLx7yazUOmwA==")
               + ""
               + (this.workerID + 1)
               + ""
               + StaticHelper.d("KfxChjvLpz0c")
               + ""
               + this.workerCount
               + ""
               + StaticHelper.d("/FgEgTrxL9J5fSvA9fTyGnJCy24KlhM=")
               + ""
         );
      this.setWorkerStartTime(System.currentTimeMillis());

      label46: {
         try {
            while (true) {
               if (!this.running) {
                  break label46;
               }

               this.doWork();
            }
         } catch (Exception var5) {
            this.running = false;
            this.log.fatal("" + StaticHelper.d("+q1zAmfQKU2E2xnrfbKTSJPM4hD60TbNCn7uwNUNcoyWBPaoFEw6m9PO") + "" + this, var5);
            this.assembleDebugInformation(var5);
            Controller.getInstance().doQuitCMD(true);
         } finally {
            this.flushFVDTOCache();
            this.running = false;
            this.hasDied = true;
         }

         return;
      }

      if (pdgf.util.Constants.SELF_MONITORING_ENABLED) {
         long time = this.getTimeElapsedWorker();
         SelfMonitoring.instance().storeThreadInfo(this.getClass().getName() + "" + StaticHelper.d("3c5otqSGLGlkGw0vRD5aRQ==") + "" + this.getWorkerID());
         SelfMonitoring.instance()
            .storeGenerationInfo(
               this.getClass().getName() + "" + StaticHelper.d("73X5UoOCEmjuY8K09xD8pQ==") + "" + this.getWorkerID(),
               "" + StaticHelper.d("oEOTRoohRdsKXpJvI6rGm56WLFMECApWHQ==") + "",
               this.workCounter,
               "" + StaticHelper.d("EESPk/HBhsUehrOoRB+gjSHjYnOZ2jt02mYg") + "",
               this.workCounter * 1000L / time
            );
         SelfMonitoring.instance().storeThreadInfo("" + StaticHelper.d("fTOX/YzguYrQwWLCNlpCvIC9Rg==") + "" + this.getWorkerID());
         SelfMonitoring.instance()
            .storeGenerationInfo(
               "" + StaticHelper.d("NygBLXX3wnUm5hmqqnctlOW6") + "" + this.getWorkerID(),
               "" + StaticHelper.d("lIGThQ2FacHJg5RNrJ0zI4UCFf0+/mYA9A==") + "",
               this.workCounter,
               "" + StaticHelper.d("GcDtTjNF3693oi7l3b7+3kAzNqvBv9fJ/RMP") + "",
               this.workCounter * 1000L / time
            );
      }
   }

   private final void doWork() throws Exception {
      WorkUnit workUnit = this.scheduler.getNextWorkunit(this.workerID, this.defaultWorkUnit);
      if (workUnit.pause) {
         this.paused = workUnit.pause;
         this.flushFVDTOCache();
         this.metaScheduler.workerPausedSignal(this);
         this.awaitContinue();
         workUnit.pause = false;
         this.paused = false;
      } else {
         this.workCounter++;
         this.doWorkUnit(workUnit);
      }
   }

   protected abstract void doWorkUnit(WorkUnit var1) throws IOException, Exception;

   protected void append(RowDataDTO rowDatas, long sortingID) throws IOException {
      this.output.append(rowDatas, sortingID, this.workerID);
   }

   protected void flush(long sortingID) throws IOException {
      this.output.flush(sortingID, this.workerID);
   }

   protected void assembleDebugInformation(Exception e) {
      StringBuilder commandHistory = new StringBuilder();
      List<String[]> l = Controller.getInstance().getCommandHistory();

      for (String s : Controller.getInstance().getStartArguments()) {
         commandHistory.append(s).append(' ');
      }

      commandHistory.append("" + StaticHelper.d("Ugp55oXPsA0R+RHLhTdXobds") + "");

      for (String[] strings : l) {
         for (String string : strings) {
            commandHistory.append(string).append(' ');
         }

         commandHistory.append('\n');
      }

      this.log
         .fatal(
            ""
               + StaticHelper.d("JYnkitoTDu3wZl2vhlDR")
               + ""
               + this.getClass().getName()
               + ""
               + StaticHelper.d("Xa8dDCUZ85kq")
               + ""
               + (this.workerID + 1)
               + ""
               + StaticHelper.d("vHX0gDdecBf0")
               + ""
               + this.workerCount
               + ""
               + StaticHelper.d("kFuy4S7X4zQWt5GKN1iJbDo=")
               + ""
               + this.nodeID
               + ""
               + StaticHelper.d("t+4xvgbJsSBhEjybIgD1E6+jE5aptsBnk7jm+7LrJ1On9iMixcc8vA==")
               + "",
            e
         );
      this.log.debug(commandHistory.toString());
      this.log.debug(pdgf.util.Constants.toStringDebug());
   }

   private void awaitContinue() {
      try {
         this.pauseLock.lockInterruptibly();

         try {
            while (this.paused) {
               this.resumeCondition.await();
            }
         } finally {
            this.pauseLock.unlock();
         }
      } catch (InterruptedException var5) {
      }
   }

   public void stopWorker() {
      this.callerStackTrace = new Throwable();
      this.pauseLock.lock();

      try {
         this.running = false;
         this.paused = false;
         this.resumeCondition.signalAll();
      } finally {
         this.pauseLock.unlock();
      }
   }

   public void resumeWorker() {
      this.pauseLock.lock();

      try {
         this.paused = false;
         this.resumeCondition.signalAll();
      } finally {
         this.pauseLock.unlock();
      }
   }

   public boolean isRunning() {
      return this.running;
   }

   public boolean isPaused() {
      return this.paused;
   }

   public MetaScheduler getMetaScheduler() {
      return this.metaScheduler;
   }

   public void setMetaScheduler(MetaScheduler metaScheduler) {
      this.metaScheduler = metaScheduler;
   }

   public SchedulerIF getScheduler() {
      return this.scheduler;
   }

   public void setScheduler(SchedulerIF scheduler) {
      this.scheduler = scheduler;
   }

   public DataGenerator getDataGenerator() {
      return this.dg;
   }

   public void setDataGenerator(DataGenerator dg) {
      this.dg = dg;
   }

   public Output getOutput() {
      return this.output;
   }

   public void setOutput(Output output) {
      this.output = output;
   }

   public int getWorkerCount() {
      return this.workerCount;
   }

   public int getWorkerID() {
      return this.workerID;
   }

   public SeedingStrategy getSeedingStrategy() {
      return this.seeding;
   }

   public int getNodeID() {
      return this.nodeID;
   }

   public void setNodeID(int nodeID) {
      this.nodeID = nodeID;
   }

   public Project getProject() {
      return this.project;
   }

   public final void setProject(Project project) throws ConfigurationException {
      this.project = project;
      if (!project.isClone()) {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("2Z6Y2Ena91MM/SoWhdRpyvLaGLrQH1pGiRnqp+LfI+JMf1b5ZtuQLPf1NzkK09ZyE/Eb8dNvYpoZNhRRwBDBWUdXk8fGwB8iZbRmld3GGE7SXgSDbeD5zJeQXu7U")
               + ""
         );
      }
   }

   public void setLogStatistics(boolean logStatistics) {
      this.logStatistics = logStatistics;
   }

   public boolean isLogStatistics() {
      return this.logStatistics;
   }

   public long getWorkerStartTime() {
      return this.workerStartTime;
   }

   public long getTimeElapsedWU() {
      return this.timeElepasedWU;
   }

   public void logStatistics(boolean doLogging) {
      this.log.setLevel(Level.WARN);
      this.setLogStatistics(doLogging);
   }

   public long getTimeElapsedWorker() {
      this.timeElapsedWorker = System.currentTimeMillis() - this.workerStartTime;
      this.timeElapsedWorker = this.timeElapsedWorker == 0L ? 1L : this.timeElapsedWorker;
      return this.timeElapsedWorker;
   }

   private void setWorkerStartTime(long currentTimeMillis) {
      this.workerStartTime = currentTimeMillis;
   }

   private void flushFVDTOCache() {
      if (this.fieldValueDTOCache != null) {
         for (int i = 0; i < this.fieldValueDTOCache.length; i++) {
            FieldValueDTO[][] sub = this.fieldValueDTOCache[i];
            if (sub != null) {
               for (int j = 0; j < sub.length; j++) {
                  FieldValueDTO[] subsub = sub[j];
                  if (subsub != null) {
                     for (int k = 0; k < subsub.length; k++) {
                        FieldValueDTO f = subsub[k];
                        if (f != null) {
                           f.reset();
                        }
                     }
                  }
               }
            }
         }
      }

      if (this.rowDataDTOCache != null) {
         for (int ix = 0; ix < this.rowDataDTOCache.length; ix++) {
            RowDataDTO r = this.rowDataDTOCache[ix];
            if (r != null) {
               r.reset();
            }
         }
      }
   }

   public FieldValueDTO[][] getFieldValueDTOs(int tableID) {
      FieldValueDTO[][] result;
      if ((result = this.fieldValueDTOCache[tableID]) == null) {
         Field[] fields = this.project.getTable(tableID).getFields();
         result = new FieldValueDTO[this.workUnitMaxSize][];

         for (int i = 0; i < result.length; i++) {
            FieldValueDTO[] tmp = new FieldValueDTO[fields.length];
            result[i] = tmp;

            for (int fieldID = 0; fieldID < fields.length; fieldID++) {
               tmp[fieldID] = fields[fieldID].getNewFieldValueDTO();
            }
         }

         this.fieldValueDTOCache[tableID] = result;
      }

      return result;
   }

   @Override
   public String toString() {
      return this.getClass().getName()
         + ""
         + StaticHelper.d("YDNOxMu6trFsjAlPUdp19Y3s5w==")
         + ""
         + this.workerID
         + ""
         + StaticHelper.d("kQ6PKJdP/UDI")
         + ""
         + this.workerCount
         + ""
         + StaticHelper.d("lHyXQN6aP6wT5yDe2/Q8R0s=")
         + ""
         + this.nodeID;
   }
}
