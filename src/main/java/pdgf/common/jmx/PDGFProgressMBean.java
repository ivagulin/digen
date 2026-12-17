package pdgf.common.jmx;

public interface PDGFProgressMBean {
   String JMX_OBJECT_NAME = PDGFProgressMBean.class.getPackage().getName() + ":type=" + PDGFProgressMBean.class.getSimpleName();
   String PDGF_JMX_READY = "JMX_READY" + JMX_OBJECT_NAME;

   long getTotalStartTime();

   long getTableStartTime();

   long getUpdateStartTime();

   long getTotalElapsedTime();

   long getTableElapsedTime();

   long getUpdateElapsedTime();

   long getTotalTimeRemaining();

   long getTableTimeRemaining();

   long getUpdateTimeRemaining();

   double getTotalPercentage();

   double getTablePercentage();

   double getUpdatePercentage();

   long getTotalWrittenBytes();

   long getTableWrittenBytes();

   double getTotalWriteSpeed();

   double getTableWriteSpeed();

   String getCurrentTable();

   int getCurrentUpdateID();

   long getCurrentRow();

   long getGenerationProgressUpdateInterval();

   void setGenerationProgressUpdateInterval(long var1);
}
