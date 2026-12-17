package pdgf.core.dataGenerator;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.Signaler;
import pdgf.common.events.GenerationEvent;
import pdgf.common.events.GenerationEventListener;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.ProgressEventListener;
import pdgf.common.io.IOUtil;
import pdgf.common.jmx.PDGFDebugger;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.ProgressStatistics;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.DataGenerationException;
import pdgf.output.FileOutputIF;
import pdgf.output.FileOutputSkeleton;
import pdgf.plugin.Output;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.caching.MemoryAllocatorIF;
import pdgf.util.caching.MemoryManager;
import pdgf.util.math.BijectivePermutation;

public class DataGenerator implements MemoryManager {
   private static final Logger log = Logger.getLogger(DataGenerator.class);
   private Project p = null;
   private Controller c = null;
   private boolean closeAfterFinish = false;
   private MetaScheduler metaScheduler = null;
   private long starttime;
   private long endtime = -2147483648L;
   private boolean isInitialized = false;
   private boolean started = false;
   private boolean successfulFinished = false;
   private List<MemoryAllocatorIF> memoryAllocators = new ArrayList<>();
   private boolean registeringAllowed = true;
   private Project[] perWorkerProjects = null;
   private Queue<GenerationEventListener> generationEventListener = new ConcurrentLinkedQueue<>();
   private Queue<ProgressEventListener> progressEventListeners = new ConcurrentLinkedQueue<>();
   private Signaler keepAliveSignaler;
   private GenerationEvent generationStatus;
   private ProgressStatistics updateProgressThread;
   private static final int MiB_PER_THREAD_recomended = 7000000;
   private static final int MiB_PER_THREAD_min = 5000000;

