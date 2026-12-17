package pdgf.output;

import java.io.IOException;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import javassist.CannotCompileException;
import javassist.NotFoundException;
import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.LongParser;
import pdgf.output.template.ChangedEventTemplate;
import pdgf.output.template.CounterStatisticsTemplate;
import pdgf.output.template.FormaterStatisticsTemplate;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.fileWriter.OutputFileWriter;

public class StatisticsOutput extends FileOutputSkeleton {
   public static final String NODE_PARSER_delimiter = "delimiter";
   private static final String NODE_PARSER_delimiterAtLineEnd = "delimiterAtLineEnd";
   public static final String NODE_PARSER_size = "size";
   public static final String NODE_PARSER_size_desc = "number of thread safe counter to allocate";
   public static final String NODE_PARSER_CounterTemplateParser = "counterTemplate";
   public static final String NODE_PARSER_FormaterTemplateParser = "formaterTemplate";
   public static final String NODE_PARSER_tableChangedEventTemplateParser = "tableChangedEventTemplate";
   private static final String counterMethodSignature = "public void updateStatistics(long row, "
      + Project.class.getName()
      + " project, "
      + RowDataDTO.class.getName()
      + " rdto,  "
      + AtomicLong.class.getName()
      + "[] counter , "
      + ConcurrentHashMap.class.getName()
      + " keyValueStore) {\n"
      + FieldValueDTO.class.getName()
      + "[] field = rdto.fieldValues;\n";
   private static final String counterMethodTail = "}";
   private static final Class counterTemplateSuperclass = null;
   private static final Class[] counterTemplateInterfaces = new Class[]{CounterStatisticsTemplate.class};
   private CounterStatisticsTemplate counterTemplate = null;
   private String counterMethodSourceCode;
   private static final String formaterMethodSignature = "public java.lang.StringBuilder format(int tableID, int updateID, "
      + Project.class.getName()
      + " project, "
      + AtomicLong.class.getName()
      + " [] counter, "
      + ConcurrentHashMap.class.getName()
      + " keyValueStore, "
      + StatisticsOutput.class.getName()
      + " output, char delimiter){ StringBuilder buf = new StringBuilder(); ";
   private static final String formaterMethodTail = " return buf;}";
   private static final Class formaterTemplateSuperclass = null;
   private static final Class[] formaterTemplateInterfaces = new Class[]{FormaterStatisticsTemplate.class};
   private FormaterStatisticsTemplate formaterTemplate = null;
   private String formaterMethodSourceCode;
   private static final String changedEventMethodSignature = "public void changedEvent(int tableID, int updateID, "
      + Table.class.getName()
      + " table,"
      + Project.class.getName()
      + " project, "
      + AtomicLong.class.getName()
      + " [] counter, "
      + ConcurrentHashMap.class.getName()
      + " keyValueStore, "
      + StatisticsOutput.class.getName()
      + " output){ ";
   private static final String changedEventMethodTail = "}";
   private static final Class changedEventTemplateSuperclass = null;
   private static final Class[] changedEventemplateInterfaces = new Class[]{ChangedEventTemplate.class};
   private ChangedEventTemplate changedEventTemplate = null;
   private String changedEventMethodSourceCode;
   private CompileableTemplateFactory templateFactory = CompileableTemplateFactory.instance();
   private ConcurrentHashMap<Object, Object> keyValueStore = new ConcurrentHashMap<>();
   private AtomicLong[] counter;
   private int size;

   public StatisticsOutput() throws ConfigurationException {
      super("TODO");
   }

   @Override
   public void open() throws ConfigurationException, IOException {
      super.open();
   }

   @Override
   protected void initialize_(int workerCount) throws ConfigurationException, XmlException {
      this.counter = new AtomicLong[(int)this.getSize()];

      for (int i = 0; i < this.counter.length; i++) {
         this.counter[i] = new AtomicLong();
      }

      this.bufsize = 1;
   }

   public long getSize() {
      return this.size;
   }

   public void setSize(int value) {
      this.size = value;
   }

   @Override
   public void append(RowDataDTO r, long sortingID, int threadID) throws IOException {
      try {
         this.counterTemplate.updateStatistics(r.row, this.getProject(), r, this.counter, this.keyValueStore);
      } catch (Exception var6) {
         this.assembleWriteException(var6);
      }
   }

   private void assembleWriteException(Exception e) throws IOException {
      Node node = this.getNodeParser("counterTemplate").getLastNode();
      StringBuilder sb = new StringBuilder();
      sb.append("\nError description: ");
      sb.append(e.getMessage());
      sb.append("\n\nLocation:\n============================\n");
      if (node != null) {
         sb.append(XMLUtil.getXmlNodePath(node));
      } else {
         sb.append(this.getNodeInfo());
      }

      sb.append("\n\nDebug information (source code of causing template):\n========================================================\n");
      sb.append(this.counterMethodSourceCode);
      sb.append("\nStacktrace:\n============================");
      throw new IOException(sb.toString(), e);
   }

