package pdgf.core.dbSchema;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.DoubleParser;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.OutputNodeParser;
import pdgf.core.parser.SchedulerNodeParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.Output;
import pdgf.plugin.Scheduler;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;

public class Table extends Element<Project> {
   private static final Logger log = Logger.getLogger(Table.class);
   public static final String ATTRIBUTE_PARSER_type = "" + StaticHelper.d("zZ3WlUELebW2p6lj") + "";
   public static final String NODE_PARSER_table = "" + StaticHelper.d("3txjfqD8t/7EsV9g2g==") + "";
   public static final String NODE_PARSER_fields = "" + StaticHelper.d("6zepmIhceiz18xQNwRw=") + "";
   public static final String NODE_PARSER_fixedSize = "" + StaticHelper.d("3kXXI1GTR9G1C7g7NSfVOX4=") + "";
   public static final String NODE_PARSER_static = "" + StaticHelper.d("aXhjCXbMqCzeATIpMIw=") + "";
   public static final String NODE_PARSER_exclude = "" + StaticHelper.d("WkWdvoda3dAmxs/CLJDS") + "";
   public static final String NODE_PARSER_updateBB = "" + StaticHelper.d("H1XkB5bp/ocy5jCnv9MYatkR4PuZDA==") + "";
   public static final String NODE_PARSER_subTable = "" + StaticHelper.d("evkqXEQMJTupDKNoMG4haA==") + "";
   public static final String NODE_PARSER_size = "" + StaticHelper.d("fWpS2EDbhaynMc4f") + "";
   public static final String Node_PARSER_sameSeedAs = "" + StaticHelper.d("1xRcN7ChqF74gWXFo9bVE9SUEbC65XY=") + "";
   public static final String NODE_PARSER_isIncremental = "" + StaticHelper.d("fQ/XAmmYEjRNtUBMVPs5ts4uHQ==") + "";
   public static final String NODE_PARSER_updateLastID = "" + StaticHelper.d("AzubMu0TlIBUiNy4wN6ThYrwcb8=") + "";
   public static final String NODE_PARSER_updateFirstID = "" + StaticHelper.d("9Oa4YBLO3FcAf9VRRehvTGk2Esg5") + "";
   public static final String NODE_PARSER_newPercentage = "" + StaticHelper.d("dA+FZFo+ciw1lPc+SHJ1uLSUFZT/") + "";
   public static final String NODE_PARSER_changedPercentage = "" + StaticHelper.d("NM/GrZs2Ak7gdEHRduVx6rgAQDEbRAbA") + "";
   public static final String NODE_PARSER_deletePercentage = "" + StaticHelper.d("dbPZHqBk8H4nKvWG+KBO6HGim2u63L9Y") + "";
   public static final String NODE_PARSER_minUpdateSize = "" + StaticHelper.d("G8IuSDS/YVX8k9vDFLsUlrrS8SWP") + "";
   public static final String NODE_PARSER_updateLastID_desc = ""
      + StaticHelper.d("u+F2ZmYpp8VwA7PjOa3FYJoByZq9Mct5Zq97SrvuC+Qd/8UDvdMMaPNZH98sDssMOX3OG7fGYr5A8MwNXpbbLKFYS+5ZDHLqfI1sB0Xz97nFJbHclA==")
      + "";
   public static final String NODE_PARSER_updateFirstID_desc = "" + StaticHelper.d("vKNIY52T8zd+s2otmXFeQ7uVAlgCBwf42mUsSBhJEPWo8OiVPk2OJApT1z6uIWcD5reC") + "";
   public static final String NODE_PARSER_newPercentage_desc = ""
      + StaticHelper.d(
         "0Y0/vEZdWrRjharzSzhkM2Za1bLiDT3siyDwP5nCv3K559CKfgPIk3dwokQPw7zXSlKhvX/Xnrs9+dXmnkMLvxX9yf0/RQJ1lERUSwDCngcDtwmbgWy1182ebrYTHEGaB/vGGA=="
      )
      + "";
   public static final String NODE_PARSER_changedPercentage_desc = ""
      + StaticHelper.d(
         "UAAgyMgyu179qaW1zX42qkhI6AhIrrONwd5uJ0JoMYF+a8Uip2iXWPPMYh3ErkWyvJWTSjJPO1Kubm23/oVzRZ2Qgr7+105HKpuJHL1QCMBgc6fd5DoJ3Ig8WCJOolQTlW5XVgBdQoX2v4qNsw=="
      )
      + "";
   public static final String NODE_PARSER_deletePercentage_desc = ""
      + StaticHelper.d(
         "9Jhvb5iraahy5zMN7QVgCvJNgkAzVArlX81KyQy8FzZDmFt9nKRFdPTHY2m2f9DGoz/r28RgltWd/y/mFZCvDYg+bbQ9DVKeDraieWiZfCLCZO1+vb5MW2uMN/GHLpaO6GxoUxLpQ4VaeJLWLw=="
      )
      + "";
   public static final String NODE_PARSER_minUpdateSize_desc = ""
      + StaticHelper.d("N+UAvsb0FScwnoCeEW3p73zNiBK8IOiGYo3UMaOgThoULcpYkKE2kRPMnWfXtaKw82kLjN7xHPV21nsJfAUQeplSaAGh9dkp76A8w36Y2Q==")
      + ""
      + NODE_PARSER_newPercentage
      + ""
      + StaticHelper.d("PH2hEsrung552w==")
      + ""
      + NODE_PARSER_changedPercentage
      + ""
      + StaticHelper.d("QITYv7J2IzNU2g==")
      + ""
      + NODE_PARSER_changedPercentage
      + ""
      + StaticHelper.d(
         "UjMuuxSTbAZu6Z8LLxv8b8Dlh9MYvuvbSrpD0Ly9vGgtaJCWj+9uEUu5rUenGRS/X0CIeGODOtRE+s3PKASQryrn+5c8AR/X1QsgEXGHwM+Pbim8AYgYk1Afkx/tl9KIz5dB6xqztkI8wjRf4Kfahl1JzzvldRPXicxwGHUW"
      )
      + "";
   public static final String NODE_PARSER_isIncremental_desc = ""
      + StaticHelper.d(
         "+SsuLU0CqMK5kSpPAUDTPk8VM0MXXPnBh4DAASjmAJ7djTYA1p4urPCZuTwVaZk5Mrg5ejBQhriFKqk3XO2W3wtKnFvxjFE0tOzkdQ+FO9OAm6QAyIvod4qQyGhO4eWtHlLQt81gGHN5m7JYCpsWM0gbQ49iHkL3"
      )
      + "";
   public static final String Node_PARSER_sameSeedAs_desc = ""
      + StaticHelper.d(
         "UEZLKGRoVvVVnWvlXOKQsh5eEgHFqDGR/jeKMxiitODVPZrojLh9B7HmGfkPfYL7DEfGpQZpC/wu09TZPLkDf4iEgO6mmbUzpe3PgsvCAnAlEbrdnL5D536QSPbvbd8OHiOyrmTUBfRcAEP690a1LQQHxitycrj+Y5psZ00XZ/f3vP1brxXPx40QmyVpYuqgr2Q5PYUqBXB9ttsGcqq3L1LM1Ta4eGaQ0Z62wYgWGTlsnvYVy+b0fLGc67aAMO5CY1GmDttEcSnp"
      )
      + "";
   private static final String NODE_PARSER_size_desc = ""
      + StaticHelper.d("eu0J5I3Ohomv8jamSrG1B2Ka+RDzClzj4O7sTjgF1fjapjeLC+u3l3rCLyZFYkyNNoqXObCR+g==")
      + ""
      + NODE_PARSER_isIncremental
      + ""
      + StaticHelper.d("6bv+IuD5AWzlz09NTnk2eQ==")
      + ""
      + NODE_PARSER_size
      + ""
      + StaticHelper.d(
         "t2Dp16rMxtr7t+lyysUmvtDEqkPLr5w4oy+Bk0cZcZhCkQ4ypDxbddf3hXc+fimxigRa1VPQLxedPhHPvkCEsJOzUcpwAI3INYhW6Vxj3CmYRcnvLXHLf4Je2fCY1qlUXyku60UYd91Fi7cq5A=="
      )
      + ""
      + NODE_PARSER_minUpdateSize
      + ""
      + StaticHelper.d("/AHSp+ygGljJMfw=")
      + ""
      + NODE_PARSER_deletePercentage
      + ""
      + StaticHelper.d("wehvNYGBSClD")
      + "";
   private static final String ATTRIBUATE_PARSER_Name_desc = ""
      + StaticHelper.d("OXmKrJjf5v1HgkFp9AlO/rsLAQQRFsLblFQaH4WaxioXoqTIdA8aP+O8XUOJ8IPurz1BqdNFfw==")
      + "";
   public static final int LAST_TABLE_ID = -2147483647;
   private Table.Type tableType = Table.Type.getDefault();
   private boolean isStatic = false;
   private boolean isExcluded = false;
   private int tableID = Integer.MIN_VALUE;
   private long size = -2147483648L;
   private int updateLastID = Integer.MIN_VALUE;
   private int updateFirstID = Integer.MIN_VALUE;
   private double newPercentage = Double.NaN;
   private double changedPercentage = Double.NaN;
   private double deletePercentage = Double.NaN;
   private long minNewRowsPerUpdate = -2147483648L;
   private Field[] fields;
   private HashMap<String, Integer> fieldIDs = new HashMap<>();
   private UpdateBlackBox updateBlackBox = null;
   private String[] subTableNames = null;
   private Table[] subTables = null;
   private Table sameSeedAsTable = null;
   private String sameSeedAsTableName = null;

