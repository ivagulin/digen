package pdgf.common.jmx;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.core.dbSchema.Project;
import pdgf.util.Constants;

public class PDGFDebugger {
   private static final Logger log = Logger.getLogger(PDGFDebugger.class);
   private static final String LINE = "\n===========================================\n";
   private static List<PDGFDebugger.DebugEntry> entrys;

   public static synchronized void addException(Exception e, Object culprit) {
      entrys.add(new PDGFDebugger.DebugEntry(e, culprit));
   }

   public static synchronized List<PDGFDebugger.DebugEntry> getExceptions() {
      return new ArrayList<>(entrys);
   }

   public static synchronized int getExceptionsCount() {
      return entrys.size();
   }

   public static synchronized PDGFDebugger.DebugEntry getExceptions(int idx) {
      return entrys.get(idx);
   }

   public static synchronized PDGFDebugger.DebugEntry getLastException() {
      return entrys.isEmpty() ? null : entrys.get(entrys.size() - 1);
   }

   public static String getControllerConfigAndCommandHistory() {
      StringBuilder commandHistory = new StringBuilder();
      List<String[]> l = Controller.getInstance().getCommandHistory();
      commandHistory.append("\nStartup arguments:").append("\n===========================================\n");
      commandHistory.append(System.getProperties().toString()).append("\n\n");

      for (String s : Controller.getInstance().getStartArguments()) {
         commandHistory.append(s).append(' ');
      }

      commandHistory.append("\n\nCommand history:").append("\n===========================================\n");

      for (String[] strings : l) {
         for (String string : strings) {
            commandHistory.append(string).append(' ');
         }

         commandHistory.append('\n');
      }

      return commandHistory.toString();
   }

   public static String fullDump() {
      return "\n#############################################\nPDGF DEBUG DUMP\n#############################################\n"
         + getPDGFConstants()
         + "\n"
         + getControllerConfigAndCommandHistory()
         + "\n"
         + getExceptionsAsString()
         + "\n"
         + getThreadDump()
         + (Constants.SELF_MONITORING_ENABLED ? "\n" + getSelfMonitoringStatistics(true) : "")
         + "#############################################\n END PDGF DEBUG DUMP\n#############################################\n";
   }

   public static String getPDGFConstants() {
      return Constants.toStringDebug();
   }

   public static String getThreadDump() {
      ThreadMonitor tm = new ThreadMonitor();
      StringBuilder sb = tm.threadDump();
      tm.findDeadlock(sb.append("\nDeadlocks:").append("\n===========================================\n"));
      return sb.append("\n").toString();
   }

   public static String getExceptionsAsString() {
      StringBuilder sb = new StringBuilder();
      sb.append("Exceptions:").append("\n===========================================\n");

      for (PDGFDebugger.DebugEntry entry : getExceptions()) {
         sb.append(entry.toString()).append("\n");
      }

      return sb.toString();
   }