   @Override
   protected void assembleLine(RowDataDTO r, AppendableCache encodingCharLineCache, int threadID) throws IOException {
      throw new IOException("This method must not be used");
   }

   @Override
   protected void tableChanged_(int newTableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
      if (this.changedEventTemplate != null && fileChanged) {
         Table table = this.getProject().getTable(newTableID);
         this.changedEventTemplate.changedEvent(newTableID, newTableUpdateID, table, this.getProject(), this.counter, this.keyValueStore, this);
      }
   }

   @Override
   public String getFooter(OutputFileWriter writer) {
      if (Constants.BENCHMARK_OUTPUT_IO_DISABLED) {
         return "";
      } else if (this.formaterTemplate == null) {
         return this.getDefaultFormatedStatistics().append(super.getFooter(writer)).toString();
      } else {
         try {
            return this.formaterTemplate
               .format(
                  (Integer)writer.getProperty("TableID"),
                  (Integer)writer.getProperty("UpdateID"),
                  this.getProject(),
                  this.counter,
                  this.keyValueStore,
                  this,
                  this.delimiter
               )
               .append(super.getFooter(writer))
               .toString();
         } catch (Exception var3) {
            log.error(var3);
            var3.printStackTrace();
            return null;
         }
      }
   }

   @Override
   public char getDelimiter() {
      return this.delimiter;
   }

   private StringBuilder getDefaultFormatedStatistics() {
      StringBuilder buf = new StringBuilder();
      int pos = 0;

      while (true) {
         buf.append(this.counter[pos++]);
         if (pos == this.counter.length) {
            return buf.append('\n');
         }

         buf.append(this.delimiter);
      }
   }

   private CounterStatisticsTemplate getCompiledCounterTemplate() throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException {
      String[] sourcesForMethods = new String[]{this.counterMethodSourceCode};
      return (CounterStatisticsTemplate)this.templateFactory
         .getTemplateClass(this.getNodeInfo() + "_counter", sourcesForMethods, counterTemplateSuperclass, counterTemplateInterfaces);
   }

   private FormaterStatisticsTemplate getCompiledFormaterTemplate() throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException {
      String[] sourcesForMethods = new String[]{this.formaterMethodSourceCode};
      return (FormaterStatisticsTemplate)this.templateFactory
         .getTemplateClass(this.getNodeInfo() + "_formater", sourcesForMethods, formaterTemplateSuperclass, formaterTemplateInterfaces);
   }

   private ChangedEventTemplate getCompiledChangedEventTemplate() throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException {
      String[] sourcesForMethods = new String[]{this.changedEventMethodSourceCode};
      return (ChangedEventTemplate)this.templateFactory
         .getTemplateClass(this.getNodeInfo() + "_changed", sourcesForMethods, changedEventTemplateSuperclass, changedEventemplateInterfaces);
   }

