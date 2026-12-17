package pdgf.common.jmx;

import java.io.IOException;
import java.util.Arrays;
import java.util.TreeSet;
import javax.management.AttributeChangeNotification;
import javax.management.JMX;
import javax.management.MBeanServerConnection;
import javax.management.Notification;
import javax.management.NotificationListener;
import javax.management.ObjectName;
import javax.management.remote.JMXConnector;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.util.StaticHelper;

public class ClientTester {
   public static void main(String[] args) throws Exception {
      echo("\nCreate an RMI connector client and connect it to the RMI connector server");
      JMXServiceURL url = new JMXServiceURL("service:jmx:rmi:///jndi/rmi://:1199/jmxrmi");
      JMXConnector jmxc = JMXConnectorFactory.connect(url, null);
      ClientTester.ClientListener listener = new ClientTester.ClientListener();
      echo("\nGet an MBeanServerConnection");
      MBeanServerConnection mbsc = jmxc.getMBeanServerConnection();
      waitForEnterPressed();
      echo("\nDomains:");
      String[] domains = mbsc.getDomains();
      Arrays.sort((Object[])domains);

      for (String domain : domains) {
         echo("\tDomain = " + domain);
      }

      waitForEnterPressed();
      echo("\nMBeanServer default domain = " + mbsc.getDefaultDomain());
      echo("\nMBean count = " + mbsc.getMBeanCount());
      echo("\nQuery MBeanServer MBeans:");

      for (ObjectName name : new TreeSet<>(mbsc.queryNames(null, null))) {
         echo("\tObjectName = " + name);
      }

      waitForEnterPressed();
      echo("\n>>> Perform operations on Hello MBean <<<");
      ObjectName mbeanName = new ObjectName("pdgf.common.jmx:type=PDGFManagement");
      PDGFManagementMBean mbeanProxy = JMX.newMBeanProxy(mbsc, mbeanName, PDGFManagementMBean.class, true);
      echo("\nAdd notification listener...");
      mbsc.addNotificationListener(mbeanName, listener, null, null);
      MetaSchedulerProgress prog = mbeanProxy.getMetaSchedulerProgress();
      echo("\nProgressEleapsed = " + prog.getElapsedTime());
      echo("\nWaiting for notification...");
      sleep(40000);
      waitForEnterPressed();
      echo("\nClose the connection to the server");
      jmxc.close();
      echo("\nBye! Bye!");
   }

   private static void echo(String msg) {
      System.out.println(msg);
   }

   private static void sleep(int millis) {
      try {
         Thread.sleep(millis);
      } catch (InterruptedException var2) {
         var2.printStackTrace();
      }
   }

   private static void waitForEnterPressed() {
      try {
         echo("\nPress <Enter> to continue...");
         System.in.read();
      } catch (IOException var1) {
         var1.printStackTrace();
      }
   }

   public static class ClientListener implements NotificationListener {
      @Override
      public void handleNotification(Notification notification, Object handback) {
         ClientTester.echo("\nReceived notification:");
         ClientTester.echo("\tClassName: " + notification.getClass().getName());
         ClientTester.echo("\tSource: " + notification.getSource());
         ClientTester.echo("\tType: " + notification.getType());
         ClientTester.echo("\tMessage: " + notification.getMessage());
         if (notification instanceof AttributeChangeNotification) {
            AttributeChangeNotification acn = (AttributeChangeNotification)notification;
            ClientTester.echo("\tAttributeName: " + acn.getAttributeName());
            ClientTester.echo("\tAttributeType: " + acn.getAttributeType());
            ClientTester.echo("\tNewValue: " + acn.getNewValue());
            ClientTester.echo("\tOldValue: " + acn.getOldValue());
            ClientTester.echo("\nDump = " + StaticHelper.toString_(acn.getNewValue()));
         }
      }
   }
}