   public static String getSelfMonitoringStatistics(boolean humanReadable) {
      Controller c = Controller.getInstance();
      long overall = c.getDataGenerator().getRunningTime();
      Project p = c.getProject();
      HashMap<String, ArrayList<SelfMonitoring.ThreadStatistic>> threadCache = SelfMonitoring.instance().getThreadCache();
      HashMap<String, ArrayList<Object>> generationCache = SelfMonitoring.instance().getGenerationCache();
      List<String> sortedThreadKeys = new ArrayList<>();
      sortedThreadKeys.addAll(threadCache.keySet());
      Collections.sort(sortedThreadKeys);
      List<String> sortedGenerationKeys = new ArrayList<>();
      sortedGenerationKeys.addAll(generationCache.keySet());
      Collections.sort(sortedGenerationKeys);
      StringBuilder threadStatistics = new StringBuilder();
      long timeStamp = System.currentTimeMillis();
      String threadStatistics_header = "";
      threadStatistics_header = "TimeStamp;NodeID;NodeCount;Schema;SF;WorkerCount;Item name;CPU ns;USER ns;BLOCKED#;BLOCKED ns;WAITED#;WAITED ns;SUMM all times;Running %;Running total%\n";
      threadStatistics.append("SELF_MONITORING statistics (all times in nano seconds):").append("\n===========================================\n");
      threadStatistics.append(threadStatistics_header);
      long totalTime_ns = overall * 1000000L;

      for (String key : sortedThreadKeys) {
         ArrayList<SelfMonitoring.ThreadStatistic> list = threadCache.get(key);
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
         threadStatistics.append(timeStamp).append(';');
         threadStatistics.append(p.getNodeNumber()).append(';');
         threadStatistics.append(p.getNodeCount()).append(';');
         threadStatistics.append(p.getName()).append(';');
         threadStatistics.append(p.getMainScaleFactor()).append(';');
         threadStatistics.append(p.getWorkers()).append(';');
         threadStatistics.append(key).append(';');
         if (humanReadable) {
            threadStatistics.append(NumberUtils.formatNanoTime(summs[0]));
         } else {
            threadStatistics.append(summs[0]);
         }

         threadStatistics.append(';');
         if (humanReadable) {
            threadStatistics.append(NumberUtils.formatNanoTime(summs[1]));
         } else {
            threadStatistics.append(summs[1]);
         }

         threadStatistics.append(';');
         if (list != null && !list.isEmpty() && list.get(0).extendedThreadInfo != null) {
            threadStatistics.append(summs[2]).append(';');
            if (humanReadable) {
               threadStatistics.append(NumberUtils.formatNanoTime(summs[3]));
            } else {
               threadStatistics.append(summs[3]);
            }

            threadStatistics.append(';');
            threadStatistics.append(summs[4]).append(';');
            if (humanReadable) {
               threadStatistics.append(NumberUtils.formatNanoTime(summs[5]));
            } else {
               threadStatistics.append(summs[5]);
            }

            threadStatistics.append(';');
            long summTimes = summs[5] + summs[3] + summs[0];
            double percentageRunning = 100.0 * summs[0] / (summTimes + 1L);
            if (humanReadable) {
               threadStatistics.append(NumberUtils.formatNanoTime(summTimes));
            } else {
               threadStatistics.append(summTimes);
            }

            threadStatistics.append(';');
            threadStatistics.append(NumberUtils.roundDoubleFastHalfUp(percentageRunning, 3)).append(';');
            double percentageRunningTotal = 100.0 * summs[0] / totalTime_ns + 1.0;
            threadStatistics.append(NumberUtils.roundDoubleFastHalfUp(percentageRunningTotal, 3));
         }

         threadStatistics.append('\n');
      }

      StringBuilder tableStatistics = new StringBuilder();
      String header = "";
      if (p.getNodeNumber() == 1) {
         header = "TimeStamp;NodeID;NodeCount;SF;WorkerCount;Table name;time in ms;size in byte;speed\n";
      }

      if (!Constants.GENERATION_STATISTICS_TO_FILE) {
         tableStatistics.append("TABLE_SELF_MONITORING statistics :").append("\n===========================================\n");
         tableStatistics.append(header);
      }

      for (String key : sortedGenerationKeys) {
         ArrayList<Object> list = generationCache.get(key);
         tableStatistics.append(timeStamp).append(';');
         tableStatistics.append(p.getNodeNumber()).append(';');
         tableStatistics.append(p.getNodeCount()).append(';');
         threadStatistics.append(p.getName()).append(';');
         tableStatistics.append(p.getMainScaleFactor()).append(';');
         tableStatistics.append(p.getWorkers()).append(';');
         tableStatistics.append(key).append(';');
         if (list != null && !list.isEmpty()) {
            for (Object o : list) {
               tableStatistics.append(o).append(';');
            }
         }

         tableStatistics.append('\n');
      }

      return threadStatistics.append('\n').append((CharSequence)tableStatistics).toString();
   }

   static {
      if (Constants.DEBUG_PRINT_PERIODIC_THREAD_DUMPS > 0) {
         Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
               int num = 1;

               while (true) {
                  try {
                     Thread.sleep(Constants.DEBUG_PRINT_PERIODIC_THREAD_DUMPS);
                  } catch (InterruptedException var3) {
                     var3.printStackTrace();
                  }

                  StringBuilder sb = new StringBuilder("\n----------- PDGFDebugger Periodic thread dump ");
                  sb.append(num++);
                  sb.append(" ----------------\n");
                  sb.append(JstackSimulator.dump());
                  sb.append("--------------------------------------------------------");
                  PDGFDebugger.log.info(sb.toString());
               }
            }
         });
         t.setDaemon(true);
         t.start();
      }

      entrys = new ArrayList<>();
   }

   public static class DebugEntry {
      private Exception e;
      private Object culprit;

      public Exception getE() {
         return this.e;
      }

      public Object getCulprit() {
         return this.culprit;
      }

      public DebugEntry(Exception e, Object culprit) {
         this.e = e;
         this.culprit = culprit;
      }

      @Override
      public String toString() {
         StringWriter sw = new StringWriter();
         if (this.e != null) {
            this.e.printStackTrace(new PrintWriter(sw));
         }

         return "Causing object: " + this.culprit.getClass().getName() + "\nStacktrace:\n" + sw.toString();
      }
   }
}
