package pdgf.common.jmx;

import pdgf.common.events.GenerationEvent;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.DataGenerationException;

public interface PDGFManagementMBean {
   String JMX_OBJECT_NAME = PDGFManagementMBean.class.getPackage().getName() + ":type=" + PDGFManagementMBean.class.getSimpleName();
   String PDGF_JMX_READY = "JMX_READY" + JMX_OBJECT_NAME;
   String ATR_GENERATION_PROGRESS = "metaSchedulerProgress";
   String ATR_GENERATION_EVENT = "generationEvent";

   void startPDGFGeneration() throws DataGenerationException;

   void stopPDGFGeneration();

   void quitPDGF();

   void execCommand(String[] var1) throws ActionRunPreconditionException, Exception;

   void execCMDArgs(String[] var1) throws ActionRunPreconditionException, Exception;

   MetaSchedulerProgress getMetaSchedulerProgress();

   long getGenerationProgressUpdateInterval();

   void setGenerationProgressUpdateInterval(long var1);

   GenerationEvent getGenerationEvent();
}
