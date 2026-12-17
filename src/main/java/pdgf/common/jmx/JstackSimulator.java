package pdgf.common.jmx;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.management.LockInfo;
import java.lang.management.ManagementFactory;
import java.lang.management.MonitorInfo;
import java.lang.management.RuntimeMXBean;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Properties;

public class JstackSimulator {
   private static final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
   private static final RuntimeMXBean runtimeMxBean = ManagementFactory.getRuntimeMXBean();
   private static final ThreadMXBean threadMxBean = ManagementFactory.getThreadMXBean();
   static int curPos = 0;
   static int[] array = new int[]{1, 2, 3};
   static long sumTime = 0L;
   static long sumInvocations = 0L;

   public static String dump() {
      StringWriter sw = new StringWriter();
      PrintWriter out = new PrintWriter(sw);
      ThreadInfo[] threads = threadMxBean.dumpAllThreads(true, true);
      out.println(df.format(new Date()));
      out.print(vmInfo(getProperties(runtimeMxBean)));
      out.println(':');

      for (ThreadInfo t : threads) {
         printThreadInfo(t, out);
      }

      out.close();
      return sw.toString();
   }

   private static String vmInfo(Properties prop) {
      String vmName = prop.getProperty("java.vm.name");
      String vmVer = prop.getProperty("java.vm.version");
      String vmInfo = prop.getProperty("java.vm.info");
      return "Full thread dump " + vmName + " " + vmVer + " " + vmInfo;
   }

   private static Properties getProperties(RuntimeMXBean runtimeMxBean) {
      Properties systemProperties = new Properties();
      systemProperties.putAll(runtimeMxBean.getSystemProperties());
      return systemProperties;
   }

   private static void printThreadInfo(ThreadInfo thread, PrintWriter out) {
      MonitorInfo[] monitors = thread.getLockedMonitors();
      out.println();
      out.print("\"");
      out.print(thread.getThreadName());
      out.print("\" tid=");
      out.println(thread.getThreadId());
      out.print("\tjava.lang.Thread.State: ");
      out.println(thread.getThreadState());
      LockInfo lock = thread.getLockInfo();
      String lockOwner = thread.getLockOwnerName();
      int index = -1;

      for (StackTraceElement st : thread.getStackTrace()) {
         index++;
         out.print("\t\tat ");
         out.println(st);
         if (index == 0) {
            if ("java.lang.Object".equals(st.getClassName()) && "wait".equals(st.getMethodName())) {
               if (lock != null) {
                  out.print("\t\t- waiting on ");
                  printLock(lock, out);
                  out.println();
               }
            } else if (lock != null) {
               if (lockOwner == null) {
                  out.print("\t\t- parking to wait for ");
                  printLock(lock, out);
                  out.println();
               } else {
                  out.print("\t\t- waiting to lock ");
                  printLock(lock, out);
                  out.print(" owned by \"");
                  out.print(lockOwner);
                  out.print("\" t@");
                  out.println(thread.getLockOwnerId());
               }
            }
         }

         printMonitors(monitors, index, out);
      }

      LockInfo[] synchronizers = thread.getLockedSynchronizers();
      out.println();
      printSynchronizers(synchronizers, out);
   }

   private static void printSynchronizers(LockInfo[] synchronizers, PrintWriter out) {
      out.println("\tLocked ownable synchronizers:");
      if (synchronizers != null && synchronizers.length != 0) {
         for (int i = 0; i < synchronizers.length; i++) {
            LockInfo li = synchronizers[i];
            out.print("\t- locked ");
            printLock(li, out);
            out.println();
         }
      } else {
         out.println("\t- None");
      }
   }

   private static void printMonitors(MonitorInfo[] monitors, int index, PrintWriter out) {
      if (monitors != null) {
         for (int i = 0; i < monitors.length; i++) {
            MonitorInfo mi = monitors[i];
            if (mi.getLockedStackDepth() == index) {
               out.print("\t\t- locked ");
               printLock(mi, out);
               out.println();
            }
         }
      }
   }

   private static void printLock(LockInfo lockInfo, PrintWriter out) {
      String id = Integer.toHexString(lockInfo.getIdentityHashCode());
      String className = lockInfo.getClassName();
      out.print("<0x");
      out.print(id);
      out.print("> (a ");
      out.print(className);
      out.print(")");
   }
}
