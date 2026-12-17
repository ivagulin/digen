package pdgf.common.jmx;

import java.lang.management.ManagementFactory;
import javax.management.AttributeChangeNotification;
import javax.management.InstanceAlreadyExistsException;
import javax.management.MBeanRegistrationException;
import javax.management.MBeanServer;
import javax.management.MalformedObjectNameException;
import javax.management.NotCompliantMBeanException;
import javax.management.Notification;
import javax.management.NotificationBroadcasterSupport;
import javax.management.ObjectName;
import pdgf.Controller;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.ProgressEventListener;
import pdgf.common.events.TableProgress;
import pdgf.common.events.UpdateProgress;

public class PDGFProgress extends NotificationBroadcasterSupport implements PDGFProgressMBean {
   private long totalStartTime;
   private long tableStartTime;
   private long updateStartTime;
   private long totalElapsedTime;
   private long tableElapsedTime;
   private long updateElapsedTime;
   private long totalTimeRemaining;
   private long tableTimeRemaining;
   private long updateTimeRemaining;
   private double totalPercentage;
   private double tablePercentage;
   private double updatePercentage;
   private long totalWrittenBytes;
   private long tableWrittenBytes;
   private String currentTable;
   private int currentTableUpdateID;
   private long currentTableRow;
   private Controller controller;
   private int sequenceNumber;
   private double tableWriteSpeed;
   private double totalWriteSpeed;

   public PDGFProgress(Controller c) {
      this.controller = c;
      c.getDataGenerator().registerProgressEventListener(new ProgressEventListener() {
         @Override
         public void newGenerationProgress(MetaSchedulerProgress progress) {
            PDGFProgress.this.updateProgress(progress);
         }
      });
   }

   private MetaSchedulerProgress forceUpdateProgress() {
      if (Controller.getInstance().getDataGenerator().getGenerationProgressUpdateInterval() <= 0L) {
         MetaSchedulerProgress p = Controller.getInstance().getDataGenerator().getProgress();
         this.updateProgress(p);
         return p;
      } else {
         return null;
      }
   }

   private void updateProgress(MetaSchedulerProgress p) {
      if (p != null) {
         if (p.getCurrentTableID() >= 0) {
            this.currentTable = p.getTablesToGenerate()[p.getCurrentTableID()];
         } else {
            this.currentTable = null;
         }

         this.totalElapsedTime = p.getElapsedTime();
         this.totalPercentage = p.getPercentageDone();
         this.totalStartTime = p.getStartTime();
         this.totalTimeRemaining = p.getTimeRemaining();
         this.totalWrittenBytes = p.getWrittenBytes();
         this.totalWriteSpeed = this.totalWrittenBytes / this.totalElapsedTime;
         TableProgress tp = p.getTableProgress();
         if (tp != null) {
            this.tableElapsedTime = tp.getElapsedTime();
            this.tablePercentage = tp.getPercentageDone();
            this.tableStartTime = tp.getStartTime();
            this.tableTimeRemaining = tp.getTimeRemaining();
            this.tableWrittenBytes = tp.getWrittenBytes();
            this.tableWriteSpeed = this.tableWrittenBytes / this.tableElapsedTime;
            UpdateProgress up = tp.getUpdateProgress();
            if (up != null) {
               this.updateElapsedTime = up.getElapsedTime();
               this.updatePercentage = up.getPercentageDone();
               this.updateStartTime = up.getStartTime();
               this.updateTimeRemaining = up.getTimeRemaining();
            }
         }

         Notification n = new Notification("progressUpdate", this, this.sequenceNumber++);
         this.sendNotification(n);
      }
   }

   public static PDGFProgress getRegisteredInstance(Controller c) throws InstanceAlreadyExistsException, MBeanRegistrationException, NotCompliantMBeanException, MalformedObjectNameException {
      MBeanServer mbs = ManagementFactory.getPlatformMBeanServer();
      ObjectName mbeanName = new ObjectName(PDGFProgressMBean.JMX_OBJECT_NAME);
      System.out.println(mbeanName);
      PDGFProgress mbean = new PDGFProgress(c);
      mbs.registerMBean(mbean, mbeanName);
      if (System.getProperty("com.sun.management.jmxremote") != null) {
         System.out.println(PDGF_JMX_READY);
      }

      return mbean;
   }

   @Override
   public long getTotalStartTime() {
      this.forceUpdateProgress();
      return this.totalStartTime;
   }

   @Override
   public long getTableStartTime() {
      this.forceUpdateProgress();
      return this.tableStartTime;
   }

   @Override
   public long getUpdateStartTime() {
      this.forceUpdateProgress();
      return this.updateStartTime;
   }

   @Override
   public long getTotalElapsedTime() {
      this.forceUpdateProgress();
      return this.totalElapsedTime;
   }

   @Override
   public long getTableElapsedTime() {
      this.forceUpdateProgress();
      return this.tableElapsedTime;
   }

   @Override
   public long getUpdateElapsedTime() {
      this.forceUpdateProgress();
      return this.updateElapsedTime;
   }

   @Override
   public long getTotalTimeRemaining() {
      this.forceUpdateProgress();
      return this.totalTimeRemaining;
   }

   @Override
   public long getTableTimeRemaining() {
      this.forceUpdateProgress();
      return this.tableTimeRemaining;
   }

   @Override
   public long getUpdateTimeRemaining() {
      this.forceUpdateProgress();
      return this.updateTimeRemaining;
   }

   @Override
   public double getTotalPercentage() {
      this.forceUpdateProgress();
      return this.totalPercentage;
   }

   @Override
   public double getTablePercentage() {
      this.forceUpdateProgress();
      return this.tablePercentage;
   }

   @Override
   public double getUpdatePercentage() {
      this.forceUpdateProgress();
      return this.updatePercentage;
   }

   @Override
   public long getTotalWrittenBytes() {
      this.forceUpdateProgress();
      return this.totalWrittenBytes;
   }

   @Override
   public long getTableWrittenBytes() {
      this.forceUpdateProgress();
      return this.tableWrittenBytes;
   }

   @Override
   public String getCurrentTable() {
      this.forceUpdateProgress();
      return this.currentTable;
   }

   @Override
   public int getCurrentUpdateID() {
      this.forceUpdateProgress();
      return this.currentTableUpdateID;
   }

   @Override
   public long getCurrentRow() {
      this.forceUpdateProgress();
      return this.currentTableRow;
   }

   @Override
   public long getGenerationProgressUpdateInterval() {
      return this.controller.getDataGenerator().getGenerationProgressUpdateInterval();
   }

   @Override
   public void setGenerationProgressUpdateInterval(long milliseconds) {
      long old = this.getGenerationProgressUpdateInterval();
      this.controller.getDataGenerator().setGenerationProgressUpdateInterval(milliseconds);
      Notification n = new AttributeChangeNotification(
         this,
         this.sequenceNumber++,
         System.currentTimeMillis(),
         "automatic generation progress update interval",
         "generationProgressUpdateInterval",
         "long",
         old,
         milliseconds
      );
      this.sendNotification(n);
   }

   @Override
   public double getTotalWriteSpeed() {
      this.forceUpdateProgress();
      return this.totalWriteSpeed;
   }

   @Override
   public double getTableWriteSpeed() {
      this.forceUpdateProgress();
      return this.tableWriteSpeed;
   }
}
