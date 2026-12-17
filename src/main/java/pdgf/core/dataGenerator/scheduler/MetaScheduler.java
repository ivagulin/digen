package pdgf.core.dataGenerator.scheduler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.PDGFProperties;
import pdgf.common.Signaler;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.TableProgress;
import pdgf.common.events.UpdateProgress;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.NotSupportedException;
import pdgf.output.FileOutputIF;
import pdgf.plugin.Output;
import pdgf.plugin.Scheduler;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class MetaScheduler {
   private final Logger log = Logger.getLogger(MetaScheduler.class);
   private static final int UPDATID_HISTORICAL = 0;
   private static final int UPDATID_FIRST_INCREMENTAL = 0;
   private static final boolean DEBUG = false;
   private DataGenerator dataGenerator;
   private Project p;
   private Project[] perWorkerProjects;
   private AbstractWorker[] workers = null;
   private Scheduler[] schedulers;
   private int currentTableID;
   private Partition[] tablesToGenerate;
   private String[] tableToGenerateNames;
   private Scheduler currentlyActiveScheduler;
   private int currTableUpdateID = 0;
   private long starttime = -1L;
   private long tableStartTime = -2147483648L;
   private long updateStartTime = 0L;
   private boolean isPaused;
   private long lastUpdateOutputSize = 0L;
   private long lastTableOutputSize = 0L;
   private long lastProgressReportTime;
   private int progressReport_lastUpdateID;
   private CyclicBarrier allPausedBarrier;
   private Output currentlyActiveOutput;
   private Signaler contextSwitchThread;
   private boolean printContinousInformationOnUpdate = false;
   private static final String blankLine;

   public MetaScheduler(DataGenerator dataGenerator) {
      this.dataGenerator = dataGenerator;
   }

   public void initialize(Project p, Project[] perWorkerProjects, int workerCount) throws ConfigurationException, XmlException {
      this.p = p;
      this.perWorkerProjects = perWorkerProjects;
      this.tableStartTime = -2147483648L;
      this.currentTableID = -1;
      this.currTableUpdateID = 0;
      this.lastUpdateOutputSize = 0L;
      this.updateStartTime = 0L;
      this.lastTableOutputSize = 0L;
      this.starttime = -1L;
      this.currentlyActiveOutput = null;
      this.workers = new AbstractWorker[workerCount];
      this.schedulers = p.getTableSchedulers();

      for (int tableID = 0; tableID < this.schedulers.length; tableID++) {
         this.schedulers[tableID].setMetaScheduler(this);
         this.schedulers[tableID].setPerThreadProjects(perWorkerProjects);
      }
   }

   public void start() throws ConfigurationException {
      ArrayList<Table> tablesToGenerate = new ArrayList<>();

      for (Table table : this.p.getTables()) {
         if (!table.isExcluded()) {
            tablesToGenerate.add(table);
         }
      }

      this.start(tablesToGenerate.toArray(new Table[tablesToGenerate.size()]));
   }

   public void start(Table[] tables) throws ConfigurationException {
      String[] tableNames = new String[tables.length];
      this.tablesToGenerate = new Partition[tables.length];

      for (int i = 0; i < tableNames.length; i++) {
         Table t = tables[i];
         tableNames[i] = t.getName();
         Partition prePartition = t.getScheduler().getPartitioner().getPrePartition(t.getProject(), t);
         Partition nodePartition = t.getScheduler().getPartitioner().getNodePartition(t.getProject(), prePartition);
         this.tablesToGenerate[i] = nodePartition;
      }

      this.tableToGenerateNames = tableNames;
      if (PDGFProperties.getSystemProperty("" + StaticHelper.d("9cvEIHC1r6aZ87mszUcqTIkSrHDlHxapdBlA7n9UKcFdjYNx0ApqoQ4aUtg=") + "", false)) {
         System.out.println("" + StaticHelper.d("ixHyFaH1dMXe8pzovayXi77ZyBZ/gmNmYt2Fhdu6OGca4NxIOR/UP+ywqZ7wmI0BNzhJf3TSGmjRpmqkYY7QU+OxYdygGhZkeAA=") + "");

         for (int i = 0; i < this.tablesToGenerate.length; i++) {
            System.out.println(this.tablesToGenerate[i]);
         }
      }

      this.tableStartTime = -2147483648L;
      this.currentTableID = -1;
      this.currTableUpdateID = 0;
      this.lastUpdateOutputSize = 0L;
      this.starttime = -1L;
      this.reInitializeWorkers(this.schedulers[0], this.p, this.perWorkerProjects, this.p.getWorkers());
      ThreadGroup tg = new ThreadGroup(this.getClass().getSimpleName() + "" + StaticHelper.d("Qz/FN+3UINS/bs7atnQs22SG8ejA7Q==") + "");
      this.isPaused = false;
      this.contextSwitchThread = new Signaler("" + StaticHelper.d("ce2JBel9uRWg11hWoXH4okey5bQ=") + "", tg, false, new Signaler.SignalDispatcher() {
         @Override
         public void doSignal() {
            if (!MetaScheduler.this.isPaused()) {
               try {
                  MetaScheduler.this.nextSchedulerWorkUnit();
               } catch (ConfigurationException var2) {
                  MetaScheduler.this.log.fatal("" + StaticHelper.d("avKG/yBS52R1hgcFrqWreKqi2z/HXUliItLcMhUq") + "", var2);
                  Controller.getInstance().getDataGenerator().stop();
               }
            }
         }
      }) {
         @Override
         public void run() {
            super.run();
            if (pdgf.util.Constants.SELF_MONITORING_ENABLED) {
               SelfMonitoring.instance().storeThreadInfo("" + StaticHelper.d("3iQ5owKSObTejdLwbS7svv+0OyYA5shh") + "");
            }
         }
      };
      this.contextSwitchThread.setPriority(Constants.CONCURRENT_MEATASCHEDULER_SIGNALR_PRIORITY);
      this.contextSwitchThread.start();
      Runnable pausedThread = new Runnable() {
         @Override
         public void run() {
            MetaScheduler.this.contextSwitchThread.signal();
         }
      };
      this.allPausedBarrier = new CyclicBarrier(this.workers.length + 1, pausedThread);
      this.starttime = System.currentTimeMillis();
      this.nextSchedulerWorkUnit();
      String msg = ""
         + StaticHelper.d("bjEtn9EOwjq4/jSGT0TXUAyka53FvG/liLSWKH/nRZmXgQXD/vjDHV6Yfm1AFfJW")
         + ""
         + this.p.getNodeNumber()
         + ""
         + StaticHelper.d("gzqszk/fLo7l")
         + ""
         + this.p.getNodeCount()
         + ""
         + StaticHelper.d("X7DWS6G96qjkjWCtRnaSID4m")
         + ""
         + this.workers.length
         + ""
         + StaticHelper.d("PTRAgOR3RlMZGEi893KdGgq3OALdti998tq7KZIO1g==")
         + "";
      this.log.debug(msg);
   }

   public void stop() {
      this.isPaused = true;
      if (this.currentlyActiveScheduler != null) {
         this.currentlyActiveScheduler.stop();
      }

      if (this.workers != null) {
         for (int i = 0; i < this.workers.length; i++) {
            if (this.workers[i] != null) {
               this.log
                  .trace(
                     ""
                        + StaticHelper.d("tuXcX0ztTtd1QB3kKw==")
                        + ""
                        + this.p.getNodeNumber()
                        + ""
                        + StaticHelper.d("oSmvhrzAYBioYAeHxiY+g/pdcMm8L0IV9vYQ6aYcEBFBu9LlulL1cg==")
                        + ""
                        + (i + 1)
                        + ""
                        + StaticHelper.d("QrBO7mLqIlssm/ckFFl5kUdtyjo=")
                        + ""
                        + this.workers[i].isAlive()
                  );
               this.workers[i].stopWorker();
               this.log
                  .trace(
                     ""
                        + StaticHelper.d("R/hM5Jyc1cJAJy8UKw==")
                        + ""
                        + this.p.getNodeNumber()
                        + ""
                        + StaticHelper.d("EEFDUf1lDvNTAqcRF/DPcK+bXH5fwetOHVtAYBCAGDDpPoLexvExsg==")
                        + ""
                  );
               long start = System.currentTimeMillis();

               try {
                  this.workers[i].join(100L);
               } catch (InterruptedException var7) {
               }

               if (System.currentTimeMillis() - start > 100L) {
                  this.log
                     .trace(
                        ""
                           + StaticHelper.d("yDAwSsnP9s5vC4aTcA==")
                           + ""
                           + this.p.getNodeNumber()
                           + ""
                           + StaticHelper.d("/QR8A22jy0L6BfvBzSDAP430fQiWncSmIwh4BIkcZJw=")
                           + ""
                           + (i + 1)
                           + ""
                           + StaticHelper.d("ev7PBOo6dr4kCzUhfa/dRH7mopcfLNcliGwxudOLUw==")
                           + ""
                     );

                  try {
                     this.workers[i].interrupt();
                     this.workers[i].join(100L);
                  } catch (InterruptedException var5) {
                  } catch (SecurityException var6) {
                     this.log
                        .warn(
                           ""
                              + StaticHelper.d("ay+Nf16R7M8Kilb7yA==")
                              + ""
                              + this.p.getNodeNumber()
                              + ""
                              + StaticHelper.d("Yrdc+0i63F5SjOtivO+8mER2MlEfhW4efbuV+IYzRAU=")
                              + ""
                              + (i + 1)
                              + ""
                              + StaticHelper.d("3qhAW1TQXtguAkuo4u0qzA==")
                              + ""
                        );
                  }
               }
            }
         }

         String msg = ""
            + StaticHelper.d("O4E2EPldlR68wTCkLg==")
            + ""
            + this.p.getNodeNumber()
            + ""
            + StaticHelper.d("KyEDpd062Dy2PhIJufByvVDHJupsWvz1QX33Q5WWUsTNXs54SK0ymUBajA==")
            + "";
         this.log.debug(msg);
      }

      this.stopContextSwitchThread();
   }

   public void pause() {
      this.isPaused = false;
      if (this.currentlyActiveScheduler.isPauseSupported()) {
         try {
            this.currentlyActiveScheduler.pause();
            this.isPaused = true;
         } catch (NotSupportedException var2) {
         }
      }

      if (!this.isPaused) {
         this.log
            .warn(
               ""
                  + StaticHelper.d("27ItectJh+jEcFhzqt2ZdZELiEaHTUqGCHa3r4rDj40UtW2R+t3NbJycUGI1I5LsKA/qcQ==")
                  + ""
                  + this.getTableToGenerate(this.currentTableID).getName()
                  + ""
                  + StaticHelper.d("KgbqrLC3hLmJVvDlhyYZSGdZqyCFXZ0jGw==")
                  + ""
                  + this.currentlyActiveScheduler.getName()
            );
      }
   }

   public boolean isPaused() {
      return this.isPaused;
   }

   public AbstractWorker[] getWorkers() {
      return this.workers;
   }

   private Table getTableToGenerate(int currentTableID) {
      return this.getTableToGenerate(this.tablesToGenerate[currentTableID]);
   }

   private Table getTableToGenerate(Partition wu) {
      return this.p.getTable(wu.tableID);
   }

   public void schedulerFinishedSignal() {
      if (Constants.SELF_MONITORING_ENABLED) {
         String key;
         if (this.currentTableID >= 0) {
            key = this.currentlyActiveScheduler.getClass().getName()
               + ""
               + StaticHelper.d("me6iEE0gxfL1")
               + ""
               + this.getTableToGenerate(this.currentTableID).getName();
         } else {
            key = this.currentlyActiveScheduler.getClass().getName();
         }

         SelfMonitoring.instance().storeThreadInfo(key);
         SelfMonitoring.instance().storeThreadInfo("" + StaticHelper.d("6AxU8/gR+CtMFJ6BRSsx+u+RLbx/qQ==") + "");
      }

      try {
         this.allPausedBarrier.await();
      } catch (InterruptedException var2) {
      } catch (BrokenBarrierException var3) {
      }
   }

   public void schedulerPausedSignal() {
      try {
         this.allPausedBarrier.await();
      } catch (InterruptedException var2) {
      } catch (BrokenBarrierException var3) {
      }
   }

   public void workerPausedSignal(AbstractWorker w) {
      try {
         this.allPausedBarrier.await();
      } catch (InterruptedException var3) {
      } catch (BrokenBarrierException var4) {
      }
   }

   public DataGenerator getDataGenerator() {
      return this.dataGenerator;
   }

   public MetaSchedulerProgress getProgress() {
      if (this.starttime <= 0L) {
         return null;
      } else {
         TableProgress tableProgress = null;
         UpdateProgress updateProgress = null;
         if (this.currentlyActiveScheduler != null) {
            try {
               updateProgress = this.currentlyActiveScheduler.getProgress();
            } catch (NotSupportedException var17) {
            }
         }

         long totalWrittenBytes = this.getTotalWrittenBytes();
         long currentTime = System.currentTimeMillis();
         if (this.tablesToGenerate != null && this.currentTableID < this.tablesToGenerate.length && this.currentTableID >= 0) {
            Table currentTable = this.getTableToGenerate(this.currentTableID);
            boolean isupdateTable = currentTable.isIncrementalUpdate();
            int updateFirstID;
            int updateLastID;
            if (isupdateTable) {
               updateFirstID = currentTable.getUpdateFirstID();
               updateLastID = currentTable.getUpdateLastID();
            } else {
               updateFirstID = 0;
               updateLastID = 0;
            }

            long currentUpdateSize = totalWrittenBytes - this.lastUpdateOutputSize;
            long currentTableByteSize = totalWrittenBytes - this.lastTableOutputSize;
            long tableProccessingTime = 1L + currentTime - this.tableStartTime;
            tableProgress = new TableProgress(
               currentTable.getName(),
               isupdateTable,
               this.tableStartTime,
               tableProccessingTime,
               updateFirstID,
               updateLastID,
               this.currTableUpdateID,
               currentTableByteSize,
               updateProgress
            );
         }

         long totalElapasedTime = 1L + currentTime - this.starttime;
         return new MetaSchedulerProgress(this.tableToGenerateNames, this.currentTableID, this.starttime, totalElapasedTime, totalWrittenBytes, tableProgress);
      }
   }

   public Scheduler getActiveScheduler() {
      return this.currentlyActiveScheduler;
   }

   private void reInitializeWorkers(SchedulerIF s, Project p, Project[] perWorkerProjects, int workerCounlllt) throws ConfigurationException {
      for (int threadID = 0; threadID < this.workers.length; threadID++) {
         if (this.workers[threadID] != null) {
            this.workers[threadID].stopWorker();
            this.workers[threadID] = null;
         }
      }

      for (int threadIDx = 0; threadIDx < this.workers.length; threadIDx++) {
         this.workers[threadIDx] = s.getNewSchedulerWorker(perWorkerProjects[threadIDx], this.workers.length, threadIDx, s, this);
         this.workers[threadIDx].initialize();
      }
   }

   private void nextSchedulerWorkUnit() throws ConfigurationException {
      this.notifyProgressListeners();
      int oldTableID = this.currentTableID;
      int oldTableUpId = this.currTableUpdateID;
      boolean nextTableAvailable = true;
      boolean isNextTable = false;
      if (this.currentTableID >= 0 && this.getTableToGenerate(this.currentTableID).isIncrementalUpdate()) {
         this.currTableUpdateID++;
         if (this.currTableUpdateID > this.getTableToGenerate(this.currentTableID).getUpdateLastID()) {
            nextTableAvailable = this.nextTable();
            isNextTable = true;
         }
      } else {
         nextTableAvailable = this.nextTable();
         isNextTable = true;
      }

      if (nextTableAvailable) {
         Partition schedulerWU = this.tablesToGenerate[this.currentTableID];
         Partition updatePartition = new Partition(schedulerWU);
         updatePartition.setUpdateID(this.currTableUpdateID);
         this.currentlyActiveScheduler.configureWorkTask(updatePartition);
         this.currentlyActiveOutput
            .tableChanged(
               this.getTableToGenerate(this.currentTableID).getTableID(),
               this.currTableUpdateID,
               this.currentlyActiveScheduler.getFirstSortingIDForPartition(updatePartition)
            );
         this.printProgressReport(oldTableID, oldTableUpId, isNextTable);
         this.currentlyActiveScheduler.start();
         this.continueWorkers();
         this.notifyProgressListeners();
      } else {
         this.cleanAfterSuccesfullFinished(oldTableID, oldTableUpId);
      }
   }

   private void notifyProgressListeners() {
   }

   private void cleanAfterSuccesfullFinished(int oldTableID, int oldTableUpId) {
      this.currentTableID = -2147483647;
      this.printProgressReport(oldTableID, oldTableUpId, false);
      if (this.currentlyActiveOutput != null) {
         this.currentlyActiveOutput.tableChanged(-2147483647, -1, -1L);
      }

      new Thread(new Runnable() {
         @Override
         public void run() {
            MetaScheduler.this.stopContextSwitchThread();
            MetaScheduler.this.getDataGenerator().notifyGenerationFinished("" + StaticHelper.d("l5RtL91UyC3ROgktR5J6aywhGspR") + "", true);
         }
      }, "" + StaticHelper.d("hEz8BNAll6cn3HQC/0EaHKTmuGoV9m80DzTkrz7+cBQH0nRsKNDQ3ds5RmceKDi+oBg=") + "").start();
   }

   private void stopContextSwitchThread() {
      if (this.contextSwitchThread != null) {
         this.contextSwitchThread.stopMe();

         try {
            this.contextSwitchThread.join(0L);
         } catch (InterruptedException var2) {
            var2.printStackTrace();
         }

         this.contextSwitchThread = null;
      }
   }

   private boolean nextTable() throws ConfigurationException {
      while (++this.currentTableID < this.tablesToGenerate.length && this.tablesToGenerate[this.currentTableID].isExcluded()) {
      }

      if (this.currentTableID == this.tablesToGenerate.length) {
         return false;
      } else {
         if (this.getTableToGenerate(this.currentTableID).isIncrementalUpdate()) {
            this.currTableUpdateID = this.getTableToGenerate(this.currentTableID).getUpdateFirstID();
         } else {
            this.currTableUpdateID = 0;
         }

         this.tableChanged();
         return true;
      }
   }

   private void tableChanged() throws ConfigurationException {
      this.currentlyActiveScheduler = this.getTableToGenerate(this.currentTableID).getScheduler();
      if (this.getTableToGenerate(this.currentTableID).isIncrementalUpdate() && !this.currentlyActiveScheduler.updatesSupported()) {
         throw new NotSupportedException(
            ""
               + StaticHelper.d("YRwbnX9fTtS6bWZRLbc=")
               + ""
               + this.getTableToGenerate(this.currentTableID).getNodeInfo()
               + ""
               + StaticHelper.d("WVnxcCtmgYjzKu/nbrZ2q0lE5Hg42fs7c9a8+k8WHnvJ2aGtRF5wzqcDuGRZ2zfitb/zH7kvIDs=")
               + ""
               + this.currentlyActiveScheduler.getNodeInfo()
               + ""
               + StaticHelper.d("AX9HvHooLhqo/DNrAM1vDc+cnpYbJuTvvsI5C/K8tfwWd6wNG/q2dKnpKd9laAHL")
               + ""
         );
      } else {
         if (!this.currentlyActiveScheduler.getSchedulerWorkerClass().isInstance(this.workers[0])) {
            this.reInitializeWorkers(this.currentlyActiveScheduler, this.p, this.perWorkerProjects, this.p.getWorkers());
         }

         Output out = this.getTableToGenerate(this.currentTableID).getOutput();
         if (out == null) {
            throw new ConfigurationException(
               ""
                  + StaticHelper.d("UkqF/V3Cp9onOqqRFquxDwk61Mmmw6750g==")
                  + ""
                  + this.getTableToGenerate(this.currentTableID)
                  + ""
                  + StaticHelper.d("sj7liK1g87rlxCM0lq0ohcGZ")
                  + ""
            );
         } else {
            if (this.currentlyActiveOutput != out && this.currentlyActiveOutput != null) {
               try {
                  this.currentlyActiveOutput.tableChanged(-2147483647, -1, -1L);
               } catch (Exception var5) {
                  this.log.fatal(var5);
                  Controller.getInstance().getDataGenerator().stop();
               }
            }

            this.currentlyActiveOutput = out;
            if (this.currentlyActiveOutput.isClosed()) {
               try {
                  this.currentlyActiveOutput.open();
               } catch (IOException var3) {
                  this.log.fatal(var3);
                  Controller.getInstance().getDataGenerator().stop();
               } catch (ConfigurationException var4) {
                  this.log.fatal(var4);
                  Controller.getInstance().getDataGenerator().stop();
               }
            }

            for (int i = 0; i < this.workers.length; i++) {
               this.workers[i].setScheduler(this.currentlyActiveScheduler);
               this.workers[i].setOutput(this.currentlyActiveOutput);
            }
         }
      }
   }

   private final void continueWorkers() {
      for (int i = 0; i < this.workers.length; i++) {
         if (!this.workers[i].isRunning()) {
            if (this.workers[i].hasDied) {
               this.log.fatal("" + StaticHelper.d("J/ttLAkgJjIWIuD0wERJsFDqtkQjbXd0E9GXKdgHVtkg5dv3zJU1FvXJKMyiQZCees3h") + "");
               this.log
                  .debug("" + StaticHelper.d("tH3jRQ7x50pAA28fQCHjzZnlrYlnkviOIBZF/z8Dx1Ylsog0IHiB09xcuyj6p/4k11u2") + "", this.workers[i].callerStackTrace);
            }

            this.workers[i].start();
         } else {
            this.workers[i].resumeWorker();
         }
      }
   }

   private long getTotalWrittenBytes() {
      long size = -1L;
      Output[] outputs = this.p.getTableOutputs();

      for (Output output : outputs) {
         if (output != null && output instanceof FileOutputIF) {
            if (size > -1L) {
               size += ((FileOutputIF)output).getWritenBytes();
            } else {
               size = ((FileOutputIF)output).getWritenBytes();
            }
         }
      }

      return size;
   }

   private void printProgressReport(int generateTableIDX, int generateTableIDXupdateID, boolean isNextTable) {
      long currentTime = System.currentTimeMillis();
      if (isNextTable
         || Constants.GENERATION_PROGRESS_UPDATE_INTERVALL > 0L && currentTime - this.lastProgressReportTime >= Constants.GENERATION_PROGRESS_UPDATE_INTERVALL) {
         this.lastProgressReportTime = currentTime;
         if (this.tableStartTime != -2147483648L) {
            long updateProccessingTime = currentTime - this.updateStartTime;
            updateProccessingTime = updateProccessingTime == 0L ? 1L : updateProccessingTime;
            long totalWrittenBytes = this.getTotalWrittenBytes();
            long currentUpdateSize = totalWrittenBytes - this.lastUpdateOutputSize;
            this.lastUpdateOutputSize += currentUpdateSize;
            StringBuilder sb = new StringBuilder();
            if (this.printContinousInformationOnUpdate) {
               this.printUpdateGenerationProgress(generateTableIDX, generateTableIDXupdateID, updateProccessingTime, currentUpdateSize, sb);
            }

            if (isNextTable && generateTableIDX >= 0 || this.currentTableID == -2147483647) {
               if (this.p.getNodeCount() > 1) {
                  sb.append("" + StaticHelper.d("BooHQlCDjx7a") + "")
                     .append(this.p.getNodeNumber())
                     .append("" + StaticHelper.d("BZOnZVRLvNBg") + "")
                     .append(this.p.getNodeCount())
                     .append("" + StaticHelper.d("04z8ehBsNak39w==") + "");
               }

               long tableProccessingTime = currentTime - this.tableStartTime;
               sb.append("" + StaticHelper.d("L4tew6LddJQrmeOhN3JcjVS4") + "");
               sb.append(generateTableIDX + 1);
               sb.append("" + StaticHelper.d("ApGxTln1B2Dq") + "");
               sb.append(this.tablesToGenerate.length);
               sb.append("" + StaticHelper.d("llnTn/8jCVA+LA==") + "");
               sb.append(this.getTableToGenerate(generateTableIDX).getName());
               sb.append("" + StaticHelper.d("FqnSUcroXK3S25sTkwe5aw==") + "");
               sb.append(NumberUtils.formatTime(tableProccessingTime));
               long currentTableSize = totalWrittenBytes - this.lastTableOutputSize;
               this.lastTableOutputSize += currentTableSize;
               if (currentTableSize > 0L) {
                  sb.append("" + StaticHelper.d("TJyLMfRXDzxF978rg7DsONewMHBG") + "");
                  sb.append(NumberUtils.formatBytes(currentTableSize));
                  sb.append("" + StaticHelper.d("mCqAEKye5TVPLrqvZA7wvWeCs+al9GXp") + "");
                  sb.append(NumberUtils.formatBytesPerMillisecond(tableProccessingTime, currentTableSize));
               }

               if (Constants.SELF_MONITORING_ENABLED) {
                  SelfMonitoring.instance()
                     .storeGenerationInfo(
                        this.getTableToGenerate(generateTableIDX).getName(),
                        tableProccessingTime,
                        currentTableSize,
                        NumberUtils.formatBytesPerMillisecond(tableProccessingTime, currentTableSize)
                     );
               }
            }

            if (Constants.SELF_MONITORING_ENABLED && !this.getTableToGenerate(generateTableIDX).isIncrementalUpdate()) {
               SelfMonitoring.instance()
                  .storeGenerationInfo(
                     this.getTableToGenerate(generateTableIDX).getName(),
                     updateProccessingTime,
                     currentUpdateSize,
                     NumberUtils.formatBytesPerMillisecond(updateProccessingTime, currentUpdateSize)
                  );
            }

            if (sb.length() > 0) {
               this.log.info(sb.toString());
            }
         }

         this.updateStartTime = currentTime;
         if (isNextTable) {
            this.tableStartTime = currentTime;
            this.progressReport_lastUpdateID = 0;
            StringBuilder sbx = new StringBuilder();
            sbx.append("" + StaticHelper.d("2058pci70kGX") + "");
            if (this.p.getNodeCount() > 1) {
               sbx.append("" + StaticHelper.d("6OFW7im+YBoh") + "")
                  .append(this.p.getNodeNumber())
                  .append("" + StaticHelper.d("Uq5840S5v0z0") + "")
                  .append(this.p.getNodeCount())
                  .append("" + StaticHelper.d("IzSuOOnvE5/4tA==") + "");
            }

            sbx.append("" + StaticHelper.d("1TDecNta/dXL48WX1NSmXi0kMA==") + "");
            sbx.append(this.currentTableID + 1);
            sbx.append("" + StaticHelper.d("M8tIFwWfMjfI") + "");
            sbx.append(this.tablesToGenerate.length);
            sbx.append("" + StaticHelper.d("+YvcFWAlDL+UoA==") + "");
            sbx.append(this.getTableToGenerate(this.currentTableID).getName());
            sbx.append("" + StaticHelper.d("EQBNQ4AO4ajCc8I=") + "");
            if (this.getTableToGenerate(this.currentTableID).isIncrementalUpdate()) {
               sbx.append("" + StaticHelper.d("D9zkRmFSa9LpASY5JQrqA/E=") + "");
               if (this.currTableUpdateID == 0) {
                  sbx.append("" + StaticHelper.d("jaM7lWTnCjJJtmb0hD+SJlDr") + "");
               } else {
                  sbx.append(this.currTableUpdateID);
                  sbx.append('/');
                  sbx.append(this.getTableToGenerate(this.currentTableID).getUpdateLastID());
               }
            } else {
               sbx.append("" + StaticHelper.d("ovKckrllN0BDc7M5wNIM") + "");
               sbx.append(this.tablesToGenerate[this.currentTableID].rowStart + 1L).append('-').append(this.tablesToGenerate[this.currentTableID].rowStop + 1L);
               sbx.append("" + StaticHelper.d("lzPxjNGNRyycNfPj") + "");
               sbx.append(this.getTableToGenerate(this.currentTableID).getSize());
            }

            if (sbx.length() > 0) {
               this.log.info(sbx.toString());
            }
         }
      }
   }

   private void printUpdateGenerationProgress(int tableID, int updateID, long updateProccessingTime, long currentUpdateSize, StringBuilder sb) {
      sb.append("" + StaticHelper.d("gICmK9ELLgDOwA==") + "");
      if (this.p.getNodeCount() > 1) {
         sb.append("" + StaticHelper.d("GK+upWm8KUns") + "")
            .append(this.p.getNodeNumber())
            .append("" + StaticHelper.d("mSOHoCXbfp5L") + "")
            .append(this.p.getNodeCount())
            .append("" + StaticHelper.d("fsB1N9Qjsp5WFA==") + "");
      }

      if (this.getTableToGenerate(tableID).isIncrementalUpdate()) {
         sb.append("" + StaticHelper.d("/xCetS8/waHgxQjW22pzjp01") + "");
      } else {
         sb.append("" + StaticHelper.d("JkfEP1i6s/yyVCFBXeblUo4=") + "");
      }

      sb.append(tableID + 1).append("" + StaticHelper.d("TYvFH+bDePXB") + "").append(this.tablesToGenerate.length);
      sb.append("" + StaticHelper.d("R5RBK2z8/jQ1KQ==") + "").append(this.getTableToGenerate(tableID).getName());
      sb.append("" + StaticHelper.d("5uomwXgpLQnq9vM=") + "");
      if (this.getTableToGenerate(tableID).isIncrementalUpdate()) {
         sb.append("" + StaticHelper.d("MhDK5oa7T2OybkXCJrr75w0=") + "");
         if (updateID == 0) {
            sb.append("" + StaticHelper.d("AjQQXDE+6ymBHSd/aHl/OiNC") + "");
         } else {
            sb.append(this.progressReport_lastUpdateID).append('-');
            sb.append(updateID).append('/').append(this.getTableToGenerate(tableID).getUpdateLastID());
            this.progressReport_lastUpdateID = updateID;
         }
      }

      sb.append("" + StaticHelper.d("pA3mCcjwq6UfJr+Ybg==") + "");
      sb.append(NumberUtils.formatTime(updateProccessingTime));
      if (currentUpdateSize > 0L) {
         sb.append("" + StaticHelper.d("knFN8Vl0Une6aqmVOPQD") + "");
         sb.append(NumberUtils.formatBytes(currentUpdateSize));
         sb.append("" + StaticHelper.d("FBTlnDgg3sMNJY2q7ZYy3w==") + "");
         sb.append(NumberUtils.formatBytesPerMillisecond(updateProccessingTime, currentUpdateSize));
      }
   }

   public Output getActiveOutput() {
      return this.currentlyActiveOutput;
   }

   static {
      char[] blank = new char[80];
      Arrays.fill(blank, ' ');
      blank[0] = '\r';
      blankLine = new String(blank);
   }

   private class PausedThread_ extends Thread {
      ReentrantLock lock = new ReentrantLock();
      Condition nextSignal = this.lock.newCondition();
      private boolean doContextSwitch;
      private boolean running = true;

      public PausedThread_(ThreadGroup tg) {
         super(tg, "" + StaticHelper.d("PbiNCQOqCaBj2PguYJovSK7p5BQ1VK6R5yh0jK9QiTOwfQ==") + "");
         this.doContextSwitch = false;
      }

      @Override
      public void run() {
         while (this.running) {
            this.awaitNextSignal();
         }
      }

      private void awaitNextSignal() {
         this.lock.lock();

         try {
            while (!this.doContextSwitch && this.running) {
               this.nextSignal.await();
            }

            this.doContextSwitch = false;
            if (this.running) {
               this.dispatchNextSchedulerWorkUnitCall();
            }
         } catch (InterruptedException var5) {
            this.running = false;
         } finally {
            this.lock.unlock();
         }
      }

      private void dispatchNextSchedulerWorkUnitCall() {
         if (!MetaScheduler.this.isPaused()) {
            try {
               MetaScheduler.this.nextSchedulerWorkUnit();
            } catch (ConfigurationException var2) {
               MetaScheduler.this.log.fatal("" + StaticHelper.d("1uPL2Jvc940WdWE/s1nK+kkS3S9Cdacc5Hbo/AzV") + "", var2);
               Controller.getInstance().getDataGenerator().stop();
            }
         }

         if (pdgf.util.Constants.SELF_MONITORING_ENABLED) {
            SelfMonitoring.instance().storeThreadInfo("" + StaticHelper.d("UvICZF1luKPFdJGi+IoLb3C3a566Znx9bHuX") + "");
         }
      }

      public void doContextSwitch() {
         this.lock.lock();

         try {
            this.doContextSwitch = true;
            this.nextSignal.signal();
         } finally {
            this.lock.unlock();
         }
      }

      public void stopMe() {
         this.lock.lock();

         try {
            this.doContextSwitch = false;
            this.running = false;
            this.nextSignal.signal();
         } finally {
            this.lock.unlock();
         }
      }
   }
}
