package pdgf.plugin;

import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.Signaler;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.scheduler.DefaultPartitioner;
import pdgf.core.dataGenerator.scheduler.MetaScheduler;
import pdgf.core.dataGenerator.scheduler.Partition;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dataGenerator.worker.AbstractWorker;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Partitioner;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;

public abstract class Scheduler extends Element<Element> implements SchedulerIF, PDGFPlugin {
   public static final String NODE_PARSER_scheduler = "scheduler";
   private static final Logger log = Logger.getLogger(Scheduler.class);
   protected DataGenerator dataGenerator;
   private boolean isDefaultScheduler;
   protected MetaScheduler metascheduler;
   protected Partition schedulerWU;
   private int schedulerID;
   private Project defaultProject;
   private Project[] perThreadProjects;
   private boolean updatesSupported;
   protected int workerCount;
   private int workUnitSize;
   protected AtomicLong finishedWorkers;
   private Signaler signaler;
   protected boolean stopped;
   protected long startTime;
   protected long stopTime;
   private Partitioner partitioner = new DefaultPartitioner();

   public Scheduler(int workunitSize, String description, boolean updatesSupported) throws ConfigurationException {
      super("scheduler", description, null, Element.CONFIG_FILE_GENERATION);
      this.updatesSupported = updatesSupported;
      this.workUnitSize = workunitSize;
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
      this.workerCount = workers;
      if (this.signaler != null) {
         this.signaler.stopMe();
         this.signaler = null;
      }

      this.signaler = new Signaler(this.getNodeInfo() + "#signaler", true, new Signaler.SignalDispatcher() {
         @Override
         public void doSignal() {
            Scheduler.this.metascheduler.schedulerFinishedSignal();
         }
      });
      this.signaler.setPriority(Constants.CONCURRENT_SCHEDULER_SIGNALR_PRIORITY);
      this.signaler.start();
   }

   @Override
   public void configureWorkTask(Partition schedulerWU) throws ConfigurationException {
      this.schedulerWU = schedulerWU;
      this.schedulerWorkUnitChanged(schedulerWU);
   }

   public void schedulerWorkUnitChanged(Partition schedulerWU) throws ConfigurationException {
      this.stopped = false;
      this.stopTime = 0L;
      this.startTime = 0L;
      this.finishedWorkers = new AtomicLong(0L);
   }

   @Override
   public void start() {
      this.stopTime = 0L;
      this.startTime = System.currentTimeMillis();
      this.stopped = false;
   }

   @Override
   public void stop() {
      this.stopTime = System.currentTimeMillis();
      this.stopped = true;
   }

   public Partition getCurrentSchedulerWU() {
      return this.schedulerWU;
   }

   @Override
   public DataGenerator getDataGenerator() {
      return this.dataGenerator;
   }

   @Override
   public void setDataGenerator(DataGenerator dataGenerator) {
      this.dataGenerator = dataGenerator;
   }

   protected void generationFinished() {
      if (this.finishedWorkers.incrementAndGet() == this.workerCount) {
         this.stopped = true;
         this.stopTime = System.currentTimeMillis();
         this.signaler.signal();
      }
   }

   @Override
   public void isDefaultScheduler(boolean b) {
      this.isDefaultScheduler = true;
   }

   @Override
   public boolean isDefaultScheduler() {
      return this.isDefaultScheduler;
   }

   @Override
   public void setMetaScheduler(MetaScheduler msched) {
      this.metascheduler = msched;
   }

   public MetaScheduler getMetaScheduler() {
      return this.metascheduler;
   }

   public void setSchedulerID(int schedulerID) {
      this.schedulerID = schedulerID;
   }

   public int getSchedulerID() {
      return this.schedulerID;
   }

   public void setPerThreadProjects(Project[] perThreadProject) {
      this.perThreadProjects = perThreadProject;
   }

   public Project[] getPerThreadProjects() {
      return this.perThreadProjects;
   }

   public Project getPerThreadProject(int threadID) {
      return this.perThreadProjects[threadID];
   }

   public void setDefaultProject(Project defaultProject) {
      this.defaultProject = defaultProject;
   }

   public Project getDefaultProject() {
      return this.defaultProject;
   }

   @Override
   public int getWorkerCount() {
      return this.workerCount;
   }

   @Override
   public boolean updatesSupported() {
      return this.updatesSupported;
   }

   @Override
   public String getDescription() {
      return "Update capable: " + this.updatesSupported + "\n" + super.getDescription();
   }

   public int getWorkunitSize() {
      return this.workUnitSize;
   }

   @Override
   public Partitioner getPartitioner() {
      return this.partitioner;
   }

   @Override
   public abstract AbstractWorker getNewSchedulerWorker(Project var1, int var2, int var3, SchedulerIF var4, MetaScheduler var5) throws ConfigurationException;

   protected abstract void initStage0_configParsers() throws ConfigurationException;

   @Override
   protected final void initStage0_configParsers_() throws ConfigurationException {
      this.addNodeParser(
         new Scheduler.PartitionerNodeParser(false, Partitioner.NODE_PARSER_PARTITIONER, Partitioner.NODE_PARSER_PARTITONER_DESC, this),
         Project.CONFIG_FILE_GENERATION
      );
      this.initStage0_configParsers();
   }

   public abstract long getFirstSortingIDForPartition(Partition var1);

   public class PartitionerNodeParser extends AbstractParser<Scheduler> {
      public PartitionerNodeParser(boolean isRequired, String name, String desc, Scheduler parent) throws ConfigurationException {
         super(isRequired, true, name, parent, desc, Partitioner.class);
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         Scheduler.this.partitioner = ElementFactory.instance().getElementInstance(node, Partitioner.class, this.getParserParent());
         if (Scheduler.log.isDebugEnabled()) {
            Scheduler.log.debug(Scheduler.this.getParent() + " CUSTOM PARTITONER PLUGIN: " + Scheduler.this.partitioner.getClass().getName());
         }
      }
   }
}
