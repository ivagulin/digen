package pdgf.common.jmx;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import pdgf.common.NumberUtils;
import pdgf.util.Constants;

public class SelfMonitoring {
   private static final SelfMonitoring me = new SelfMonitoring();
   private HashMap<String, ArrayList<SelfMonitoring.ThreadStatistic>> threadInfoCache = new HashMap<>();
   private HashMap<String, ArrayList<Object>> generationInfoCache = new HashMap<>();
   private ThreadMXBean TMB;
   private boolean selfMonitoringSupported = false;
   private boolean logContention = false;

   private SelfMonitoring() {
      if (Constants.SELF_MONITORING_ENABLED) {
         this.TMB = ManagementFactory.getThreadMXBean();
         if (this.TMB.isThreadCpuTimeSupported()) {
            if (!this.TMB.isThreadCpuTimeEnabled()) {
               this.TMB.setThreadCpuTimeEnabled(true);
            }

            this.selfMonitoringSupported = true;
         } else {
            System.out.println("SelfMonitoring FAIL: isThreadCpuTimeSupported: false");
         }

         this.setThreadContentionMonitoringEnabled(true);
      }
   }

   public static SelfMonitoring instance() {
      return me;
   }

   private void setThreadContentionMonitoringEnabled(boolean b) {
      if (this.TMB.isThreadContentionMonitoringSupported()) {
         this.TMB.setThreadContentionMonitoringEnabled(b);
         this.logContention = b;
      } else {
         this.logContention = false;
      }
   }

   public String getThreadSelfInfoAsString() {
      StringBuilder sb = new StringBuilder();
      this.getThreadSelfInfo(sb);
      return sb.toString();
   }

   public void getThreadSelfInfo(StringBuilder sb) {
      if (this.selfMonitoringSupported) {
         SelfMonitoring.ThreadStatistic ts = this.getThreadSelfInfo();
         sb.append(";CPU TIME:; ");
         sb.append(NumberUtils.formatNanoTime(ts.cpuTime));
         sb.append(" ;User TIME:; ");
         sb.append(NumberUtils.formatNanoTime(ts.userTime));
         if (ts.extendedThreadInfo != null) {
            sb.append(" ;contention:; ");
            sb.append(ts.extendedThreadInfo.toString());
         }

         sb.append('\n');
      }
   }

   public SelfMonitoring.ThreadStatistic getThreadInfo(long threadID) {
      if (this.selfMonitoringSupported) {
         ThreadInfo threadInfo = null;
         long cpu = this.TMB.getThreadCpuTime(threadID);
         long user = this.TMB.getThreadUserTime(threadID);
         if (this.logContention) {
            threadInfo = this.TMB.getThreadInfo(threadID);
         }

         return new SelfMonitoring.ThreadStatistic(cpu, user, threadInfo);
      } else {
         return null;
      }
   }

   public SelfMonitoring.ThreadStatistic getThreadSelfInfo() {
      return this.getThreadInfo(Thread.currentThread().getId());
   }

   public SelfMonitoring.ThreadStatistic storeThreadInfo(String key) {
      SelfMonitoring.ThreadStatistic ts = this.getThreadSelfInfo();
      this.store(this.threadInfoCache, key, ts);
      ts.name = key;
      return ts;
   }

   public void storeGenerationInfo(String key, Object... value) {
      for (Object object : value) {
         this.store(this.generationInfoCache, key, object);
      }
   }

   private <T> void store(HashMap<String, ArrayList<T>> threadInfoCache, String key, T ts) {
      synchronized (threadInfoCache) {
         ArrayList<T> list = threadInfoCache.get(key);
         if (list == null) {
            list = new ArrayList<>();
            threadInfoCache.put(key, list);
         }

         list.add(ts);
      }
   }

   void foo() {
      long time = new Date().getTime() * 1000000L;
      long cput = 0L;
      double cpuperc = -1.0;
      if (this.TMB.isThreadCpuTimeSupported()) {
         if (new Date().getTime() * 1000000L - time > 1000000000L) {
            time = new Date().getTime() * 1000000L;
            cput = this.TMB.getCurrentThreadCpuTime();
         }

         if (!this.TMB.isThreadCpuTimeEnabled()) {
            this.TMB.setThreadCpuTimeEnabled(true);
         }

         if (new Date().getTime() * 1000000L - time != 0L) {
            cpuperc = (this.TMB.getCurrentThreadCpuTime() - cput) / (new Date().getTime() * 1000000.0 - time) * 100.0;
         }
      } else {
         cpuperc = -2.0;
      }
   }

   public HashMap<String, ArrayList<SelfMonitoring.ThreadStatistic>> getThreadCache() {
      return this.threadInfoCache;
   }

   public HashMap<String, ArrayList<Object>> getGenerationCache() {
      return this.generationInfoCache;
   }

   public class ThreadStatistic {
      public String name = null;
      public long cpuTime;
      public long userTime;
      public ThreadInfo extendedThreadInfo;

      public ThreadStatistic(long cpuTime, long userTime, ThreadInfo contention) {
         this.cpuTime = cpuTime;
         this.userTime = userTime;
         this.extendedThreadInfo = contention;
      }

      public ThreadStatistic(String name, long cpuTime, long userTime, ThreadInfo contention) {
         this.name = name;
         this.cpuTime = cpuTime;
         this.userTime = userTime;
         this.extendedThreadInfo = contention;
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();
         sb.append("SELF_MONITORING");
         if (this.name != null) {
            sb.append(" name: ").append(this.name);
         }

         sb.append(" CPUTIME(ns): ");
         sb.append(this.cpuTime);
         sb.append(" UserTIME(ns): ");
         sb.append(this.userTime);
         if (this.extendedThreadInfo != null) {
            sb.append(" Blocked#: ").append(this.extendedThreadInfo.getBlockedCount());
            sb.append(" Blocke Time(ms): ").append(this.extendedThreadInfo.getBlockedTime());
            sb.append(" Waited#:").append(this.extendedThreadInfo.getWaitedCount());
            sb.append(" Waited Time(ms): ").append(this.extendedThreadInfo.getWaitedTime());
         }

         return sb.toString();
      }
   }
}