   public Table(Project parent) throws XmlException, ConfigurationException {
      super(NODE_PARSER_table, "" + StaticHelper.d("M2H2fXyG3jKqGbIg/s6/uD4T//IcnjXCalnefe845wW5vkI=") + "", parent);
   }

   public Table() throws ConfigurationException {
      super(NODE_PARSER_table, "" + StaticHelper.d("vWYyN2ER0G0LHcr3vt2k9vzJTRfv5QPeSGa/irZQBDqr+rg=") + "");
   }

   @Override
   public void initStage2_NodeRelations() throws XmlException, ConfigurationException {
      this.initStage1_1_GetValuesFromGenericParser();
      super.initStage2_NodeRelations();
   }

   public void initStage1_1_GetValuesFromGenericParser() throws ConfigurationException, XmlException {
      if (this.isIncrementalUpdate()) {
         StringBuilder err = new StringBuilder();
         if (this.updateFirstID < 0) {
            this.updateFirstID = 0;
         }

         if (this.updateFirstID > this.updateLastID) {
            err.append('<');
            err.append(NODE_PARSER_updateFirstID);
            err.append("" + StaticHelper.d("K00KKIWHDggTHv9gCUt1GaeJCtbGQ+9lZcgVITYDXBf5wyJfVOhisxslJRniAwVoHe/jAE0=") + "");
            err.append(NODE_PARSER_updateLastID);
            err.append("" + StaticHelper.d("fo/U6KlGJK09ow==") + "");
         }

         if (Double.isNaN(this.newPercentage) || this.newPercentage < 0.0 || this.newPercentage > 100.0) {
            err.append('<');
            err.append(NODE_PARSER_newPercentage);
            err.append(
               "" + StaticHelper.d("T4rLS3NTPZDMmjFfTqamMpS11jZEuu9gxqLiyIH0RdXgQ/Qe+tU7gl04nDQ/FQ10Mm836s9HhWXqES08xYBH8D/SiPnYpCGAY9SXNTHL5oC7CGUv4OzL") + ""
            );
            err.append(this.changedPercentage);
            err.append("" + StaticHelper.d("x2kgYAP2bJuj") + "");
         }

         if (Double.isNaN(this.changedPercentage) || this.changedPercentage < 0.0 || this.changedPercentage > 100.0) {
            err.append('<');
            err.append(NODE_PARSER_changedPercentage);
            err.append(
               "" + StaticHelper.d("nlT5IrE9Ywn9brgQjQkRXVEZgHyu7ssgbKv6zvVNWw/s1lgiy9c1Fh3DX32SMWeVc1Dd9VuTbG+vHkbvKv2D0os1DDEjHw9nUqXLzXykyGTHPJKU1v+A") + ""
            );
            err.append(this.changedPercentage);
            err.append("" + StaticHelper.d("L96RXEzY+sVC") + "");
         }

         if (Double.isNaN(this.deletePercentage) || this.deletePercentage < 0.0 || this.deletePercentage > 100.0) {
            err.append('<');
            err.append(NODE_PARSER_deletePercentage);
            err.append(
               "" + StaticHelper.d("RQk8f3WyoqWH65e8++RjlakJv6XrifNbm6KlEcboUX4x8dawZQQBXLUPiEqEx83oLFtYJdM0ec/oX4t60A58Zo6AtP1CBBihY8x6cGYNT28Z+JXUMxEG") + ""
            );
            err.append(this.deletePercentage);
            err.append("" + StaticHelper.d("B/nPD6+ked8c") + "");
         }

         if (this.minNewRowsPerUpdate == -2147483648L || this.minNewRowsPerUpdate < 1L) {
            err.append('<');
            err.append(NODE_PARSER_minUpdateSize);
            err.append(
               ""
                  + StaticHelper.d("g3X28HhsvDDB/cTfzleEUvf0SYypuJrQ8pJCGnYOqhRCICEkmJQkC32QkIPgAy2znGIGeoQluvmY9f2/1KxD65eBmcbnLOnT7uhGvOBtWKqXOQVuiYHdac8=")
                  + ""
            );
            err.append(this.minNewRowsPerUpdate);
            err.append("" + StaticHelper.d("JRcTj20G7+kJ") + "");
         }

         if (this.updateLastID == Integer.MIN_VALUE || this.updateLastID < 0) {
            err.append('<');
            err.append(NODE_PARSER_updateLastID);
            err.append(
               ""
                  + StaticHelper.d("cS7CK+Ns5tRp+DEOzFAvfdEEYxWn8r+q4FHFulDMLbbOTmiJ5BZw5JpTIYX8aVyue/twut/u/cJPQlbr3f2B4oVXEo6DL32T8GbsfOSsgxAayet4mpMvYvo=")
                  + ""
            );
            err.append(this.updateLastID);
            err.append("" + StaticHelper.d("rWQF9PAlK4uF") + "");
         }

         if (!NumberUtils.compareDoubleWithPrecision(100.0, this.newPercentage + this.deletePercentage + this.changedPercentage)) {
            err.append("" + StaticHelper.d("IxPj8/WgyIHhWVnpVNWx9//fxCQ=") + "");
            err.append(NODE_PARSER_changedPercentage);
            err.append("" + StaticHelper.d("CeWuKkn+pK2y4w==") + "").append(this.changedPercentage);
            err.append("" + StaticHelper.d("HvanuohhNynFBnA=") + "").append(NODE_PARSER_deletePercentage);
            err.append("" + StaticHelper.d("2A88KkPkzvSwKg==") + "").append(this.deletePercentage);
            err.append("" + StaticHelper.d("0ZM8zumfrdn07beS5HY=") + "");
            err.append(NODE_PARSER_newPercentage);
            err.append("" + StaticHelper.d("AbKvSjcK6dch/Q==") + "").append(this.newPercentage);
            err.append("" + StaticHelper.d("Am4zHd8yu0haZm8ZNDFU/Q502QmFeqGTZzY=") + "");
            err.append(this.newPercentage + this.deletePercentage + this.changedPercentage);
         }

         if (err.length() != 0) {
            throw new XmlException(
               this.getNodeInfo()
                  + ""
                  + StaticHelper.d("1KpVHSaIjBAzBw==")
                  + ""
                  + NODE_PARSER_isIncremental
                  + ""
                  + StaticHelper.d("3Ilofzhubpe0Mli9Yt79ZYGcBb0jGNbLJj6Dc59HsG0ZVplpnMhV7Ts3jb+XWLpVdyId3NFwyF9zOlc+Q+5QM3JIuXDG5bfWFqkAKJHKnko=")
                  + ""
                  + err.toString()
            );
         }
      }

      if (!this.getProject().isClone() && this.getProject().isGenerationConfigLoaded()) {
         SchedulerNodeParser snp = (SchedulerNodeParser)this.getNodeParser("scheduler", Element.CONFIG_FILE_GENERATION);
         Scheduler tableSpecificScheduler;
         if (snp.isExecuted()) {
            tableSpecificScheduler = snp.getScheduler();
            snp.setScheduler(null);
         } else {
            tableSpecificScheduler = SchedulerNodeParser.getNewScheduler(this.getParent().getDefaultSchedulerNode());
         }

         if (this.isIncrementalUpdate() && !tableSpecificScheduler.updatesSupported()) {
            throw new XmlException(
               this.getNodeInfo()
                  + ""
                  + StaticHelper.d("czEZeJiE+e8iO4otg3Tu82ZmIG4vnmFcweh7OCj7DLI/2L9RZsK+Rn1iyKV/L9z995khhPpaMxdU27HfF269ehBWpgmB+up1rMEH")
                  + ""
                  + tableSpecificScheduler.getNodeInfo()
                  + ""
                  + StaticHelper.d("3Q++atzoI5/tAD1JXuZteZrqQByKRMiBw7XPsKNr9TEMcKAh/XNapfvKDGdml2JC")
                  + ""
            );
         }

         this.getParent().setTableScheduler(this.tableID, tableSpecificScheduler);
         tableSpecificScheduler.setSchedulerID(this.tableID);

         try {
            this.addChild(tableSpecificScheduler);
         } catch (InvalidElementException var8) {
            throw new XmlException(this.getNodeInfo() + var8.getMessage());
         }

         OutputNodeParser onp = (OutputNodeParser)this.getNodeParser("output", Element.CONFIG_FILE_GENERATION);
         Output tableSpecificOutput;
         if (onp.isExecuted() && (tableSpecificOutput = onp.getOutput()) != null) {
            tableSpecificOutput.setOutputID(this.tableID);
            onp.setOutput(null);
         } else {
            tableSpecificOutput = OutputNodeParser.getNewOutput(this.getParent().getDefaultOutputNode(), this);
            tableSpecificOutput.setOutputID(this.tableID);
         }

         this.getParent().setTableOutput(this.tableID, tableSpecificOutput);

         try {
            this.addChild(tableSpecificOutput);
         } catch (InvalidElementException var7) {
            throw new XmlException(this.getNodeInfo() + var7.getMessage());
         }
      }

      if (this.isIncrementalUpdate()) {
         Table.UpdateBBParser ubbParser = (Table.UpdateBBParser)this.getNodeParser(NODE_PARSER_updateBB);
         if (this.updateBlackBox == null) {
            this.updateBlackBox = new UpdateBlackBox();

            try {
               this.addChild(this.updateBlackBox);
            } catch (InvalidElementException var6) {
               throw new ConfigurationException(
                  XMLUtil.getXmlNodePath(ubbParser.getLastNode()) + "" + StaticHelper.d("KrSuzc6XCRgG6w==") + "" + var6.getMessage()
               );
            }
         }
      }
   }

