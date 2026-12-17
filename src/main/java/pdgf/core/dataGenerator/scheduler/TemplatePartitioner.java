package pdgf.core.dataGenerator.scheduler;

import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.StaticHelper;

public class TemplatePartitioner extends DefaultPartitioner {
   private static final Logger log = Logger.getLogger(DefaultPartitioner.class);
   private String prePartitionSource = null;
   private String nodePartitionSource = null;
   private TemplatePartitioner.PrePartitionerTemplate prePartitioner = null;
   private TemplatePartitioner.NodePartitionerTemplate nodePartitioner = null;

   public TemplatePartitioner() throws ConfigurationException {
      this.setDescription("" + StaticHelper.d("e4e3Xo/WUH0IhPzl+05UgM17rfw0TDO6FgezcvnsCXNgzx/JBuHC") + "");
   }

   @Override
   public Partition getPrePartition(Project p, Table t) {
      return this.prePartitioner != null ? this.prePartitioner.getPrePartition(p, t) : super.getPrePartition(p, t);
   }

   public Partition getDefaultPrePartition(Project p, Table t) {
      return super.getPrePartition(p, t);
   }

   @Override
   public Partition getNodePartition(Project p, Partition prepartition) {
      return this.nodePartitioner != null ? this.nodePartitioner.getNodePartition(p, prepartition) : super.getNodePartition(p, prepartition);
   }

   public Partition getDefaultNodePartition(Project p, Partition prepartition) {
      return super.getNodePartition(p, prepartition);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      super.initStage0_configParsers();
      this.addNodeParser(
         new AbstractParser<TemplatePartitioner>(
            0, 1, true, "" + StaticHelper.d("CGQDxvbZ3gODmkURXys/Rny274w=") + "", this, "" + StaticHelper.d("bUn+QRnpoAmN02Q=") + "", null
         ) {
            @Override
            protected void parse(Node node) throws XmlException, ConfigurationException {
               String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
               TemplatePartitioner.this.prePartitionSource = text;
               TemplatePartitioner.this.prePartitioner = TemplatePartitioner.PrePartitionerTemplate.instance(
                  TemplatePartitioner.this.getNodeInfo(), TemplatePartitioner.this.prePartitionSource
               );
               if (TemplatePartitioner.this.getParent().getProject() == null) {
                  throw new ConfigurationException("" + StaticHelper.d("/CLNARPCqeO38trnAAyIsvwCL7+S2h91AscWzX0RJZfoHkbncA==") + "");
               } else {
                  TemplatePartitioner.this.prePartitioner.set(TemplatePartitioner.this.getParent().getProject(), this.getParserParent());
                  if (TemplatePartitioner.log.isDebugEnabled()) {
                     TemplatePartitioner.log.debug("" + StaticHelper.d("iiiH4zvUoTLjLBnxH1+jLewdC+xT620JzQ2eYXQUd4Lgdu90aFk=") + "" + this);
                  }
               }
            }
         }
      );
      this.addNodeParser(
         new AbstractParser<TemplatePartitioner>(
            0, 1, true, "" + StaticHelper.d("fC9haJLrY/XhhrH1mK3K3cj3oFpy") + "", this, "" + StaticHelper.d("ZnmsSWsWP4wnq6Y=") + "", null
         ) {
            @Override
            protected void parse(Node node) throws XmlException, ConfigurationException {
               String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
               TemplatePartitioner.this.nodePartitionSource = text;
               TemplatePartitioner.this.nodePartitioner = TemplatePartitioner.NodePartitionerTemplate.instance(
                  TemplatePartitioner.this.getNodeInfo(), TemplatePartitioner.this.nodePartitionSource
               );
               if (TemplatePartitioner.this.getParent().getProject() == null) {
                  throw new ConfigurationException("" + StaticHelper.d("xg6U2igsYyCt74wC9SpZXwEfnPE9PX48QkUlGX4HYir+cYq2gg==") + "");
               } else {
                  TemplatePartitioner.this.nodePartitioner.set(TemplatePartitioner.this.getParent().getProject(), this.getParserParent());
                  if (TemplatePartitioner.log.isDebugEnabled()) {
                     TemplatePartitioner.log.debug("" + StaticHelper.d("ZblYhrrkxNttLT2MPVsFbCSTwybAVbRcNKuai8RXaxCjN29Z2k+v") + "" + this);
                  }
               }
            }
         }
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.prePartitionSource != null && log.isDebugEnabled()) {
         log.debug(
            ""
               + StaticHelper.d("wx9q2nLtI/FkAPJutsoRrVT1Y4XiOewq1LvGIXHUhA4PYu2ljII0ezEmTA==")
               + ""
               + super.getClass()
               + ""
               + StaticHelper.d("JIes4honYQMd")
               + ""
               + this
         );
      }

      if (this.nodePartitionSource != null && log.isDebugEnabled()) {
         log.debug(
            ""
               + StaticHelper.d("rxZcvGPeR6foAr3efYs7RmAGibcs8iYknar5YJSwkO1l//54CT/WV+mMezo=")
               + ""
               + super.getClass()
               + ""
               + StaticHelper.d("KSRCU5lXexPh")
               + ""
               + this
         );
      }
   }

