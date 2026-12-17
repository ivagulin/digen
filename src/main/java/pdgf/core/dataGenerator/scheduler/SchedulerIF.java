package pdgf.core.dataGenerator.scheduler;

import pdgf.common.events.UpdateProgress;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dbSchema.Partitioner;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.NotSupportedException;

public interface SchedulerIF {
   WorkUnit getNextWorkunit(int var1, WorkUnit var2);

   void start();

   void stop() throws NotSupportedException;

   void pause() throws NotSupportedException;

   boolean isPauseSupported();

   UpdateProgress getProgress() throws NotSupportedException;

   DataGenerator getDataGenerator();

   void setDataGenerator(DataGenerator var1);

   void isDefaultScheduler(boolean var1);

   boolean isDefaultScheduler();

   void setMetaScheduler(MetaScheduler var1);

   AbstractWorker getNewSchedulerWorker(Project var1, int var2, int var3, SchedulerIF var4, MetaScheduler var5) throws ConfigurationException;

   Class getSchedulerWorkerClass();

   int getWorkerCount();

   boolean updatesSupported();

   void configureWorkTask(Partition var1) throws ConfigurationException;

   Partitioner getPartitioner();
}
