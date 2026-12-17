package pdgf.core.dataGenerator.scheduler;

import java.util.Arrays;
import java.util.Formatter;
import java.util.Queue;
import org.apache.log4j.Logger;
import pdgf.common.NumberUtils;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.Progress;
import pdgf.common.events.ProgressEventListener;
import pdgf.util.StaticHelper;

public class ProgressStatistics<S extends SchedulerIF> extends Thread {
   private volatile boolean running = false;
   private volatile long updateIntervall = pdgf.util.Constants.GENERATION_PROGRESS_UPDATE_INTERVALL;
   private MetaScheduler parent = null;
   private final Logger log = Logger.getLogger(ProgressStatistics.class);
   private static final String PROGRESSFORMAT = "" + StaticHelper.d("wwo35F9Q+P6sjLGt4r3SCBwWd99rsAEkCglvBeTJlFBlo2dk9i9J4kE=") + "";
   private static final char[] PERCENTAGEBAR = new char[]{
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '=',
      '>'
   };
   private static final String blankLine;
   private Formatter format = new Formatter();
   private boolean lineWritten = false;
   private int maxLen = 0;
   private volatile boolean threadSuspended = false;

   public ProgressStatistics(MetaScheduler metaScheduler) {
      this.parent = metaScheduler;
      if (this.parent == null) {
         throw new IllegalArgumentException("" + StaticHelper.d("X9vjsoqab1d/BSmEmuchlzRR64r3HsR+LZxuAU8TMSX4Ht99bPs=") + "");
      } else {
         this.setDaemon(true);
         this.setName("" + StaticHelper.d("D1rXX58BU9XbgmPKzQQ/0p4BU0cMMrRacws=") + "");
      }
   }

   public void clear() {
      if (this.lineWritten) {
         this.lineWritten = false;
      }
   }

   public synchronized void pauseMe() {
      this.threadSuspended = true;
   }

   public synchronized void resumeMe() {
      this.threadSuspended = false;
      synchronized (this) {
         this.notify();
      }
   }

   public boolean isRunning() {
      return this.running;
   }

   public void setUpdateInterval(long updateInterval) {
      if (updateInterval <= 0L) {
         this.updateIntervall = 0L;
      } else {
         this.updateIntervall = updateInterval;
      }

      if (this.isAlive()) {
         synchronized (this) {
            this.notify();
         }
      }
   }

   public void unscheduledProgressWakeUp() {
      if (this.isAlive()) {
         synchronized (this) {
            this.notify();
         }
      }
   }

   public long getUpdateInterval() {
      return this.updateIntervall;
   }

   public void stopMe() {
      this.running = false;
      this.resumeMe();
   }

   @Override
   public void run() {
      this.maxLen = 0;
      this.lineWritten = false;
      this.running = true;

      while (this.running) {
         try {
            synchronized (this) {
               this.wait(this.updateIntervall);
            }

            synchronized (this) {
               while (this.threadSuspended || this.updateIntervall <= 0L) {
                  this.wait();
               }
            }
         } catch (InterruptedException var6) {
         }

         if (this.running) {
            this.sendStatisticsUpdateToListeners(this.parent.getDataGenerator().getProgressListeners());
         }
      }
   }

   public void sendStatisticsUpdateToListeners(Queue<ProgressEventListener> progressEventListeners) {
      MetaSchedulerProgress p = this.parent.getProgress();
      if (p != null) {
         for (ProgressEventListener listner : progressEventListeners) {
            listner.newGenerationProgress(p);
         }
      }
   }

   public static final String formatProgress(Progress p) {
      if (p == null) {
         return "" + StaticHelper.d("FGhAeF8OHcY=") + "";
      } else {
         double percentageDone = p.getPercentageDone();
         if (percentageDone < 0.0 || Double.isNaN(percentageDone)) {
            percentageDone = 0.0;
         }

         if (percentageDone > 100.0) {
            percentageDone = 100.0;
         }

         int len = (int)(percentageDone * (PERCENTAGEBAR.length - 1) / 100.0) + 1;
         int start = PERCENTAGEBAR.length - len;
         long timeRemaining = Math.max(0L, p.getTimeRemaining());
         long timeElapsed = Math.max(0L, p.getElapsedTime());
         return String.format(
            PROGRESSFORMAT,
            String.valueOf(PERCENTAGEBAR, start, len),
            percentageDone,
            '%',
            NumberUtils.formatTime(timeRemaining),
            NumberUtils.formatTime(timeElapsed)
         );
      }
   }

   static {
      char[] blank = new char[80];
      Arrays.fill(blank, ' ');
      blank[0] = '\r';
      blankLine = new String(blank);
   }
}