   public abstract static class NodePartitionerTemplate {
      public Project project;
      private TemplatePartitioner defaultPartitioner;
      private static final String methodSignature = ""
         + StaticHelper.d("sSFYxXjxdz0DL7igISmpzQ==")
         + ""
         + Partition.class.getName()
         + ""
         + StaticHelper.d("VuTto0Sana2lNs13oTX6dV2ilKCPvie9Ljs=")
         + ""
         + Project.class.getName()
         + ""
         + StaticHelper.d("Qa7ywDUVukHa6W+laMB3nlbW")
         + ""
         + Partition.class.getName()
         + ""
         + StaticHelper.d("GIPqrVBDXf7gnT/11ZtHjCWOkn0OcqL8+g==")
         + "";
      private static final String methodTail = "" + StaticHelper.d("R8z8HNkAoaEJkw==") + "";

      public abstract Partition getNodePartition(Project var1, Partition var2);

      public static TemplatePartitioner.NodePartitionerTemplate instance(String name, String methodBody) throws ConfigurationException {
         StringBuilder sb = new StringBuilder(methodSignature);

         try {
            sb.append(
               StaticHelper.stripAllDollarWrapers(
                  methodBody, "" + StaticHelper.d("hlYY90hOrSXAkAN83a7Uw3tbPy6M+Q==") + "", "" + StaticHelper.d("EbGmgJ5TRDhh02Y=") + ""
               )
            );
            sb.append(methodTail);
            String[] sourcesForMethods = new String[]{sb.toString()};
            return CompileableTemplateFactory.instance()
               .getTemplateClass(name, sourcesForMethods, TemplatePartitioner.NodePartitionerTemplate.class, new Class[0]);
         } catch (Exception var5) {
            String helper = ""
               + StaticHelper.d("H0JuGunibIKksAvn38uU3qJLk2IFUmMbCrCbioyNOUuXMWHw/LAMyZqDlllQYx9nlOQuBXDatq/aBgQVJwbSFJYPR2syDBf1qgbb4OH6mA2FXs0=")
               + ""
               + TemplatePartitioner.NodePartitionerTemplate.class.getSimpleName()
               + ""
               + StaticHelper.d("jIt3BI0Ymksca3UqzQxGoeO6DA8mPfc=")
               + ""
               + TemplatePartitioner.NodePartitionerTemplate.class.getName()
               + ""
               + StaticHelper.d("SsDqK8jXICzRcJU=")
               + ""
               + sb.toString()
               + ""
               + StaticHelper.d("XH3CqtCDCvSlfw==")
               + "";
            throw new ConfigurationException(
               ""
                  + StaticHelper.d("Ii1eXi60uGCrqCAp4sV84CjvySMB0PnI2V7mbTWbdEy35N7fxVXd")
                  + ""
                  + var5.getClass().getName()
                  + ""
                  + StaticHelper.d("su3231ObyYi3Nw==")
                  + ""
                  + var5.getMessage()
                  + helper,
               var5
            );
         }
      }

