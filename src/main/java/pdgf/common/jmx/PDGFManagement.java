package pdgf.common.jmx;

import java.lang.management.ManagementFactory;
import javax.management.AttributeChangeNotification;
import javax.management.InstanceAlreadyExistsException;
import javax.management.MBeanNotificationInfo;
import javax.management.MBeanRegistrationException;
import javax.management.MBeanServer;
import javax.management.MalformedObjectNameException;
import javax.management.NotCompliantMBeanException;
import javax.management.Notification;
import javax.management.NotificationBroadcasterSupport;
import javax.management.ObjectName;
import pdgf.Controller;
import pdgf.common.events.GenerationEvent;
import pdgf.common.events.GenerationEventListener;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.ProgressEventListener;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.DataGenerationException;
import pdgf.util.Constants;

public class PDGFManagement extends NotificationBroadcasterSupport implements PDGFManagementMBean {
   private static final boolean DEBUG = false;
   private Controller controller;
   private long sequenceNumber = 1L;
   private MetaSchedulerProgress currentProgress;
   private GenerationEvent currentEvent;
   private long generationProgressUpdateInterval;

   public PDGFManagement(Controller c) {
      this.controller = c;
      this.generationProgressUpdateInterval = Constants.GENERATION_PROGRESS_UPDATE_INTERVALL;
      this.controller.getDataGenerator().registerGenerationEventListener(new GenerationEventListener() {
         @Override
         public void newGenerationEvent(GenerationEvent event) {
            PDGFManagement.this.updateGenerationStatus(event);
         }
      });
      this.controller.getDataGenerator().registerProgressEventListener(new ProgressEventListener() {
         @Override
         public void newGenerationProgress(MetaSchedulerProgress progress) {
            PDGFManagement.this.updateProgress(progress);
         }
      });
   }

   public static void main(String[] args) throws InstanceAlreadyExistsException, MBeanRegistrationException, NotCompliantMBeanException, MalformedObjectNameException, InterruptedException {
      PDGFManagement mb = getRegisteredInstance(null);
      testBean(mb);
      Thread.currentThread();
      Thread.sleep(10000000000000000L);
   }

   public static PDGFManagement getRegisteredInstance(Controller c) throws InstanceAlreadyExistsException, MBeanRegistrationException, NotCompliantMBeanException, MalformedObjectNameException {
      MBeanServer mbs = ManagementFactory.getPlatformMBeanServer();
      System.out.println(" ManagementFactory.getPlatformMBeanServer();; " + mbs.getClass().getName());
      ObjectName mbeanName = new ObjectName(PDGFManagementMBean.JMX_OBJECT_NAME);
      System.out.println(mbeanName);
      PDGFManagement mbean = new PDGFManagement(c);
      mbs.registerMBean(mbean, mbeanName);
      if (System.getProperty("com.sun.management.jmxremote") != null) {
         System.out.println(PDGFManagementMBean.PDGF_JMX_READY);
      }

      return mbean;
   }

   private static void testBean(final PDGFManagement mbean) {
      mbean.generationProgressUpdateInterval = 1000L;
      mbean.updateGenerationStatus(new GenerationEvent(GenerationEvent.GenEvent.GENERATION_FINISHED));
      mbean.updateProgress(new MetaSchedulerProgress(new String[]{"TableFoo", "TableBar"}, 1, System.currentTimeMillis(), 0L, 100L, null));
      (new Thread() {
            @Override
            public void run() {
               while (true) {
                  System.out.println("updating mbean");
                  int id = (mbean.getGenerationEvent().getEvent().ordinal() + 1) % GenerationEvent.GenEvent.values().length;
                  mbean.updateGenerationStatus(new GenerationEvent(GenerationEvent.GenEvent.values()[id]));
                  MetaSchedulerProgress old = mbean.getMetaSchedulerProgress();
                  MetaSchedulerProgress newProg = new MetaSchedulerProgress(
                     old.getTablesToGenerate(),
                     old.getCurrentTableID(),
                     old.getStartTime(),
                     old.getElapsedTime() + 2000L,
                     old.getWrittenBytes() + 100L,
                     old.getTableProgress()
                  );
                  mbean.updateProgress(newProg);

                  try {
                     sleep(2000L);
                  } catch (InterruptedException var5) {
                     var5.printStackTrace();
                  }
               }
            }
         })
         .start();
   }