   @Override
   protected void configParsers_() throws ConfigurationException {
      this.addNodeParser(new StatisticsOutput.CounterTemplateParser(true, true, this));
      this.addNodeParser(new StatisticsOutput.FormaterTemplateParser(false, true, this));
      this.addNodeParser(new StatisticsOutput.ChangedEventTemplateParser(false, true, this));
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "size", "number of thread safe counter to allocate", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            StatisticsOutput.this.size = (int)theParsedValue;
         }
      });
   }

   private class ChangedEventTemplateParser extends AbstractParser<Element> {
      public ChangedEventTemplateParser(boolean isRequired, boolean isUsed, Element output) throws ConfigurationException {
         super(isRequired, isUsed, "tableChangedEventTemplate", output, "Template for tableChange() event.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         StringBuilder sb = new StringBuilder(StatisticsOutput.changedEventMethodSignature);

         try {
            sb.append(StaticHelper.stripAllDollarWrapers(text, " project.getXMLProperty((\"", "\")) "));
            sb.append("}");
            StatisticsOutput.this.changedEventMethodSourceCode = sb.toString();
            StatisticsOutput.this.changedEventTemplate = StatisticsOutput.this.getCompiledChangedEventTemplate();
         } catch (Exception var5) {
            this.error(
               node,
               " The template contains errors: "
                  + var5.getClass().getName()
                  + ": "
                  + var5.getMessage()
                  + " generated source code:\n"
                  + StatisticsOutput.this.changedEventMethodSourceCode,
               var5
            );
         }
      }
   }

   private class CounterTemplateParser extends AbstractParser<Element> {
      public CounterTemplateParser(boolean isRequired, boolean isUsed, Element output) throws ConfigurationException {
         super(isRequired, isUsed, "counterTemplate", output, "Template for gathering statistics.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         StringBuilder sb = new StringBuilder(StatisticsOutput.counterMethodSignature);

         try {
            sb.append(StaticHelper.stripAllDollarWrapers(text, " project.getXMLProperty((\"", "\")) "));
            sb.append("}");
            StatisticsOutput.this.counterMethodSourceCode = sb.toString();
            StatisticsOutput.this.counterTemplate = StatisticsOutput.this.getCompiledCounterTemplate();
         } catch (Exception var5) {
            this.error(
               node,
               " The template contains errors: "
                  + var5.getClass().getName()
                  + ": "
                  + var5.getMessage()
                  + " generated source code:\n"
                  + StatisticsOutput.this.counterMethodSourceCode,
               var5
            );
         }
      }
   }

   private static class CounterTemplateTester implements CounterStatisticsTemplate {
      @Override
      public void updateStatistics(long row, Project project, RowDataDTO rdto, AtomicLong[] counter, ConcurrentHashMap<Object, Object> keyValueStore) {
         int fin_fin_tid = project.getTableID("FINWIRE_FIN");
         if (rdto.getUpdate().getTableID() == fin_fin_tid) {
            System.out.println("Found FIN entry");
            double Revenue = Double.parseDouble(rdto.getFieldValue("Revenue").toString());
            double Earnings = Double.parseDouble(rdto.getFieldValue("Earnings").toString());
            double EPS = Double.parseDouble(rdto.getFieldValue("EPS").toString());
            double DilutedEPS = Double.parseDouble(rdto.getFieldValue("DilutedEPS").toString());
            double Margin = Double.parseDouble(rdto.getFieldValue("Margin").toString());
            double ShOut = Double.parseDouble(rdto.getFieldValue("ShOut").toString());
            double DilutedShOut = Double.parseDouble(rdto.getFieldValue("DilutedShOut").toString());
            double FI_BASIC_EPS = Earnings / ShOut;
            double FI_DILUT_EPS = Earnings / DilutedShOut;
            double FI_MARGIN = Earnings / Revenue;
            RoundingMode mode = RoundingMode.HALF_UP;
            double FI_BASIC_EPS_rounded = NumberUtils.roundDoubleFast(FI_BASIC_EPS, 2, mode);
            double FI_DILUT_EPS_rounded = NumberUtils.roundDoubleFast(FI_DILUT_EPS, 2, mode);
            double FI_MARGIN_rounded = NumberUtils.roundDoubleFast(FI_MARGIN, 2, mode);
            boolean checkUnrounded = false;
            if (checkUnrounded && EPS != FI_BASIC_EPS) {
               System.out
                  .printf(
                     "%d UNROUNDED MISSMATCH diff: %f ; EPS=Earnings/ShOut!=FI_BASIC_EPS %f = %f / %f !=%f UPDATE: %d ROW: %d \n\t %s\n",
                     counter[0].incrementAndGet(),
                     EPS - FI_BASIC_EPS,
                     EPS,
                     Earnings,
                     ShOut,
                     FI_BASIC_EPS,
                     rdto.getUpdate().getUpdateID(),
                     row,
                     Arrays.toString((Object[])rdto.fieldValues)
                  );
               FieldValueDTO field = rdto.getFieldValue("EPS");
               Double d = ((Number)field.getPlainValue()).doubleValue();
               System.out.printf("\t Value: %s  Plain: %f Double.parse(value): %f \n", field.toString(), d, EPS);
            }

            if (EPS != FI_BASIC_EPS_rounded) {
               System.out
                  .printf(
                     "%d ROUNDED MISSMATCH diff: %f ; EPS=Earnings/ShOut!=FI_DILUT_EPS_rounded  %f = %f / %f !=%f UPDATE: %d ROW: %d \n\t %s\n",
                     counter[0].incrementAndGet(),
                     EPS - FI_BASIC_EPS_rounded,
                     EPS,
                     Earnings,
                     ShOut,
                     FI_DILUT_EPS_rounded,
                     rdto.getUpdate().getUpdateID(),
                     row,
                     Arrays.toString((Object[])rdto.fieldValues)
                  );
               FieldValueDTO field = rdto.getFieldValue("EPS");
               Double d = ((Number)field.getPlainValue()).doubleValue();
               System.out.printf("\t Value: %s  Plain: %f Double.parse(value): %f \n", field.toString(), d, EPS);
            }

            if (checkUnrounded && DilutedEPS != FI_DILUT_EPS) {
               System.out
                  .printf(
                     "%d UNROUNDED MISSMATCH diff: %f ; DilutedEPS=Earnings/DilutedShOut!=FI_DILUT_EPS %f = %f / %f !=%f UPDATE: %d ROW: %d \n\t %s\n",
                     counter[0].incrementAndGet(),
                     DilutedEPS - FI_DILUT_EPS,
                     DilutedEPS,
                     Earnings,
                     DilutedShOut,
                     FI_DILUT_EPS,
                     rdto.getUpdate().getUpdateID(),
                     row,
                     Arrays.toString((Object[])rdto.fieldValues)
                  );
               FieldValueDTO field = rdto.getFieldValue("DilutedEPS");
               Double d = ((Number)field.getPlainValue()).doubleValue();
               System.out.printf("\t Value: %s  Plain: %f Double.parse(value): %f \n", field.toString(), d, DilutedEPS);
            }

            if (DilutedEPS != FI_DILUT_EPS_rounded) {
               System.out
                  .printf(
                     "%d ROUNDED MISSMATCH diff: %f ; DilutedEPS=Earnings/DilutedShOut!=FI_DILUT_EPS_rounded  %f = %f / %f !=%f UPDATE: %d ROW: %d \n\t %s\n",
                     counter[0].incrementAndGet(),
                     DilutedEPS - FI_DILUT_EPS_rounded,
                     DilutedEPS,
                     Earnings,
                     DilutedShOut,
                     FI_DILUT_EPS_rounded,
                     rdto.getUpdate().getUpdateID(),
                     row,
                     Arrays.toString((Object[])rdto.fieldValues)
                  );
               FieldValueDTO field = rdto.getFieldValue("DilutedEPS");
               Double d = ((Number)field.getPlainValue()).doubleValue();
               System.out.printf("\t Value: %s  Plain: %f Double.parse(value): %f \n", field.toString(), d, DilutedEPS);
            }

            if (checkUnrounded && Margin != FI_MARGIN) {
               System.out
                  .printf(
                     "%d UNROUNDED MISSMATCH diff: %f ; Margin=Earnings/Revenue!=FI_MAGIN  %f = %f / %f !=%f UPDATE: %d ROW: %d \n\t %s\n",
                     counter[0].incrementAndGet(),
                     Margin - FI_MARGIN,
                     Margin,
                     Earnings,
                     Revenue,
                     FI_MARGIN,
                     rdto.getUpdate().getUpdateID(),
                     row,
                     Arrays.toString((Object[])rdto.fieldValues)
                  );
               FieldValueDTO field = rdto.getFieldValue("Margin");
               Double d = ((Number)field.getPlainValue()).doubleValue();
               System.out.printf("\t Value: %s  Plain: %f Double.parse(value): %f \n", field.toString(), d, Margin);
            }

            if (Margin != FI_MARGIN_rounded) {
               System.out
                  .printf(
                     "%d ROUNDED MISSMATCH diff: %f ; Margin=Earnings/Revenue!=FI_MARGIN  %f = %f / %f !=%f UPDATE: %d ROW: %d \n\t %s\n",
                     counter[0].incrementAndGet(),
                     Margin - FI_MARGIN_rounded,
                     Margin,
                     Earnings,
                     Revenue,
                     FI_MARGIN_rounded,
                     rdto.getUpdate().getUpdateID(),
                     row,
                     Arrays.toString((Object[])rdto.fieldValues)
                  );
               FieldValueDTO field = rdto.getFieldValue("Margin");
               Double d = ((Number)field.getPlainValue()).doubleValue();
               System.out.printf("\t Value: %s  Plain: %f Double.parse(value): %f \n", field.toString(), d, Margin);
            }
         }
      }
   }

   private class FormaterTemplateParser extends AbstractParser<Element> {
      public FormaterTemplateParser(boolean isRequired, boolean isUsed, Element output) throws ConfigurationException {
         super(isRequired, isUsed, "formaterTemplate", output, "Template for output statistics formating.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         StringBuilder sb = new StringBuilder(StatisticsOutput.formaterMethodSignature);

         try {
            sb.append(StaticHelper.stripAllDollarWrapers(text, " project.getXMLProperty((\"", "\")) "));
            sb.append(" return buf;}");
            StatisticsOutput.this.formaterMethodSourceCode = sb.toString();
            StatisticsOutput.this.formaterTemplate = StatisticsOutput.this.getCompiledFormaterTemplate();
         } catch (Exception var5) {
            this.error(
               node,
               " The template contains errors: "
                  + var5.getClass().getName()
                  + ": "
                  + var5.getMessage()
                  + " generated source code:\n"
                  + StatisticsOutput.this.formaterMethodSourceCode,
               var5
            );
         }
      }
   }
}
