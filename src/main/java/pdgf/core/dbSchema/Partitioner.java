package pdgf.core.dbSchema;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.scheduler.DefaultPartitioner;
import pdgf.core.dataGenerator.scheduler.Partition;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Scheduler;
import pdgf.util.StaticHelper;

public abstract class Partitioner extends Element<Scheduler> {
   public static final String NODE_PARSER_PARTITIONER = "" + StaticHelper.d("P9RgGFvdgFpcokgznUWkqxUSig==") + "";
   public static final String NODE_PARSER_PARTITONER_DESC = ""
      + StaticHelper.d(
         "h2eRCNGCVmnwSitjmKd/sEgIF5Q0lDtLNe6N3TV6585Hna4+HzHBeLK6PW5A//4heWP89mGe6bwMEgrzmfbyZFKIDYL5o3WAmgvqpdBMWKmbmxwzguFrmjpDIEZlWNDXRi7vMYuOohYz/+mgEJvruJDVObxrZGa/2rmDeEvreOYugxGu6ZkWimy8HKCBhOhjgz3wKnMDkH23HBcJTaDdjetCG+rP"
      )
      + ""
      + DefaultPartitioner.class.getName();

   public Partitioner(String description) throws ConfigurationException {
      super(NODE_PARSER_PARTITIONER, description, null, Element.CONFIG_FILE_GENERATION);
   }

   public abstract Partition getPrePartition(Project var1, Table var2);

   public abstract Partition getNodePartition(Project var1, Partition var2);

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   protected final void initStage0_configParsers_() throws ConfigurationException {
      this.initStage0_configParsers();
   }

   protected abstract void initStage0_configParsers() throws ConfigurationException;
}
