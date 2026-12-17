package pdgf.common.jmx;

import java.io.IOException;
import java.lang.management.LockInfo;
import java.lang.management.ManagementFactory;
import java.lang.management.MonitorInfo;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import javax.management.InstanceNotFoundException;
import javax.management.IntrospectionException;
import javax.management.MBeanOperationInfo;
import javax.management.MBeanServerConnection;
import javax.management.MalformedObjectNameException;
import javax.management.ObjectName;
import javax.management.ReflectionException;

public class ThreadMonitor {
   private MBeanServerConnection server;
   private ThreadMXBean tmbean;
   private ObjectName objname;
   private String findDeadlocksMethodName = "findDeadlockedThreads";
   private boolean canDumpLocks = true;
   private static final String LINE = "\n==============================\n";
   private static String INDENT = "    ";

   public ThreadMonitor(MBeanServerConnection server) throws IOException {
      this.server = server;
      this.tmbean = ManagementFactory.newPlatformMXBeanProxy(server, "java.lang:type=Threading", ThreadMXBean.class);

      try {
         this.objname = new ObjectName("java.lang:type=Threading");
      } catch (MalformedObjectNameException var4) {
         InternalError ie = new InternalError(var4.getMessage());
         ie.initCause(var4);
         throw ie;
      }

      this.parseMBeanInfo();
   }

   public ThreadMonitor() {
      this.tmbean = ManagementFactory.getThreadMXBean();
   }

   public StringBuilder threadDump() {
      return this.threadDump(new StringBuilder());
   }

   public StringBuilder threadDump(StringBuilder sb) {
      if (sb == null) {
         sb = new StringBuilder();
      }

      if (this.canDumpLocks) {
         if (this.tmbean.isObjectMonitorUsageSupported() && this.tmbean.isSynchronizerUsageSupported()) {
            this.dumpThreadInfoWithLocks(sb);
         }
      } else {
         this.dumpThreadInfo(sb);
      }

      return sb;
   }

   private void dumpThreadInfo(StringBuilder sb) {
      sb.append("Full Java thread dump").append("\n==============================\n");
      long[] tids = this.tmbean.getAllThreadIds();
      ThreadInfo[] tinfos = this.tmbean.getThreadInfo(tids, Integer.MAX_VALUE);

      for (ThreadInfo ti : tinfos) {
         this.printThreadInfo(ti, sb);
      }
   }

   private void dumpThreadInfoWithLocks(StringBuilder sb) {
      sb.append("\nFull Java thread dump with locks info").append("\n==============================\n");
      ThreadInfo[] tinfos = this.tmbean.dumpAllThreads(true, true);

      for (ThreadInfo ti : tinfos) {
         this.printThreadInfo(ti, sb);
         LockInfo[] syncs = ti.getLockedSynchronizers();
         this.printLockInfo(syncs, sb);
      }

      sb.append("\n");
   }

   private void printThreadInfo(ThreadInfo ti, StringBuilder sb) {
      this.printThread(ti, sb);
      StackTraceElement[] stacktrace = ti.getStackTrace();
      MonitorInfo[] monitors = ti.getLockedMonitors();

      for (int i = 0; i < stacktrace.length; i++) {
         StackTraceElement ste = stacktrace[i];
         sb.append(INDENT).append("at ").append(ste.toString()).append("\n");

         for (MonitorInfo mi : monitors) {
            if (mi.getLockedStackDepth() == i) {
               sb.append(INDENT).append("  - locked ").append(mi).append("\n");
            }
         }
      }
   }

   private void printThread(ThreadInfo ti, StringBuilder sb) {
      sb.append("\"")
         .append(ti.getThreadName())
         .append("\"")
         .append(" Id=")
         .append(ti.getThreadId())
         .append("\n  java.lang.Thread.State: ")
         .append(ti.getThreadState());
      if (ti.getLockName() != null) {
         sb.append(" on lock=" + ti.getLockName());
      }

      if (ti.isSuspended()) {
         sb.append(" (suspended)");
      }

      if (ti.isInNative()) {
         sb.append(" (running in native)");
      }

      if (ti.getLockOwnerName() != null) {
         sb.append(INDENT + " owned by " + ti.getLockOwnerName() + " Id=" + ti.getLockOwnerId());
      }

      sb.append("\n");
   }

   private void printMonitorInfo(ThreadInfo ti, MonitorInfo[] monitors, StringBuilder sb) {
      sb.append(INDENT).append("Locked monitors: count = ").append(monitors.length).append("\n");

      for (MonitorInfo mi : monitors) {
         sb.append(INDENT).append("  - " + mi).append(" locked at \n");
         sb.append(INDENT).append("      ").append(mi.getLockedStackDepth()).append(" ").append(mi.getLockedStackFrame()).append("\n");
      }
   }

   private void printLockInfo(LockInfo[] locks, StringBuilder sb) {
      sb.append(INDENT).append("Locked synchronizers: count = ").append(locks.length).append("\n");

      for (LockInfo li : locks) {
         sb.append(INDENT).append("  - ").append(li);
      }

      sb.append("\n");
   }

   public boolean findDeadlock(StringBuilder sb) {
      if (this.findDeadlocksMethodName.equals("findDeadlockedThreads") && this.tmbean.isSynchronizerUsageSupported()) {
         long[] tids = this.tmbean.findDeadlockedThreads();
         if (tids == null) {
            return false;
         }

         sb.append("Deadlock found :-\n");
         ThreadInfo[] infos = this.tmbean.getThreadInfo(tids, true, true);

         for (ThreadInfo ti : infos) {
            this.printThreadInfo(ti, sb);
            this.printLockInfo(ti.getLockedSynchronizers(), sb);
            sb.append("\n");
         }
      } else {
         long[] tids = this.tmbean.findMonitorDeadlockedThreads();
         if (tids == null) {
            return false;
         }

         ThreadInfo[] infos = this.tmbean.getThreadInfo(tids, Integer.MAX_VALUE);

         for (ThreadInfo ti : infos) {
            this.printThreadInfo(ti, sb);
         }
      }

      return true;
   }

   private void parseMBeanInfo() throws IOException {
      try {
         MBeanOperationInfo[] mopis = this.server.getMBeanInfo(this.objname).getOperations();
         boolean found = false;

         for (MBeanOperationInfo op : mopis) {
            if (op.getName().equals(this.findDeadlocksMethodName)) {
               found = true;
               break;
            }
         }

         if (!found) {
            this.findDeadlocksMethodName = "findMonitorDeadlockedThreads";
            this.canDumpLocks = false;
         }
      } catch (IntrospectionException var7) {
         InternalError ie = new InternalError(var7.getMessage());
         ie.initCause(var7);
         throw ie;
      } catch (InstanceNotFoundException var8) {
         InternalError iex = new InternalError(var8.getMessage());
         iex.initCause(var8);
         throw iex;
      } catch (ReflectionException var9) {
         InternalError iexx = new InternalError(var9.getMessage());
         iexx.initCause(var9);
         throw iexx;
      }
   }

   public static void main(String[] args) {
      ThreadMonitor tm = new ThreadMonitor();
      System.out.println(tm.threadDump(null).toString());
   }
}