   @Override
   public MBeanNotificationInfo[] getNotificationInfo() {
      super.getNotificationInfo();
      String[] types = new String[]{"jmx.attribute.change"};
      String name = AttributeChangeNotification.class.getName();
      String description = "An attribute of this MBean has changed.";
      MBeanNotificationInfo info = new MBeanNotificationInfo(types, name, description);
      System.out.println("getNotificationInfo(): " + info);
      return new MBeanNotificationInfo[]{info};
   }

   @Override
   public void startPDGFGeneration() throws DataGenerationException {
      Thread t = new Thread(this.getClass().getName() + ".execCommand()") {
         @Override
         public void run() {
            try {
               PDGFManagement.this.controller.getDataGenerator().start();
            } catch (Exception var2) {
               var2.printStackTrace();
            }
         }
      };
      t.setDaemon(true);
      t.start();
   }

   @Override
   public void stopPDGFGeneration() {
      Thread t = new Thread(this.getClass().getName() + ".execCommand()") {
         @Override
         public void run() {
            try {
               PDGFManagement.this.controller.getDataGenerator().stop();
            } catch (Exception var2) {
               var2.printStackTrace();
            }
         }
      };
      t.setDaemon(true);
      t.start();
   }

   @Override
   public void quitPDGF() {
      this.controller.doQuitCMD(false);
   }

   @Override
   public void execCommand(final String[] args) throws ActionRunPreconditionException, Exception {
      Thread t = new Thread(this.getClass().getName() + ".execCommand()") {
         @Override
         public void run() {
            try {
               PDGFManagement.this.controller.executeCommand(args);
            } catch (ActionRunPreconditionException var2) {
               var2.printStackTrace();
            } catch (Exception var3) {
               var3.printStackTrace();
            }
         }
      };
      t.setDaemon(true);
      t.start();
   }

   @Override
   public void execCMDArgs(final String[] args) throws ActionRunPreconditionException, Exception {
      Thread t = new Thread(this.getClass().getName() + ".execCommand()") {
         @Override
         public void run() {
            try {
               PDGFManagement.this.controller.parseCmdLineArgs(args);
            } catch (ActionRunPreconditionException var2) {
               var2.printStackTrace();
            } catch (Exception var3) {
               var3.printStackTrace();
            }
         }
      };
      t.setDaemon(true);
      t.start();
   }

   public void updateProgress(MetaSchedulerProgress newProg) {
      MetaSchedulerProgress old = this.currentProgress;
      this.currentProgress = newProg;
      Notification n = new AttributeChangeNotification(
         this,
         this.sequenceNumber++,
         System.currentTimeMillis(),
         "automatic progress update",
         "metaSchedulerProgress",
         MetaSchedulerProgress.class.getSimpleName(),
         old,
         this.currentProgress
      );
      this.sendNotification(n);
   }

   @Override
   public MetaSchedulerProgress getMetaSchedulerProgress() {
      return this.generationProgressUpdateInterval <= 0L ? this.controller.getDataGenerator().getProgress() : this.currentProgress;
   }

   public void updateGenerationStatus(GenerationEvent newEvent) {
      GenerationEvent old = this.currentEvent;
      this.currentEvent = newEvent;
      Notification n = new AttributeChangeNotification(
         this,
         this.sequenceNumber++,
         System.currentTimeMillis(),
         "Generation Status changed",
         "generationEvent",
         GenerationEvent.class.getSimpleName(),
         old,
         this.currentEvent
      );
      this.sendNotification(n);
   }

   @Override
   public GenerationEvent getGenerationEvent() {
      return this.currentEvent;
   }

   @Override
   public long getGenerationProgressUpdateInterval() {
      return this.generationProgressUpdateInterval;
   }

   @Override
   public void setGenerationProgressUpdateInterval(long milliseconds) {
      long old = this.generationProgressUpdateInterval;
      this.generationProgressUpdateInterval = milliseconds;
      this.controller.getDataGenerator().setGenerationProgressUpdateInterval(milliseconds);
      Notification n = new AttributeChangeNotification(
         this,
         this.sequenceNumber++,
         System.currentTimeMillis(),
         "automatic generation progress update interval",
         "generationProgressUpdateInterval",
         "long",
         old,
         this.generationProgressUpdateInterval
      );
      this.sendNotification(n);
   }
}
