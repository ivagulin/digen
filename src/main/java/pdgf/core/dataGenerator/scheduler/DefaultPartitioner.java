package pdgf.core.dataGenerator.scheduler;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Partitioner;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.NotSupportedException;
import pdgf.core.parser.BooleanParser;
import pdgf.util.StaticHelper;

public class DefaultPartitioner extends Partitioner {
   private static final String ATTRIBUTE_PARSER_isStaticTableOnAllNodes = "" + StaticHelper.d("TTo7w7MELMwqYT7952R2SdHuKPUOEmMenCLXVBI=") + "";
   private static final String ATTRIBUTE_PARSER_isStaticTableOnAllNodes_desc = ""
      + StaticHelper.d(
         "cm5hH47d8i1rnJer4I6578YlRWj9514zPAFU7aSvE4D8wG55aYHrMNOxZAh0hFr0u+BYcfppq+Vbk01+jNQMa934b+Me16NPcPoua5+2iuXcqBly/k2dZls9MDZLJhCGjrczb1T3IMMPAO2srXTPfFqwgyq97OIDi/7dEszbXLDQeAcJVFH+1kdyr75ar7yfEoFgkp/YVXaD/yW9BBbhhyIHA82pSNaS4zBocloxaFLSYjDyhMu1PIymIQ=="
      )
      + "";
   private boolean isStaticTableOnAllNodes = true;

   public DefaultPartitioner() throws ConfigurationException {
      super("" + StaticHelper.d("i18XjwETvo3JGQaah6Vs/BJNUlKLSwu4BR4Z") + "");
   }

   @Override
   public Partition getPrePartition(Project p, Table t) {
      int tableID = t.getTableID();
      int updateID = 0;
      long rowStart = 0L;
      long rowStop = t.getSize() - 1L;
      return new Partition(tableID, updateID, rowStart, rowStop);
   }

   @Override
   public Partition getNodePartition(Project p, Partition prepartition) {
      int tableID = prepartition.getTableID();
      int updateID = prepartition.getUpdateID();
      boolean exclude = prepartition.isExcluded;
      Table tablesToGenerate = p.getTable(tableID);
      long nodeTableStart;
      long nodeTableStop;
      if (tablesToGenerate.isStatic()) {
         nodeTableStart = prepartition.rowStart;
         nodeTableStop = prepartition.rowStop;
         if (!this.isStaticTableOnAllNodes() && p.getNodeNumber() > 1) {
            exclude = true;
         }
      } else if (tablesToGenerate.isIncrementalUpdate()) {
         nodeTableStart = prepartition.rowStart;
         nodeTableStop = prepartition.rowStop;
         if (p.getNodeCount() != 1) {
            throw new NotSupportedException(
               ""
                  + StaticHelper.d(
                     "hwJrE80TXpmBncgVIMK6dDj7GuGlGx/q+8m9SntucEUt49h4Khh7ZX5lLTcZAiY1SCactBE1GWC6WKOoSF0914kvfaAYUsmo1KBKLLiRh3I2wOtDgC6P98VY4CMNvYcb0zwKXoVA5lnCI+A9QrQVwZzI2COZUu9WYK9wh/24hUsn4mK/H1WqtsKfJZLrbaNM0sc="
                  )
                  + ""
            );
         }
      } else {
         long rows = prepartition.rowStop - prepartition.rowStart + 1L;
         nodeTableStart = prepartition.rowStart + StaticHelper.getPartitionStart(rows, p.getNodeCount(), p.getNodeNumber()) - 1L;
         nodeTableStop = prepartition.rowStart + StaticHelper.getPartitionStop(rows, p.getNodeCount(), p.getNodeNumber()) - 1L;
      }

      return new Partition(tableID, updateID, nodeTableStart, nodeTableStop, exclude);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addAttrParser(
         new BooleanParser<Element>(false, true, ATTRIBUTE_PARSER_isStaticTableOnAllNodes, ATTRIBUTE_PARSER_isStaticTableOnAllNodes_desc, this) {
            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               DefaultPartitioner.this.isStaticTableOnAllNodes = theParsedValue;
            }
         }
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   public boolean isStaticTableOnAllNodes() {
      return this.isStaticTableOnAllNodes;
   }

   public void setStaticTableOnAllNodes(boolean isStaticTableOnAllNodes) {
      this.isStaticTableOnAllNodes = isStaticTableOnAllNodes;
   }
}