   public DataGenerator() {
      this.metaScheduler = new MetaScheduler(this);
      Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
         @Override
         public void run() {
            DataGenerator.this.shutdown();
         }
      }, "" + StaticHelper.d("Ew5iqTDeK88zznVvld7C3Qp9NN0=") + ""));
      this.startStatistics(this.metaScheduler, true);
   }

   public DataGenerator(Controller controller, Project project) {
      this();
      this.p = project;
      this.c = controller;
   }

   public synchronized void initialize() throws ConfigurationException, XmlException {
      if (this.started) {
         log.warn(
            "" + StaticHelper.d("ATK24ZSnw+vk2cpFI6OWgCQWs2FaVlqWCOz3yLVvDSCjEhpx30nacMuH4ZfdEw4+7p5ZKykkWEVf8LL4aZtWcPJBN4wGtrDRHTHePwvVdPiUjqypuHk=") + ""
         );
      } else {
         log.info("" + StaticHelper.d("IXO9LGqqKVN1LJqLdgAQyirEv51utVT4Y4Ax4iFY") + "");
         long start = System.currentTimeMillis();
         this.isInitialized = false;
         if (this.p == null) {
            throw new ConfigurationException("" + StaticHelper.d("wqiI8B0za2zzgA7DIUcShwT1ynjqLgtN") + "");
         } else {
            int workerCount = this.initRootProject();
            this.setRegisteringMemoryAllocatorsAllowed(false);
            log.debug(
               ""
                  + StaticHelper.d("ONi0s/p/X5FcBWay7QLrL/9pSiDHrr21jxLSTAypqwdpfImkq1bt0d10i1n0jR0jEa5d6FvG+OQsg5iUSA==")
                  + ""
                  + BijectivePermutation.debug_GetInstanceCount()
            );
            this.perWorkerProjects = null;
            this.perWorkerProjects = this.p.initStage5_ClonePerThread(workerCount);
            log.debug(
               ""
                  + StaticHelper.d("4rcOFx2q4g7qAUKt2oW3Q88Pjh/YlErOLSeAWPlEElUR8Ek2HD7PHhfQxVNdRklcLJt1TnkSlVoEkGkj")
                  + ""
                  + BijectivePermutation.debug_GetInstanceCount()
            );
            this.metaScheduler.initialize(this.p, this.perWorkerProjects, workerCount);
            this.isInitialized = true;
            this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.PARALLEL_INITIALIZATION_FINISHED));
            log.info("" + StaticHelper.d("IhlBM3hz51bpUpx0j2AVrRzvoqs=") + "" + NumberUtils.formatTime(System.currentTimeMillis() - start));
         }
      }
   }

   public int initRootProject() throws ConfigurationException, XmlException {
      this.checkProjectConfigurationPreConds();
      int workerCount = this.p.getWorkers();
      if (workerCount == Integer.MIN_VALUE || workerCount < 1) {
         workerCount = Runtime.getRuntime().availableProcessors();
         this.p.setWorkers(workerCount);
         log.info(
            ""
               + StaticHelper.d("avuVzJzjcup2rnVx/w==")
               + ""
               + this.p.getNodeNumber()
               + ""
               + StaticHelper.d("/NQmmPvIn1+uPEBloB2eAViN1XbgTnjFatUKq848IhYQBRt4w+7Kb4X0rJpshnCkhg8=")
               + ""
               + workerCount
               + ""
               + StaticHelper.d("j7R6Rnumzm8ImCTWeI59sG7fgdPyA6aRkhJl4j7m+jy6OEN5GpeDj6VUz+1YzFLQ7W9F8Y08jfl1yj9nFUA6ML6L")
               + ""
         );
      }

      if (!this.p.isInitialized()) {
         this.p.initStage6_RNGs(workerCount);
         this.p.initStage7_SuperclassInitialize_(workerCount);
         this.p.initStage8_initialize_(workerCount);
      }

      if (!this.p.isInitialized()) {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("UJjB2waYE3nOrGHSnw3NZZCHe4ZVkTzbWkQssxB29LvQBpBQfMpII/v1hclLuwd3R4dBYy0IWHPmZKlWQUP7cxUJAMn1T5nTvoitPtJOSxBD0akA4rACQO0=")
               + ""
               + this.p.getWorkers()
         );
      } else {
         this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.INITIALIZATION_FINISHED));
         log.debug("" + StaticHelper.d("kFUHKWYYDKn2NyGzK5Tahc4B8aHWoZjhJvnLEmieXZnuvTgViCB8bO5PcfxgYTXqlABUfZfrnzfoQ43dc3zRfR3/Tss2v2HwMhRZN2w=") + "");
         return workerCount;
      }
   }

   public synchronized boolean pause() {
      if (!this.started) {
         log.info("" + StaticHelper.d("C/kVG2BS1jabNpI2A43NSUsCeSg7NUN+FBQ08YX4DqsCB2TzpRwf6266aDxTYz6GkQ==") + "");
         return false;
      } else {
         this.metaScheduler.pause();
         this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.GENERATION_PAUSED));
         return this.metaScheduler.isPaused();
      }
   }

   public synchronized boolean start() throws DataGenerationException {
      if (this.started) {
         log.warn("" + StaticHelper.d("PGBoSglr5DiIAtBe9eUSIxxufH3NrlpB6qjNfLOx5cpidJDejYgsvehuYaXkcRharP4xpJGpsvtO5PARfpno3ci9bUJepxK64tk9Ww==") + "");
         return false;
      } else {
         try {
            this.initialize();
            if (!this.isInitialized()) {
               throw new ConfigurationException(
                  ""
                     + StaticHelper.d(
                        "DjbMUbgPJWkitxWnxhmg96B9s3lnjynaaXyNdERp4nvALW3aM+AxmEzQHza4W9JxQuVdX++IwC+bQ2pzQY5hMC4ZweOpXtDpd44V0KuenvIIZS9Oci35zm5j1g=="
                     )
                     + ""
               );
            } else {
               log.warn("" + StaticHelper.d("Qea61DpLO7arLAR+IRfQMPLDILeVaqGxQdiZo57Mv+4t/eTY4vJUx5ulDH0=") + "");
               this.successfulFinished = false;
               this.started = true;
               this.endtime = -2147483648L;
               this.starttime = System.currentTimeMillis();
               this.checktOutputs();
               log.info(
                  ""
                     + StaticHelper.d("/d5xczs+2lggvee4gG2ccoRMctNV")
                     + ""
                     + NumberUtils.formatTime(System.currentTimeMillis() - Controller.getInstance().startTime)
               );
               this.metaScheduler.start();
               this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.GENERATION_STARTED));
               this.resumeStatistics();
               return true;
            }
         } catch (Exception var2) {
            PDGFDebugger.addException(var2, this);
            log.warn(var2.getMessage(), var2);
            log.debug(
               ""
                  + StaticHelper.d("HxafNfUSesBxQsXNaiUukmDLHADXi1CZkIyf/9pbGqY=")
                  + ""
                  + this.getClass().getName()
                  + ""
                  + StaticHelper.d("mfRbzc/pOg2q")
                  + ""
                  + PDGFDebugger.fullDump()
            );
            this.stop();
            throw new DataGenerationException(var2);
         }
      }
   }

   public synchronized boolean isStarted() {
      return this.started;
   }

   public void stop() {
      if (this.started) {
         this.started = false;
         this.stopStatistics(true);
         long timer = System.currentTimeMillis();
         this.shutdown();
         if (this.updateProgressThread != null) {
            this.updateProgressThread.sendStatisticsUpdateToListeners(this.progressEventListeners);
         }

         if (this.successfulFinished) {
            log.warn("" + StaticHelper.d("CBmr60qoJMEkZ+FvOS/+sQw0r+S24nPpBG4eLnW2TO12q2vgb10mmGHczSST") + "" + this.getNodeInfo());
            this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.GENERATION_FINISHED));
            this.outputFinalGenerationReports();
         } else {
            log.warn("" + StaticHelper.d("DgCv2CH3rQwM8LKxfMSMs7vMjc8j3tmnzjJUJJxOpw==") + "" + this.getNodeInfo());
            this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.GENERATION_ABORTED));
         }

         this.endtime = System.currentTimeMillis();
         log.debug("" + StaticHelper.d("f2QLErsJOKFJUpwnFNuz2rHjiogXWas2JhtnvM0x1zxIitEKgbatREUvig==") + "" + NumberUtils.formatTime(this.endtime - timer));
      }
   }

   private static void printGeneratorStatistis(Project[] perWorkerProjects2) {
      String result = StaticHelper.printGenStatisticsProject(perWorkerProjects2[0], true);
      log.info(result);
   }

   private void shutdown() {
      if (this.metaScheduler != null) {
         this.metaScheduler.stop();
      }

      try {
         if (this.p != null) {
            Output[] outs = this.p.getTableOutputs();
            if (outs != null && outs.length > 0) {
               for (Output output : outs) {
                  try {
                     if (output != null) {
                        output.close();
                     }
                  } catch (Exception var12) {
                     var12.printStackTrace();
                  }
               }
            }
         }

         if (Constants.OUTPUT_FILE_CALCMD5) {
            Map<String, String> fileDigests = FileOutputSkeleton.digests;
            synchronized (fileDigests) {
               if (!fileDigests.isEmpty()) {
                  MessageDigest mdALLFiles = null;

                  try {
                     mdALLFiles = MessageDigest.getInstance("" + StaticHelper.d("w0gK4taAIrSMIgk=") + "");
                  } catch (NoSuchAlgorithmException var11) {
                     var11.printStackTrace();
                  }

                  StringBuilder digestsAsString = new StringBuilder();

                  for (Entry<String, String> e : fileDigests.entrySet()) {
                     digestsAsString.append(e.getKey())
                        .append("" + StaticHelper.d("JZvCyVEhvdMk") + "")
                        .append(e.getValue())
                        .append(Constants.DEFAULT_LINESEPARATOR);
                     mdALLFiles.update(e.getValue().getBytes("" + StaticHelper.d("EizE/YWB9FY/1Acdtg==") + ""));
                  }

                  fileDigests.clear();
                  byte[] thedigest = mdALLFiles.digest();
                  String allFilesDigest = StaticHelper.toHexString(thedigest);
                  String fileName = new SimpleDateFormat("" + StaticHelper.d("+uLskfkIy7PkHS6Mn/93v5e5No/Bfvjjwq2KDyGCxj0kH1s=") + "", Locale.GERMANY)
                        .format(new Date())
                     + ""
                     + StaticHelper.d("63B2zXpx8w0H")
                     + ""
                     + allFilesDigest
                     + ""
                     + StaticHelper.d("MBHQ48tmqibSrZCg")
                     + "";
                  File f = IOUtil.newFile(Constants.PDGF_LOG_FOLDER, fileName);
                  FileWriter fw = new FileWriter(f);
                  fw.write("" + StaticHelper.d("8ED7fDISjGEV5Jcr") + "" + StaticHelper.toHexString(thedigest) + Constants.DEFAULT_LINESEPARATOR);
                  fw.write(digestsAsString.toString());
                  fw.flush();
                  fw.close();
                  log.debug(
                     ""
                        + StaticHelper.d("uAEOET0T4akJJTHQBPUAhCI2oTgkNRTjClByP3kh/ErWP6tlUYX3Ic/XyJM1OAHkfc8Nu7djLAGKSvMt")
                        + ""
                        + BijectivePermutation.debug_GetInstanceCount()
                  );
                  log.info(
                     ""
                        + StaticHelper.d("8FlzU5kh3tPvlQVAaNVcsS2t7YZMSY6L+WwYKBqvgdDi3KApXgKd7vJRkNL2mXQ1AXA2TQ==")
                        + ""
                        + allFilesDigest
                        + ""
                        + StaticHelper.d("U3mPIU9A7g8+ogiv030J2d05ZblL2rUR+yl5cE/H6pF1PId/hQAMQENArD9bVQ==")
                        + ""
                        + fileName
                  );
                  log.debug(digestsAsString);
               }
            }
         }
      } catch (IOException var14) {
         log.fatal(var14);
      }
   }

   public synchronized boolean isInitialized() {
      return this.isInitialized;
   }

   public synchronized void setCloseAfterFinish(boolean b) {
      this.closeAfterFinish = b;
   }

   public synchronized boolean getCloseAfterFinish() {
      return this.closeAfterFinish;
   }

   public synchronized void configChanged(boolean schemaConfLoaded, boolean generationConfLoaded) {
      this.isInitialized = false;
      if (!schemaConfLoaded && !generationConfLoaded) {
         this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.NO_CONFIG_LOADED));
      } else if (schemaConfLoaded && !generationConfLoaded) {
         this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.SCHEMA_CONFIG_LOADED));
      } else if (schemaConfLoaded && generationConfLoaded) {
         this.notifyGenerationEventListners(new GenerationEvent(GenerationEvent.GenEvent.GENERATION_CONFIGLOADED));
      }
   }

   public MetaScheduler getMetaScheduler() {
      return this.metaScheduler;
   }

   public Project getProject() {
      return this.p;
   }

   public void setProject(Project p) {
      if (p != null) {
         this.p = p;
      }
   }

   private void checkMemory_() {
      StaticHelper.collectGarbage();
      Runtime runtime = Runtime.getRuntime();
      long maxMemory = runtime.maxMemory();
      long totalMemory = runtime.totalMemory();
      long freeMemory = runtime.freeMemory();
      long memInUse = totalMemory - freeMemory;
      long desiredVM_EDEN_MemSize = 7000000L;
      long desiredVM_EDEN_MemSize_min = 5000000L;
      desiredVM_EDEN_MemSize *= this.p.getWorkers();
      desiredVM_EDEN_MemSize_min *= this.p.getWorkers();
      long maxAll = 0L;
      long[] maxTables = new long[this.p.getTables().length];
      Table curTable = null;

      for (MemoryAllocatorIF allocator : this.memoryAllocators) {
         curTable = allocator.getParentTable();
         if (curTable == null) {
            maxAll += allocator.getMemorySize();
         } else if (!curTable.isExcluded()) {
            maxTables[curTable.getTableID()] += allocator.getMemorySize();
         }
      }

      long maxMemOfAllTables = 0L;

      for (int i = 0; i < maxTables.length; i++) {
         maxMemOfAllTables = Math.max(maxMemOfAllTables, maxTables[i]);
      }

      long oldGenRequired = memInUse + Math.max(maxMemOfAllTables, maxAll);
      oldGenRequired = (long)(oldGenRequired + Math.max(1.0, Math.log(oldGenRequired / 1000L / 1000L)) * 20.0 * 1000.0 * 1000.0);
      long desiredVMMemSize;
      long desiredVMMemSize_min;
      int oldNewRatio;
      if (oldGenRequired < desiredVM_EDEN_MemSize) {
         oldNewRatio = 1;
         desiredVMMemSize_min = desiredVM_EDEN_MemSize_min * 2L;
         desiredVMMemSize = desiredVM_EDEN_MemSize * 2L;
      } else {
         oldNewRatio = (int)(oldGenRequired / desiredVM_EDEN_MemSize);
         desiredVMMemSize_min = oldGenRequired + oldGenRequired / oldNewRatio;
         desiredVMMemSize = desiredVMMemSize_min;
      }

      if (maxMemory < desiredVMMemSize) {
         desiredVMMemSize_min += memInUse;
         desiredVMMemSize += memInUse;
         desiredVMMemSize = desiredVMMemSize * 1024L * 1024L / 1000L / 1000L;
         desiredVMMemSize_min = desiredVMMemSize_min * 1024L * 1024L / 1000L / 1000L;
         String jvmMemSize = (long)Math.ceil(desiredVMMemSize / 1000000.0) + "" + StaticHelper.d("PhsQTbwKAUwR") + "";
         String jvmMemSize_min = (long)Math.ceil(desiredVMMemSize_min / 1000000.0) + "" + StaticHelper.d("tJDeUkhwHKR1") + "";
         String[] args = Controller.getInstance().getStartArguments();
         StringBuilder mainArgumentsString = new StringBuilder();

         for (int i = 0; i < args.length; i++) {
            mainArgumentsString.append(args[i]).append(' ');
         }

         StringBuilder message = new StringBuilder();
         message.append("" + StaticHelper.d("wbe3RPxobqsFwZyWnAgvZByPHVS9TdjlhMyPcPr2m0KKj0xI9qdpg3Q2KlO/G1dBgPsJ5AVoRk/UzjORZpOXG5TDQDP13eUaLqwJmbMZ") + "");
         message.append(this.p.getWorkers());
         message.append("" + StaticHelper.d("1kQ+mrhq/SnlUQx2gLRIOLA6PmvE8qRUQi9P2SY=") + "");
         message.append(NumberUtils.formatBytes(maxMemory));
         message.append(
            ""
               + StaticHelper.d(
                  "IgoUkBrTATBK9mgir54mIqNaFLaRK/k22aTTvpvYy/yBB/uMIa9T84qOtSzXi1z6GMiUctQJZ0Racg4pAySbZQXVe+NYZEO7kBLGTS72iZFXzs2Ga6JK6QEPmYPQE9S/nJqDWsp4VnNKLlFh4q0KATd7iAWeWHJH1Da8/+WLLTg6LGT62hDo6KgYlgI="
               )
               + ""
         );
         message.append("" + StaticHelper.d("Qe1S19kxtB/GXqJFkOrTsb3BnVgA9eLi1OMF422l9uuD35wts6h36xg+k0OAXhiv4hKyTiN/cQ==") + "");
         message.append(jvmMemSize_min);
         message.append("" + StaticHelper.d("O68FjKqZPB2Ru/DWUW8Xh3pbWliYaQ==") + "");
         message.append(jvmMemSize);
         message.append(
            ""
               + StaticHelper.d(
                  "XlSlsid1yHZnAEFnISubgzapD+Zl2n3WyjZXKIb5L2R42oFTF8/Wz4MGUZ7KFWESmPnbi+aVpE/M5oJFpnbWE0pPaPLaSO+PSyysBOruXW9wjwfMI4e5sOs4wx/P4YUZRyOJdwjjRtDpCjuDvtj5x3IamCTqj+YcYIj4T9SeGH1qcTmixFCjl3WkJy4+mw=="
               )
               + ""
         );
         message.append("" + StaticHelper.d("F7jk2sXTChSB7zbeYy/Vj+U8S1VPCZtvYkXLTFDtFLQ5q0CwwGutP7se") + "");
         message.append(jvmMemSize_min);
         message.append("" + StaticHelper.d("BlNHOW56xVP5MeZ7rQ==") + "");
         message.append(jvmMemSize_min);
         message.append("" + StaticHelper.d("N00NbAS6nAw6pINAS1Yo99S+Lo0S5g==") + "").append(oldNewRatio).append("" + StaticHelper.d("qjjfVMhcfiMg") + "");
         message.append((CharSequence)mainArgumentsString);
         message.append("" + StaticHelper.d("N4O2ChBpOm7wNxSUPTQfPd+Ea2443GWKup08UVxTpvUpdTG7FY9NSG8jsLkQ") + "");
         message.append(jvmMemSize);
         message.append("" + StaticHelper.d("0KyVflcGcGuLfhXbOw==") + "");
         message.append(jvmMemSize);
         message.append("" + StaticHelper.d("didi3dBf+kTzeUwoETDN7BX+V1cGog==") + "").append(oldNewRatio).append("" + StaticHelper.d("AwR27KvppaRk") + "");
         message.append((CharSequence)mainArgumentsString);
         log.warn(message.toString());
         if (Constants.MEMORY_CHECK_RESTART_PROMT_ENABLED) {
            int action = -1;

            do {
               message.setLength(0);
               message.append("" + StaticHelper.d("YtNDsfnVg1VNvfUSZhSzuqo1uLX3nLf+RXdU+Q==") + "");
               message.append("PDGF");
               message.append(
                  ""
                     + StaticHelper.d(
                        "L0AHDwwgEkvgO9Rn9Ii5TdLGvYa/vlFZXPeTnU8wuhCIY9YAIGG4Io6SMUIsnfy8GqeHSQy3XkqD8lXCwfFe68kePcCibyC3AIjyvAsJgW2qkCx6AtWebYnfOZQ98NKYrBEszsKc6w+aK88jMYaojl0="
                     )
                     + ""
               );
               log.warn(message.toString());

               try {
                  action = Integer.parseInt(Controller.getInstance().getConsoleInputStream().readLine());
               } catch (IOException var36) {
                  log.fatal(var36);
                  Controller.getInstance().doQuitCMD(true);
               } catch (NumberFormatException var37) {
               }
            } while (action < 0 && action > 2);

            String[] jvmSettings = null;
            if (action == 1) {
               jvmSettings = new String[]{
                  "" + StaticHelper.d("mACEG9/ME5BXTSchDjeKSux2RGqs") + "" + oldNewRatio,
                  "" + StaticHelper.d("6aB+QqMXq1JhHSV9") + "" + jvmMemSize_min,
                  "" + StaticHelper.d("0DqERXraBWJwesY6") + "" + jvmMemSize_min
               };
            } else if (action == 2) {
               jvmSettings = new String[]{
                  "" + StaticHelper.d("7r8ZsEgH845Cm9Yg6LqBZrRFEKtj") + "" + oldNewRatio,
                  "" + StaticHelper.d("G8Jf0AAd//M7w8NM") + "" + jvmMemSize,
                  "" + StaticHelper.d("eSO4dxWOlib7zOGH") + "" + jvmMemSize
               };
            }

            if (jvmSettings != null) {
               this.perWorkerProjects = null;

               try {
                  StaticHelper.restartApplication(jvmSettings, args, true);
               } catch (ConfigurationException var35) {
                  log.fatal(var35);
                  Controller.getInstance().doQuitCMD(true);
               }

               Controller.getInstance().doQuitCMD(false);
            }
         }
      }
   }

   private void checktOutputs() throws ConfigurationException, XmlException {
      for (Output o : this.p.getTableOutputs()) {
         if (o != null && o.isClosed()) {
            o.initialize(this.p.getWorkers());
         }
      }
   }

   private void checkProjectConfigurationPreConds() throws ConfigurationException {
      if (this.p == null) {
         throw new ConfigurationException("" + StaticHelper.d("LvLzn6ltepyTX3W8k6hGGR3iwhb5/TqD4cqJM1os5FTV5cifuBbGe3UCHvU=") + "");
      } else if (!this.p.isSchemaConfigLoaded()) {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("YRtJXNcR3bSGV66wNBden0R/5UWs9vimkHEjNhJnYwr+/rPzYi7DqltUzkKPNR0M2T7MzSsxihBZOzkiUJgE0hqy2ZBIsWnOZLpzyqnCXa7IKG4=")
               + ""
               + Element.CONFIG_FILE_SCHEMA
               + ""
               + StaticHelper.d("wjil/jO31Ex1mQpCuxw=")
               + ""
         );
      } else if (!this.p.isGenerationConfigLoaded()) {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("H3zx+qpBMgBZ3aUho748Xm503VlnEbfjjnqF/ShH9G6xuk/VpOubhvVF5yhUPqIX9fKSUa6ZqTEIzLjkzsi4NtD7yeMxt4h3r6oLtSd3rWxxeQkI")
               + ""
               + Element.CONFIG_FILE_GENERATION
               + ""
               + StaticHelper.d("l73AQXIQTLQFPrpC8/g=")
               + ""
         );
      } else if (this.p.getNodeCount() < 1) {
         throw new ConfigurationException("" + StaticHelper.d("6ARvTbpHSUUVP5u0AF3lGVMw/XRdVT5c6/0lWXaZCA==") + "");
      } else if (this.p.getNodeNumber() < 1) {
         throw new ConfigurationException("" + StaticHelper.d("fRagRW5fw0932as18Ys3qhOtfBBWPFyst3clan+2Pa8=") + "");
      }
   }

   private void outputFinalGenerationReports() {
      long maxTime = 0L;
      long averageTime = 0L;
      long writtenBytes = 0L;
      if (this.endtime == -2147483648L) {
         this.endtime = System.currentTimeMillis();
      }

      long overall = this.endtime - this.starttime;
      AbstractWorker[] workers = this.metaScheduler.getWorkers();
      if (workers != null && workers[0] != null) {
         for (int i = 0; i < workers.length; i++) {
            if (workers[i] != null) {
               long time = workers[i].getTimeElapsedWorker();
               averageTime += time;
               maxTime = Math.max(maxTime, time);
            }
         }

         averageTime /= workers.length;
         String msg = ""
            + StaticHelper.d("pFgBbt6o7HS4JwRzig==")
            + ""
            + this.p.getNodeNumber()
            + ""
            + StaticHelper.d("bH4DVNa5XHsWa1Vl6/s2oHwRd+oca5IpRDrHvC6AhQ==")
            + ""
            + NumberUtils.formatTime(maxTime)
            + ""
            + StaticHelper.d("GLHe0Y8134J4PF2hTeypCoiJ4hQhtNI=")
            + ""
            + NumberUtils.formatTime(averageTime);
         log.debug(msg);
         msg = ""
            + StaticHelper.d("NrTNnCIMRxp6T1BifQ==")
            + ""
            + this.p.getNodeNumber()
            + ""
            + StaticHelper.d("PelFHUmkrT+bj2+OqF4OV2VqQ5CWs/WzWLz03T/SH3OG")
            + ""
            + NumberUtils.formatTime(overall);
         log.debug(msg);
         Output[] outputs = this.p.getTableOutputs();

         for (Output output : outputs) {
            if (output != null && output instanceof FileOutputIF) {
               FileOutputIF out = (FileOutputIF)output;
               if (out.getWritenBytes() > 0L) {
                  writtenBytes += out.getWritenBytes();
               }
            }
         }

         log.warn(
            ""
               + StaticHelper.d("1RRtchxmTisoAFE4uB++IVG68w==")
               + ""
               + Constants.SELF_MONITORING_Comment
               + ""
               + StaticHelper.d("l58vb23hlDjW")
               + ""
               + this.getNodeInfo()
               + ""
               + StaticHelper.d("CkNAExHfJL05n0GXMQC6i6eYP2OeOf2ldi0GgCJRAVs=")
               + ""
               + NumberUtils.formatTime(overall)
               + ""
               + StaticHelper.d("bzDLo1/PpVo6JbS2jFTupohIug==")
               + ""
               + NumberUtils.formatBytes(writtenBytes)
               + ""
               + StaticHelper.d("6BK+pXHQwYwq9nNUbMpGVw==")
               + ""
               + NumberUtils.formatBytesPerMillisecond(overall, writtenBytes)
               + ""
               + StaticHelper.d("/8JUntqrElGf")
               + ""
         );
         if (Constants.SELF_MONITORING_ENABLED) {
            SelfMonitoring.instance()
               .storeGenerationInfo(
                  "" + StaticHelper.d("UaIqi6KSENII9Gs=") + "", overall, writtenBytes, NumberUtils.formatBytesPerMillisecond(overall, writtenBytes)
               );
            log.debug(this.getSelfMonitoringStatistics(overall, Constants.SELF_MONITORING_HUMANREADABLE).toString());
         }
      }
   }

   private String getNodeInfo() {
      return this.p != null && this.p.getNodeCount() > 1
         ? this.p.getNodeNumber() + "" + StaticHelper.d("T+j28UFOwenI") + "" + this.p.getNodeCount()
         : "" + StaticHelper.d("kDs7jI/g+jQ=") + "";
   }

   protected void writeStatisticsFile(String statisticsFileName, String header, StringBuilder csvOut) {
      File f = null;
      FileWriter fw = null;

      try {
         f = IOUtil.newFile(Constants.PDGF_LOG_FOLDER, statisticsFileName);
         fw = new FileWriter(f, true);
         if (header != null && f.length() <= 0L) {
            fw.write(header);
         }

         fw.write(csvOut.toString());
         log.debug(
            ""
               + StaticHelper.d("d1+N+miV1ge6uSWQVg==")
               + ""
               + this.p.getNodeNumber()
               + ""
               + StaticHelper.d("vUnZK9HbBOsPICRxxdA1pOnsQlJ35x01iTOUPRwpnA7llt04Ai2XdnV4CH4QsgIE0+ttHgw09Ko=")
               + ""
               + f.getAbsolutePath()
         );
         fw.close();
         fw = null;
         return;
      } catch (Exception var15) {
         log.error(
            ""
               + StaticHelper.d("VvKPnvHc8PV45/VwyA==")
               + ""
               + this.p.getNodeNumber()
               + ""
               + StaticHelper.d("SKmE8vMYrRtSUEVA4pJnVSX8mt4oSN2z1qqtnU7Jt+UPW6Am0K3GQXiDRhvhkupEWuosce6SR5va")
               + ""
               + statisticsFileName
               + ""
               + StaticHelper.d("3jb8vzA0N7C0WLs0GmCwz1SVgiuEMxw=")
               + ""
               + var15.getMessage(),
            var15
         );
      } finally {
         if (fw != null) {
            try {
               fw.close();
            } catch (IOException var14) {
               log.trace(var14);
            }
         }

         FileWriter var17 = null;
      }

      log.debug(f.getName() + "" + StaticHelper.d("qWpN3MxYirHo") + "" + csvOut.toString());
   }

   protected StringBuilder getSelfMonitoringStatistics(long overall, boolean humanReadable) {
      StringBuilder statisticsBuffer = new StringBuilder();
      HashMap<String, ArrayList<SelfMonitoring.ThreadStatistic>> threadCache = SelfMonitoring.instance().getThreadCache();
      HashMap<String, ArrayList<Object>> generationCache = SelfMonitoring.instance().getGenerationCache();
      List<String> sortedThreadKeys = new ArrayList<>();
      sortedThreadKeys.addAll(threadCache.keySet());
      Collections.sort(sortedThreadKeys);
      List<String> sortedGenerationKeys = new ArrayList<>();
      sortedGenerationKeys.addAll(generationCache.keySet());
      Collections.sort(sortedGenerationKeys);
      long timeStamp = System.currentTimeMillis();
      String threadStatistics_header = "" + StaticHelper.d("3qjw3E9X2kA=") + "";
      if (this.p.getNodeNumber() == 1) {
         threadStatistics_header = ""
            + StaticHelper.d(
               "LwAKg3I3/C+cdzz0GT6cOGESNOMg+CRIH3J2hFHiUdBcTo6Mru//WxsmwgptANTaTHbD/dHTj9VxbnweRhb7EpjtQ8MJh8I69LCqFwQzDerRd3kJaKj1zpfkPIJCAOFNYEpOG53nVCLwlhCgs8jH2OUxJdVMHCpJZUJqG2a+NNT1INs4PXBiwKdHwvPICA6ImKPHVADlw3YkxcX6yZlZvHmogpOeGhXi"
            )
            + "";
      }

      if (!Constants.GENERATION_STATISTICS_TO_FILE) {
         statisticsBuffer.append(
            "" + StaticHelper.d("ReuhFWmYu9ZqYL9cLa3ImftZjLqgIyRHQaJFatzJ1tt3UMTmCspTg9/mui8exP54S04LfEPCNihs8NbJqPGqpiQapxYQ/Apy/RaUbWm+GwY=") + ""
         );
         statisticsBuffer.append(threadStatistics_header);
      }

      long totalTime_ns = overall * 1000000L;

      for (String key : sortedThreadKeys) {
         ArrayList<SelfMonitoring.ThreadStatistic> list = threadCache.get(key);
         if (list != null) {
            long[] summs = new long[6];

            for (SelfMonitoring.ThreadStatistic stats : list) {
               summs[0] += stats.cpuTime;
               summs[1] += stats.userTime;
               if (stats.extendedThreadInfo != null) {
                  summs[2] += stats.extendedThreadInfo.getBlockedCount();
                  summs[3] += stats.extendedThreadInfo.getBlockedTime();
                  summs[4] += stats.extendedThreadInfo.getWaitedCount();
                  summs[5] += stats.extendedThreadInfo.getWaitedTime();
               }
            }

            summs[3] *= 1000000L;
            summs[5] *= 1000000L;
            statisticsBuffer.append(timeStamp).append(';');
            statisticsBuffer.append(this.getProject().getNodeNumber()).append(';');
            statisticsBuffer.append(this.getProject().getNodeCount()).append(';');
            statisticsBuffer.append(this.getProject().getName()).append(';');
            statisticsBuffer.append(this.getProject().getMainScaleFactor()).append(';');
            statisticsBuffer.append(this.getProject().getWorkers()).append(';');
            statisticsBuffer.append(key).append(';');
            if (humanReadable) {
               statisticsBuffer.append(NumberUtils.formatNanoTime(summs[0]));
            } else {
               statisticsBuffer.append(summs[0]);
            }

            statisticsBuffer.append(';');
            if (humanReadable) {
               statisticsBuffer.append(NumberUtils.formatNanoTime(summs[1]));
            } else {
               statisticsBuffer.append(summs[1]);
            }

            statisticsBuffer.append(';');
            if (list != null && !list.isEmpty() && list.get(0).extendedThreadInfo != null) {
               statisticsBuffer.append(summs[2]).append(';');
               if (humanReadable) {
                  statisticsBuffer.append(NumberUtils.formatNanoTime(summs[3]));
               } else {
                  statisticsBuffer.append(summs[3]);
               }

               statisticsBuffer.append(';');
               statisticsBuffer.append(summs[4]).append(';');
               if (humanReadable) {
                  statisticsBuffer.append(NumberUtils.formatNanoTime(summs[5]));
               } else {
                  statisticsBuffer.append(summs[5]);
               }

               statisticsBuffer.append(';');
               long summTimes = summs[5] + summs[3] + summs[0];
               double percentageRunning = 100.0 * summs[0] / (summTimes + 1L);
               if (humanReadable) {
                  statisticsBuffer.append(NumberUtils.formatNanoTime(summTimes));
               } else {
                  statisticsBuffer.append(summTimes);
               }

               statisticsBuffer.append(';');
               statisticsBuffer.append(NumberUtils.roundDoubleFastHalfUp(percentageRunning, 3)).append(';');
               double percentageRunningTotal = 100.0 * summs[0] / totalTime_ns + 1.0;
               statisticsBuffer.append(NumberUtils.roundDoubleFastHalfUp(percentageRunningTotal, 3));
            }

            statisticsBuffer.append(';').append(Constants.SELF_MONITORING_Comment);
            statisticsBuffer.append('\n');
         }
      }

      if (Constants.GENERATION_STATISTICS_TO_FILE) {
         String filename = "GenerationStatistics" + StaticHelper.d("tjnKBmwVDrSB") + "" + this.p.getNodeNumber() + "" + StaticHelper.d("r51r6qfP/znlgZM8") + "";
         this.writeStatisticsFile(filename, threadStatistics_header, statisticsBuffer);
      }

      StringBuilder tableStatistics = new StringBuilder();
      String header = "" + StaticHelper.d("D7kueT0yjS8=") + "";
      if (this.p.getNodeNumber() == 1) {
         header = ""
            + StaticHelper.d(
               "GTx4gBlwR9hAwZ50AylHM5Riq4j1DsUz7TFYE7niBrzVI2wNwoil21A+1EAyyhBSClOSuK5DynOKuP/J9VBSat1akaW2q7mUs1HL4e2cTYaLrkOzGZqZkrdw79d6ZR4/Cv16"
            )
            + "";
      }

      if (!Constants.GENERATION_STATISTICS_TO_FILE) {
         tableStatistics.append("" + StaticHelper.d("0kNcLa3tgucJIeRhZwlR5/wSjvgyGjrWT8NneOOy1QEa8aEe0lYe46+rVP6jYiFKsNCAzVsBcArElGA=") + "");
         tableStatistics.append(header);
      }

      for (String keyx : sortedGenerationKeys) {
         ArrayList<Object> list = generationCache.get(keyx);
         tableStatistics.append(timeStamp).append(';');
         tableStatistics.append(this.getProject().getNodeNumber()).append(';');
         tableStatistics.append(this.getProject().getNodeCount()).append(';');
         statisticsBuffer.append(this.getProject().getName()).append(';');
         tableStatistics.append(this.getProject().getMainScaleFactor()).append(';');
         tableStatistics.append(this.getProject().getWorkers()).append(';');
         tableStatistics.append(keyx).append(';');
         if (list != null && !list.isEmpty()) {
            for (Object o : list) {
               tableStatistics.append(o).append(';');
            }
         }

         tableStatistics.append(';').append(Constants.SELF_MONITORING_Comment);
         tableStatistics.append('\n');
      }

      if (Constants.GENERATION_STATISTICS_TO_FILE) {
         String tableStatisticsFileName = "TableGenerationStatistics"
            + StaticHelper.d("gcQoIPdpwbnE")
            + ""
            + this.p.getNodeNumber()
            + ""
            + StaticHelper.d("3OzhYdry/ib5SQzL")
            + "";
         this.writeStatisticsFile(tableStatisticsFileName, header, tableStatistics);
      }

      return statisticsBuffer.append('\n').append((CharSequence)tableStatistics);
   }

   public synchronized void notifyGenerationFinished(String msg, boolean successful) {
      this.successfulFinished = successful;
      log.info(msg);
      this.stop();
      if (this.closeAfterFinish && this.c != null) {
         this.c.doQuitCMD(false);
      }
   }

   @Override
   public boolean setRegisteringMemoryAllocatorsAllowed(boolean newVal) {
      boolean old = this.registeringAllowed;
      this.registeringAllowed = newVal;
      return old;
   }

   @Override
   public List<MemoryAllocatorIF> getMemoryAlloccators() {
      return this.memoryAllocators;
   }

   @Override
   public void registerMemoryAllocator(MemoryAllocatorIF allocator) {
      if (this.registeringAllowed) {
         if (allocator instanceof Element) {
            log.debug("" + StaticHelper.d("lXZSakV6lMNbEu1WINqUH2YxnbPZw9d9R9VO+TUlhCIz42gCAlivoscGRW9QyPg=") + "" + ((Element)allocator).getNodeInfo());
         }

         this.memoryAllocators.add(allocator);
      }
   }

   public GenerationEvent getGenerationEvent() {
      return this.generationStatus;
   }

   public void registerGenerationEventListener(GenerationEventListener listener) {
      if (this.registeringAllowed) {
         log.info("" + StaticHelper.d("g37kJ2BylF87f0/UmVZVq/Bqomq8PJz63zUguVS9yuf1MgMi/3dwK1g5sZwo") + "" + listener.getClass().getName());
         this.generationEventListener.add(listener);
      }
   }

   public void removeGenerationEventListener(GenerationEventListener listener) {
      this.generationEventListener.remove(listener);
   }

   public void notifyGenerationEventListners(GenerationEvent event) {
      this.generationStatus = event;

      for (GenerationEventListener listener : this.generationEventListener) {
         listener.newGenerationEvent(event);
      }
   }

   public Queue<ProgressEventListener> getProgressListeners() {
      return this.progressEventListeners;
   }

   public MetaSchedulerProgress getProgress() {
      return this.metaScheduler != null ? this.metaScheduler.getProgress() : null;
   }

   public void notifyProgressUpdate() {
      if (this.updateProgressThread != null) {
         this.updateProgressThread.unscheduledProgressWakeUp();
      }
   }

   public void registerProgressEventListener(ProgressEventListener progressEventListener) {
      log.debug(
         ""
            + StaticHelper.d("umPj0u0O5OthRV2X1d8zWMgl1Udb6s4RuuBeXUr/1/14fnG+4vlAmZBX")
            + ""
            + StaticHelper.getCallerTree(3)
            + progressEventListener.getClass().getName()
      );
      this.progressEventListeners.add(progressEventListener);
   }

   public void setGenerationProgressUpdateInterval(long milliseconds) {
      if (this.updateProgressThread != null) {
         this.updateProgressThread.setUpdateInterval(milliseconds);
      }
   }

   public long getGenerationProgressUpdateInterval() {
      return this.updateProgressThread != null ? this.updateProgressThread.getUpdateInterval() : 0L;
   }

   public void removeProgressEventListener(ProgressEventListener progressEventListener) {
      this.progressEventListeners.remove(progressEventListener);
   }

   public long getStartTime() {
      return this.starttime;
   }

   public long getRunningTime() {
      return (this.endtime == -2147483648L ? System.currentTimeMillis() : this.endtime) - this.starttime;
   }

   private void resumeStatistics() {
      if (this.updateProgressThread == null) {
         this.startStatistics(this.metaScheduler, false);
      } else {
         this.updateProgressThread.resumeMe();
      }
   }

   private void startStatistics(MetaScheduler m, boolean paused) {
      if (this.updateProgressThread == null) {
         this.updateProgressThread = new ProgressStatistics(m);
         if (paused) {
            this.updateProgressThread.pauseMe();
         }

         this.updateProgressThread.start();
      } else {
         this.updateProgressThread.resumeMe();
      }
   }

   private void stopStatistics(boolean kill) {
      if (this.updateProgressThread != null) {
         if (kill) {
            this.updateProgressThread.stopMe();
            this.updateProgressThread.interrupt();

            try {
               this.updateProgressThread.join(1000L);
            } catch (InterruptedException var3) {
               var3.printStackTrace();
            }
         } else {
            this.updateProgressThread.pauseMe();
         }

         this.updateProgressThread.clear();
      }
   }
}