      public Table getTable(Partition wu) {
         return this.project.getTable(wu.tableID);
      }

      public Project getProject() {
         return this.project;
      }

      public int getNodeCount() {
         return this.project.getNodeCount();
      }

      public int getNodeNumber() {
         return this.project.getNodeNumber();
      }

      public double getProperty(String name) throws XmlException {
         return this.project.getXMLProperty(name);
      }

      public void set(Project project, TemplatePartitioner defaultPartitioner) {
         this.project = project;
         this.defaultPartitioner = defaultPartitioner;
      }

      public TemplatePartitioner getParentPartitioner() {
         return this.defaultPartitioner;
      }
   }

   public abstract static class PrePartitionerTemplate {
      public Project project;
      private TemplatePartitioner defaultPartitioner;

      public abstract Partition getPrePartition(Project var1, Table var2);

      public static TemplatePartitioner.PrePartitionerTemplate instance(String name, String methodBody) throws ConfigurationException {
         StringBuilder sb = new StringBuilder();
         sb.append(
            ""
               + StaticHelper.d("XR8viPy2bN54ov/za0S/Sg==")
               + ""
               + Partition.class.getName()
               + ""
               + StaticHelper.d("4Q+HmcbzPA/C4Oqvrr8Fc/KN6TMxFyCEEQ==")
               + ""
               + Project.class.getName()
               + ""
               + StaticHelper.d("LJmTJ2pfdqRKMtZutiKvk7X3")
               + ""
               + Table.class.getName()
               + ""
               + StaticHelper.d("UvattSxWwZGw561ZwahuIPbD")
               + ""
         );

         try {
            sb.append(
               StaticHelper.stripAllDollarWrapers(
                  methodBody, "" + StaticHelper.d("sKiIbUSNTso0zSKduESySlbZz4W2MtI=") + "", "" + StaticHelper.d("PDnuWYyxOU0k/S8c") + ""
               )
            );
            sb.append("" + StaticHelper.d("K1McLZ70pTRm+g==") + "");
            String[] sourcesForMethods = new String[]{sb.toString()};
            return CompileableTemplateFactory.instance()
               .getTemplateClass(name, sourcesForMethods, TemplatePartitioner.PrePartitionerTemplate.class, new Class[0]);
         } catch (Exception var5) {
            String helper = ""
               + StaticHelper.d("GxlutD0r88H/r4346HC7wSOwEF/ddwNlG53Sf3jjQiS0YCt2uJ64HZyY9IeYumz5hcVrqHQTk6qUP4CWHErbGX/VBvTMYu2BwZhrSWoRJ/Zc9Hc=")
               + ""
               + TemplatePartitioner.PrePartitionerTemplate.class.getSimpleName()
               + ""
               + StaticHelper.d("P8XJx1FHHzOuVbrRy407ftfxiFXkgvU=")
               + ""
               + TemplatePartitioner.PrePartitionerTemplate.class.getName()
               + ""
               + StaticHelper.d("NJxbk8AfNp1E5Og=")
               + ""
               + sb.toString()
               + ""
               + StaticHelper.d("IqxqLEtGYMRCRQ==")
               + "";
            throw new ConfigurationException(
               ""
                  + StaticHelper.d("LkyZop3WPxuWH7yxyAUDczn/Q8x7tIromvjw6tJvJX14g2YqjC2u")
                  + ""
                  + var5.getClass().getName()
                  + ""
                  + StaticHelper.d("a3FPjEE0DpyZhQ==")
                  + ""
                  + var5.getMessage()
                  + helper,
               var5
            );
         }
      }

      public Project getProject() {
         return this.project;
      }

      public int getNodeCount() {
         return this.project.getNodeCount();
      }

      public int getNodeNumber() {
         return this.project.getNodeNumber();
      }

      public double getProperty(String name) throws XmlException {
         return this.project.getXMLProperty(name);
      }

      public void set(Project project, TemplatePartitioner defaultPartitioner) {
         this.project = project;
         this.defaultPartitioner = defaultPartitioner;
      }

      public TemplatePartitioner getParentPartitioner() {
         return this.defaultPartitioner;
      }
   }
}