   @Override
   protected void initStage3_Referenzes() throws XmlException, ConfigurationException {
      Project p = this.getProject();
      if (this.tableType == Table.Type.Composite || this.tableType == Table.Type.CompositeUpdate) {
         if (this.subTableNames == null || this.subTableNames.length <= 0) {
            StringBuilder sb = new StringBuilder();
            sb.append(this.getNodeInfo());
            sb.append(' ').append(ATTRIBUTE_PARSER_type);
            sb.append("" + StaticHelper.d("+q6eC33PtTqcjoZbFaVsoyNf2L2QHPIjOBHT") + "").append(this.tableType);
            sb.append("" + StaticHelper.d("yYZdCOudw5hxAV1kq6WAtmsw7yAEoRe9Iv96NAXCGzfwleyRre6MmisSorYzUnG3StzINLQ=") + "");
            sb.append("" + StaticHelper.d("Wev/5Z624+ky") + "")
               .append(this.getNodeTagName())
               .append(' ')
               .append(Element.ATTRIBUTE_PARSER_Name)
               .append("" + StaticHelper.d("CE/BhTrzGyclpg==") + "")
               .append(this.getName())
               .append("" + StaticHelper.d("sJBhd+VuNe46PA==") + "");
            sb.append("" + StaticHelper.d("ELwl87Xi/Cp5z1I=") + "").append(Project.NODE_PARSER_tables).append('>');
            sb.append("" + StaticHelper.d("PihDwdw4yF4SPEQ+") + "").append(NODE_PARSER_table);
            sb.append(' ').append(Element.ATTRIBUTE_PARSER_Name).append("" + StaticHelper.d("PbzKAZvp+41vMW/lm1riyr1RRzvnEw==") + "");
            sb.append("" + StaticHelper.d("NseZRg/F7PzfzSCppRM=") + "");
            sb.append("" + StaticHelper.d("lfE4RvmYQbfMagzg") + "").append(Project.NODE_PARSER_tables).append('>');
            throw new XmlException(sb.toString());
         }

         this.subTables = new Table[this.subTableNames.length];

         for (int i = 0; i < this.subTableNames.length; i++) {
            Table refTable = p.getTable(this.subTableNames[i]);
            if (refTable == null) {
               throw new XmlException(
                  this.getNodeInfo()
                     + ""
                     + StaticHelper.d("cV+FYXdBRLxSTxfb1wKyMwfyYCHWNQAvGRq+HozpcEi5tuU8TCz/cI+gjuF10XBNRm7mz1HbFcREkg==")
                     + ""
                     + ""
                     + StaticHelper.d("eAIwXMTzeWFz6gxhlMvJtV8ml2FQw5ngzX8KCtthl4w=")
                     + ""
                     + this.subTableNames[i]
                     + ""
                     + StaticHelper.d("oiV4BEfN8kKwnti5HgiBKmO/Al3qfjMgaatwoK8S")
                     + ""
               );
            }

            this.subTables[i] = refTable;
         }
      }

      StringParser sameSeedAsParser = (StringParser)this.getNodeParser(Node_PARSER_sameSeedAs);
      if (this.sameSeedAsTableName != null && !this.sameSeedAsTableName.isEmpty()) {
         this.setSameSeedAsTable(this.getParent().getTable(this.sameSeedAsTableName));
         if (this.sameSeedAsTable == null) {
            this.error(
               sameSeedAsParser.getLastNode(),
               ""
                  + StaticHelper.d("BLhf/Jfujlt4FBbC4e/I5g==")
                  + ""
                  + sameSeedAsParser.getText()
                  + ""
                  + StaticHelper.d("yRcSKr/7Epky/GozZE3lZuqHjfW89Wa/gg==")
                  + ""
            );
         }

         if (this.sameSeedAsTable == this) {
            this.error(
               sameSeedAsParser.getLastNode(),
               ""
                  + StaticHelper.d("xnWVmqMNUDzn8+u+ZRY=")
                  + ""
                  + XMLUtil.getXmlNodePath(sameSeedAsParser.getLastNode())
                  + ""
                  + StaticHelper.d("/Kyj9Vey32WWcCv0IgG84W8+r91WkovZ/WakhOWzDOx1pSikHwVJ")
                  + ""
                  + this.getNodeInfo()
                  + ""
                  + StaticHelper.d("0c4EA8dvRWzcfM3Nxz0oJraegGM=")
                  + ""
                  + this.sameSeedAsTable.getName()
                  + ""
                  + StaticHelper.d("fVtg7Us/H714+G9TgS+5V+ULbMtwnPsg")
                  + ""
                  + this.sameSeedAsTableName
                  + ""
                  + StaticHelper.d("eTyEmY8EvN/fDA==")
                  + ""
            );
         }
      }

      super.initStage3_Referenzes();
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   public Table.Type getTableType() {
      return this.tableType;
   }

   public int getFieldID(Field field) {
      return this.fieldIDs.get(field.getName());
   }

   public int getFieldID(String field) {
      return this.fieldIDs.get(field);
   }

   public long getFieldSeed(String nameOfField) {
      return this.getFieldRNGSeed(this.fieldIDs.get(nameOfField));
   }

   public long getFieldSeed(Field field) {
      return this.getFieldRNGSeed(this.fieldIDs.get(field.getName()));
   }

   public long getFieldRNGSeed(int fieldNo) {
      if (this.seed == null) {
         this.seed = this.getParent().getTableSeed(this.getTableID());
      }

      this.getRNG().setSeed(this.seed);
      return this.getRNG().nextLong(fieldNo + 1);
   }

   public Field getField(String name) {
      Integer i = this.fieldIDs.get(name);
      return i == null ? null : this.fields[i];
   }

   public Field getField(int id) {
      return this.fields[id];
   }

   public Field[] getFields() {
      return this.fields;
   }

   public void setTableID(int tableID) {
      this.tableID = tableID;
   }

   public int getTableID() {
      return this.tableID;
   }

   public boolean isIncrementalUpdate() {
      return this.tableType == Table.Type.Update || this.tableType == Table.Type.CompositeUpdate;
   }

   public double getNewPercentage() {
      return this.newPercentage;
   }

   public void setNewPercentage(double newPercentage) {
      this.newPercentage = newPercentage;
   }

   public double getChangedPercentage() {
      return this.changedPercentage;
   }

   public void setChangedPercentage(double changedPercentage) {
      this.changedPercentage = changedPercentage;
   }

   public double getDeletePercentage() {
      return this.deletePercentage;
   }

   public void setDeletePercentage(double deletePercentage) {
      this.deletePercentage = deletePercentage;
   }

   public long getMinNewRowsPerUpdate() {
      return this.minNewRowsPerUpdate;
   }

   public void setMinNewRowsPerUpdate(long minNewIDsPerUpdate) {
      this.minNewRowsPerUpdate = minNewIDsPerUpdate;
   }

   public void setUpdateFirstID(int updateFirstID) {
      this.updateFirstID = updateFirstID;
   }

   public int getUpdateFirstID() {
      return this.updateFirstID;
   }

   public int getUpdateLastID() {
      return this.updateLastID;
   }

   public void setUpdateLastID(int updates) {
      this.updateLastID = updates;
   }

   public void setStatic(boolean Static) {
      this.isStatic = Static;
   }

   public boolean isStatic() {
      return this.isStatic;
   }

   public void setExcluded(boolean isExcluded) {
      this.isExcluded = isExcluded;
   }

   public Scheduler getScheduler() {
      return this.getParent().getTableScheduler(this.getTableID());
   }

   public Output getOutput() {
      return this.getParent().getTableOutput(this.getTableID());
   }

   public boolean isExcluded() {
      return this.isExcluded;
   }

   public Table getSubTable(String name) {
      for (Table t : this.subTables) {
         if (t.getName().equals(name)) {
            return t;
         }
      }

      return null;
   }

   public Table getSubTable(int id) {
      return this.subTables[id];
   }

   public Table[] getSubTables() {
      return this.subTables;
   }

   public UpdateBlackBox getUpdateBlackBox() {
      return this.updateBlackBox;
   }

   private void initFields(ArrayList<Field> tmp_fields) throws XmlException {
      this.fields = tmp_fields.toArray(new Field[tmp_fields.size()]);

      for (int j = 0; j < this.fields.length; j++) {
         this.fields[j].setFieldID(j);
         this.fieldIDs.put(this.fields[j].getName(), j);

         try {
            this.addChild(this.fields[j]);
         } catch (InvalidElementException var4) {
            throw new XmlException(var4);
         }
      }
   }

   @Override
   public Long getSeed() {
      if (this.seed == null) {
         if (this.getParent() != null) {
            this.seed = this.getParent().getSeedingStrategy().getTableSeed(this.tableID);
         } else {
            this.seed = (long)this.tableID;
         }

         return this.seed;
      } else {
         return this.seed;
      }
   }

   public void setSameSeedAsTable(Table sameSeedAsTable) {
      this.sameSeedAsTable = sameSeedAsTable;
   }

   public Table getSameSeedAsTable() {
      return this.sameSeedAsTable;
   }

   @Override
   protected void initStage0_configParsers_() throws ConfigurationException {
      this.addNodeParser(new LongParser(0L, Long.MAX_VALUE, true, true, NODE_PARSER_size, NODE_PARSER_size_desc, this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            Table.this.setSize(theParsedValue);
         }
      });
      this.getNodeParser(NODE_PARSER_rng).setRequired(false).setUsed(true);
      this.getNodeParser(NODE_PARSER_seed).setRequired(false).setUsed(true);
      this.addAttrParser(new Table.TypeAttrParser(false, true, this));
      this.addNodeParser(new Table.FieldNodeParser(true, true, this));
      this.addNodeParser(new Table.TablesNodeParser(false, true, this));
      this.addNodeParser(new LongParser(0L, 2147483647L, false, true, NODE_PARSER_updateLastID, NODE_PARSER_updateLastID_desc, this) {
         @Override
         public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
            Table.this.updateLastID = (int)value;
         }
      });
      this.addNodeParser(new LongParser(0L, 2147483647L, false, true, NODE_PARSER_updateFirstID, NODE_PARSER_updateFirstID_desc, this) {
         @Override
         public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
            Table.this.updateFirstID = (int)value;
         }
      });
      this.addNodeParser(new DoubleParser(0.0, 100.0, false, true, NODE_PARSER_newPercentage, NODE_PARSER_newPercentage_desc, this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Table.this.newPercentage = value;
         }
      });
      this.addNodeParser(new DoubleParser(0.0, 100.0, false, true, NODE_PARSER_changedPercentage, NODE_PARSER_changedPercentage_desc, this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Table.this.changedPercentage = value;
         }
      });
      this.addNodeParser(new DoubleParser(0.0, 100.0, false, true, NODE_PARSER_deletePercentage, NODE_PARSER_deletePercentage_desc, this) {
         @Override
         public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
            Table.this.deletePercentage = value;
         }
      });
      this.addNodeParser(new LongParser(0L, Long.MAX_VALUE, false, true, NODE_PARSER_minUpdateSize, NODE_PARSER_minUpdateSize_desc, this) {
         @Override
         public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
            Table.this.minNewRowsPerUpdate = value;
         }
      });
      this.addNodeParser(new Table.UpdateBBParser(false, true, this));
      this.addNodeParser(new StringParser(false, true, Node_PARSER_sameSeedAs, Node_PARSER_sameSeedAs_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            Table.this.sameSeedAsTableName = value;
         }
      });
      this.addAttrParser(new Table.StaticNodeParser(false, true, this), CONFIG_FILE_GENERATION);
      this.addAttrParser(new StringParser(true, true, Element.ATTRIBUTE_PARSER_Name, ATTRIBUATE_PARSER_Name_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
         }
      }, Project.CONFIG_FILE_GENERATION);
      this.addNodeParser(new OutputNodeParser<>(false, true, "output", Project.NODE_PARSER_output_desc, this), Project.CONFIG_FILE_GENERATION);
      this.addNodeParser(
         new SchedulerNodeParser(false, true, "scheduler", Project.NODE_PARSER_scheduler_desc, this.getParent()), Project.CONFIG_FILE_GENERATION
      );
      this.addAttrParser(
         new BooleanParser(
            false,
            true,
            NODE_PARSER_exclude,
            ""
               + StaticHelper.d(
                  "AWyLBYPsHZfVD2QY9evwaRKjlKOmvk7aqlvErqjuOWGoczSMU1cer9JUoSamXcwIPsqeEAWpZ5fjH6UtX+fu9DqzFyixmdZOHJ+45L4ENufQcYV7J4T4QxPgDtCbC8M4vLRVph6G8/KWuA=="
               )
               + "",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               Table.this.isExcluded = value;
            }
         },
         CONFIG_FILE_GENERATION
      );
   }

   public void setFields(Field[] fields) {
      this.fields = fields;
   }

   public long getSize() {
      return this.size;
   }

   public void setSize(long size) {
      this.size = size;
   }

   private class ExcludeNodeParser_ extends AbstractParser<Element> {
      public ExcludeNodeParser_(boolean required, boolean used, Element parent) throws ConfigurationException {
         super(
            required,
            used,
            Table.NODE_PARSER_exclude,
            parent,
            ""
               + StaticHelper.d(
                  "U4yFwGcHq5s/UIm3hdqmO2oCt9TcyK66BQPPexEAZj75gie2NxDW3Fycr50UlvhoXn8HdpoNd6pCXMUb1t3Ul+Xn8TlThcX+MlvGB8xe7aWHo8fryDt22jqEhDM+Bqzm+sTuAmcrHNNhHA=="
               )
               + ""
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String nodeText = null;
         if (node != null && (nodeText = node.getTextContent()) != null && !nodeText.isEmpty()) {
            Table.this.isExcluded = Boolean.parseBoolean(nodeText);
         } else if (this.isRequired()) {
            this.error(node, "" + StaticHelper.d("JYwYWFn8m3SubvHQfg3v+ZOy+SaHvLxuc/E=") + "");
         }
      }

      @Override
      public String[] getAllowedValues() {
         return new String[]{Boolean.toString(true), Boolean.toString(false)};
      }
   }

   private class FieldNodeParser extends AbstractParser<Table> {
      ArrayList<Field> tmp_fields;

      public FieldNodeParser(boolean required, boolean used, Table parent) throws ConfigurationException {
         super(
            required ? 1 : 0,
            Integer.MAX_VALUE,
            used,
            Field.Node_PARSER_field,
            parent,
            "" + StaticHelper.d("+cbQO70fO1xg+vY89cbsIxc34aSamZ7KKGKJSHwqP3LBq0UwsFNFHqQ=") + "",
            Field.class
         );
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         if (this.tmp_fields == null) {
            this.tmp_fields = new ArrayList<>();
         }

         Field f = new Field(this.getParserParent());
         f.initStage1_parseConfig(node);
         this.tmp_fields.add(f);
         Table.log.trace("" + StaticHelper.d("H7JVE+X5gj1H1iBqpxqkTrK0ugh7NPo=") + "" + f.getName());
      }

      @Override
      public void retrieveParsedValues() throws XmlException, ConfigurationException {
         Table.this.initFields(this.tmp_fields);
         this.tmp_fields = null;
      }
   }

   private class FieldsNodeParser extends AbstractParser<Table> {
      public FieldsNodeParser(boolean required, boolean used, Table parent) throws ConfigurationException {
         super(
            required, used, Table.NODE_PARSER_fields, parent, "" + StaticHelper.d("jm4hGJ05fKwKWNnYcgNjFXKabSQ2lxfGPKK9xVSArOICEPDQ4dNCbek=") + "", Field.class
         );
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         if (!node.hasChildNodes()) {
            this.error(
               node,
               ""
                  + StaticHelper.d("EB68tblNLD9DeUBlySs1poyOL237+GC5PU2UK6++MQlON0NRTgBU5oogu+KdTRhJRhBOrO9bTRbaxUVvZ+3OC3ufpA==")
                  + ""
                  + Table.NODE_PARSER_fields
                  + ""
                  + StaticHelper.d("dUTviMA2ZLd8Gziozpw=")
                  + ""
            );
         } else {
            NodeList nodes = node.getChildNodes();
            ArrayList<Field> tmp_fields = new ArrayList<>();
            Node tmpNode = null;

            for (int j = 0; j < nodes.getLength(); j++) {
               tmpNode = nodes.item(j);
               if (tmpNode.getNodeType() == 1 && tmpNode.getNodeName().equalsIgnoreCase(Field.Node_PARSER_field)) {
                  Field f = new Field(this.getParserParent());
                  f.initStage1_parseConfig(tmpNode);
                  tmp_fields.add(f);
                  Table.log.trace("" + StaticHelper.d("6U7Yn7g0nIFnvyhPAJ61tq5ZmvaQmqU=") + "" + f.getName());
               }
            }

            Table.this.initFields(tmp_fields);
         }
      }
   }

   private class StaticNodeParser extends AbstractParser<Element> {
      public StaticNodeParser(boolean required, boolean used, Element parent) throws ConfigurationException {
         super(
            required,
            used,
            Table.NODE_PARSER_static,
            parent,
            ""
               + StaticHelper.d(
                  "kbXYkNOcRAyZZK9mvh0u6O1PgUIeJZRv714sgzIbfnEenZ0C4ZJi1KEp1Xqnb7C1Axo/yj5yyXkDpZYv2+XyGbAfSqLcyK2lRMr9zXxTx4gilhuDf59V+NhvRK+01QkyGQgCogasZrteNl7AmDfqpMI="
               )
               + ""
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String nodeText = null;
         if (node != null && (nodeText = node.getTextContent()) != null && !nodeText.isEmpty()) {
            Table.this.isStatic = Boolean.parseBoolean(nodeText);
            Table.log
               .debug(
                  ""
                     + StaticHelper.d("bNt7dkWSZu9bsbapzlw=")
                     + ""
                     + Table.this.getNodeInfo()
                     + ""
                     + StaticHelper.d("gRTa/kg0tfqpu3nmlEhQH0CFm+MQhHmwXCU68bN+SuSeZls=")
                     + ""
                     + Table.this.isStatic
               );
         } else if (this.isRequired()) {
            this.error(node, "" + StaticHelper.d("tUGnCwtXILliWhGHqBsP+CuRyN73wSYJRmJm") + "");
         }
      }

      @Override
      public String[] getAllowedValues() {
         return new String[]{Boolean.toString(true), Boolean.toString(false)};
      }
   }

   private class TablesNodeParser extends AbstractParser<Table> {
      private ArrayList<String> tmp_tables;

      public TablesNodeParser(boolean required, boolean used, Table parent) throws ConfigurationException {
         super(
            required,
            used,
            Table.NODE_PARSER_subTable,
            parent,
            "" + StaticHelper.d("gUBfl0wPT2VY5aOYhFFaq+wlc1Rlh3852UDMoo6MGmvxmFqc6ber5v2R13okSGJ//l7MzA==") + ""
         );
         this.addSubAttrParser(
            new AbstractParser<Table>(
               true, true, "" + StaticHelper.d("e+8mYJ3hx0sCb7bz") + "", parent, "" + StaticHelper.d("bcUfCj/7wOCQ8jdOSk9qS1YGN+kKbUOqJpPorgoO") + ""
            ) {
               @Override
               protected void parse(Node node) throws XmlException, ConfigurationException {
                  if (Table.this.tableType != Table.Type.Composite && Table.this.tableType != Table.Type.CompositeUpdate) {
                     this.error(
                        node,
                        ""
                           + StaticHelper.d("1T0pxbURtjWtB8DPS0Kg")
                           + ""
                           + this.getParserParent().getName()
                           + ""
                           + StaticHelper.d("Qm2mid3kKk9GoX9QpNVAHdpnaYw=")
                           + ""
                           + Table.ATTRIBUTE_PARSER_type
                           + ""
                           + StaticHelper.d("0ldwJNKYP0sq8w==")
                           + ""
                           + Table.NODE_PARSER_table
                           + ""
                           + StaticHelper.d("eqfIqejUGR+i")
                           + ""
                           + Table.ATTRIBUTE_PARSER_type
                           + ""
                           + StaticHelper.d("YcZLOCCZBfQ9oA==")
                           + ""
                           + Table.Type.Composite
                           + ""
                           + StaticHelper.d("rWJB8X/8srO9P8Xnpnw4TpVMRrgGSYzqb20ByqLKdy57Nz0mG6v1dTk8kkCD3J6oCDCwlgSj5HK2p9gQnDRblHE=")
                           + ""
                           + this.getName()
                           + ""
                           + StaticHelper.d("MyCJYufJUekMczwkW4I=")
                           + ""
                     );
                  }

                  if (!node.hasChildNodes()) {
                     this.error(
                        node,
                        ""
                           + StaticHelper.d("wqxMrc/0FEBl5DXJ+0b+WBAktRKQRDgwVzoJlWR/NF1w6GcrTXjtRk+GTcV8OeAhjnvwysn9A/MIOKaPog2NH8E=")
                           + ""
                           + Table.NODE_PARSER_table
                           + ""
                           + StaticHelper.d("5kYhiMR0/uA+PDb+uT9gbQ==")
                           + ""
                     );
                  } else {
                     if (TablesNodeParser.this.tmp_tables == null) {
                        TablesNodeParser.this.tmp_tables = new ArrayList<>();
                     }

                     String tableName = node.getTextContent();
                     TablesNodeParser.this.tmp_tables.add(tableName);
                  }
               }
            }
         );
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
      }

      @Override
      public void retrieveParsedValues() throws XmlException, ConfigurationException {
         if (this.tmp_tables != null && this.tmp_tables.size() > 0) {
            Table.this.subTableNames = this.tmp_tables.toArray(new String[1]);
         }
      }
   }

   public static enum Type {
      Standard("" + StaticHelper.d("f7ASTCIrVjL3rjSwzB9mLg==") + ""),
      Composite("" + StaticHelper.d("UAo6sQuw6KKbBTHrp5KwrOY=") + ""),
      Update("" + StaticHelper.d("vOLXKoTAlglfS43JNEk=") + ""),
      CompositeUpdate("" + StaticHelper.d("GoKwEtrkm88uzrJvfpGy6DUZjvE40cU=") + "");

      private final String type;

      private Type(String type) {
         this.type = type;
      }

      public String getType() {
         return this.type;
      }

      @Override
      public String toString() {
         return this.type;
      }

      public static String availableTypesAsString() {
         StringBuilder availableTypes = new StringBuilder();

         for (Table.Type t : values()) {
            availableTypes.append(t.toString()).append("" + StaticHelper.d("c/9D0o3zVVNlgA==") + "");
         }

         return availableTypes.toString();
      }

      public static String[] availableTypesAsArray() {
         Table.Type[] vals = values();
         String[] result = new String[vals.length];

         for (int i = 0; i < result.length; i++) {
            result[i] = vals[i].toString();
         }

         return result;
      }

      public static Table.Type getDefault() {
         return Standard;
      }

      public static Table.Type getType(String type) {
         for (Table.Type t : values()) {
            if (t.toString().equalsIgnoreCase(type)) {
               return t;
            }
         }

         return Standard;
      }
   }

   class TypeAttrParser extends AbstractParser<Table> {
      public TypeAttrParser(boolean isRequired, boolean isUsed, Table parent) throws ConfigurationException {
         super(
            isRequired,
            isUsed,
            Table.ATTRIBUTE_PARSER_type,
            parent,
            "" + StaticHelper.d("cmHXdez+kJjGbaTx6fzYr5qgOkuNFfrijvlWLhE7ei3GuRRDLBZc") + "" + Table.Type.availableTypesAsString()
         );
      }

      @Override
      public void parse(Node attr) throws XmlException, ConfigurationException {
         String text = attr.getTextContent();
         if (text != null && !text.isEmpty()) {
            Table.this.tableType = Table.Type.getType(text);
            boolean enableUpdateSystem = Table.this.tableType == Table.Type.Update || Table.this.tableType == Table.Type.CompositeUpdate;
            this.changeUpdateSystem(enableUpdateSystem);
            if (Table.this.tableType == Table.Type.Composite || Table.this.tableType == Table.Type.CompositeUpdate) {
               this.enableCompositeSystem(attr);
            }
         } else if (this.isRequired()) {
            this.error(
               attr,
               ""
                  + StaticHelper.d("9YZgS1NhgsaHR1WLT5PiIBDDkwKbHoJO1w==")
                  + ""
                  + this.getName()
                  + ""
                  + StaticHelper.d("rm7YtKhBz00wjPHfHHD/FhSs6Z7+R3DVrjpLd4dq")
                  + ""
            );
         }
      }

      @Override
      public String[] getAllowedValues() {
         return Table.Type.availableTypesAsArray();
      }

      public void enableCompositeSystem(Node attr) throws ConfigurationException, XmlException {
         Table.this.getNodeParser(Table.NODE_PARSER_subTable).setRequired(true);
         Table.this.getNodeParser(Field.Node_PARSER_field).setUsed(false).setRequired(false);
         Field fake = new Field(this.getParserParent());
         ArrayList<Field> fakeFields = new ArrayList<>(1);
         fakeFields.add(fake);
         fake.setName("FAKEFIELD");
         Table.this.initFields(fakeFields);
      }

      private void changeUpdateSystem(boolean enabled) {
         Table.this.getNodeParser(Table.NODE_PARSER_deletePercentage).setUsed(enabled).setRequired(enabled);
         Table.this.getNodeParser(Table.NODE_PARSER_changedPercentage).setUsed(enabled).setRequired(enabled);
         Table.this.getNodeParser(Table.NODE_PARSER_newPercentage).setUsed(enabled).setRequired(enabled);
         Table.this.getNodeParser(Table.NODE_PARSER_minUpdateSize).setUsed(enabled).setRequired(enabled);
         Table.this.getNodeParser(Table.NODE_PARSER_updateFirstID).setUsed(enabled).setRequired(false);
         Table.this.getNodeParser(Table.NODE_PARSER_updateLastID).setUsed(enabled).setRequired(enabled);
      }
   }

   private class UpdateBBParser extends AbstractParser<Table> {
      public UpdateBBParser(boolean isRequired, boolean isUsed, Table parent) throws ConfigurationException {
         super(
            isRequired,
            isUsed,
            Table.NODE_PARSER_updateBB,
            parent,
            "" + StaticHelper.d("g1Ls/DIchcMSov/efq24Fab6apAAjCCaJHJ3X5rDmeOZTQyVKa5RmofYU2R/Y0snXw==") + "",
            UpdateBlackBox.class
         );
      }

      @Override
      protected void parse(Node node) throws XmlException, ConfigurationException {
         Table.this.updateBlackBox = ElementFactory.instance().getElementInstance(node, UpdateBlackBox.class, this.getParserParent());
      }

      @Override
      public String[] getAllowedValues() {
         List<Class> list = Controller.getInstance().getPlugins(this.getChildType());
         String[] values = new String[list.size()];
         int i = 0;

         for (Class<?> clazz : list) {
            values[i++] = clazz.getName();
         }

         return values;
      }
   }
}
