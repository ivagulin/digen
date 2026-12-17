package pdgf.output;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import javassist.CannotCompileException;
import javassist.NotFoundException;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.Controller;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.output.template.StringTemplate;
import pdgf.output.template.StringTemplateSuperClass;
import pdgf.plugin.Output;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.EncodingCacheFactory;
import pdgf.util.caching.MemoryManager;
import pdgf.util.caching.fileWriter.OutputFileWriter;

public abstract class FileOutputSkeleton extends Output implements FileOutputIF {
   protected static final Logger log = Logger.getLogger(FileOutputSkeleton.class);
   public static final String NODE_PARSER_outputDir = "outputDir";
   public static final String NODE_PARSER_footer = "footer";
   public static final String NODE_PARSER_header = "header";
   public static final String NODE_PARSER_bufferSize = "bufferSize";
   public static final String NODE_PARSER_lineBufferScale = "lineBufferScale";
   public static final String NODE_PARSER_fileEnding = "fileEnding";
   public static final String NODE_PARSER_fileName = "outputFile";
   public static final String NODE_PARSER_fileNameTemplate = "fileTemplate";
   public static final String NODE_PARSER_encodeDirect = "encodeDirect";
   public static final String NODE_PARSER_compressionLevel = "compressionLevel";
   public static final String NODE_PARSER_charset = "charset";
   public static final String NODE_PARSER_sortById = "sortByRowID";
   public static final String NODE_PARSER_delimiter = "delimiter";
   public static final Map<String, String> digests = Collections.synchronizedMap(new TreeMap<>());
   protected ConcurrentHashMap<String, OutputFileWriter> fileWriters;
   protected OutputFileWriter currentFileWriter;
   protected boolean addDelimiter = true;
   public static final char DEFAULT_delimiter = ';';
   protected char delimiter = ';';
   protected byte[] encodedDelimiter;
   public static final String NEW_LINE = Constants.DEFAULT_LINESEPARATOR;
   public static final char FILE_ENDING_SEPERATOR = '.';
   protected Charset charset = Constants.DEFAULT_CHARSET;
   private static final boolean APPEND_TO_EXISTING_FILES = false;
   protected String fileEnding = ".txt";
   protected String outputDir = "";
   private StringTemplateSuperClass fileNameFormatTemplate = null;
   protected int bufsize = 262144;
   protected int lineBufScale___ = 1;
   protected int currentTableID;
   protected int currentTableUpdateID;
   private long currentFirstRowID;
   private boolean internalSortingEnabled = false;
   private boolean initialized = false;
   private boolean closed = true;
   protected Project project_;
   private AtomicLong byteCounter_IO_diabled;
   protected long bytesTotalSoFar;
   protected int workerCount;
   private boolean closeWriterAtTableChangedEvent = true;
   protected boolean hasChildOutput = false;
   protected Output childOutput;
   private static final String methodSignature = "public String getComposedString(pdgf.core.dbSchema.Table table, int tableID, int updateID,  Object[] var){\n\tString result =  ";
   private static final String methodTail = ";\n\treturn result;\n}";
   private Class stringTemplateSuperclass = StringTemplateSuperClass.class;
   private Class[] stringTemplateInterfaces = new Class[]{StringTemplate.class};
   private String fileNameTemplateMethodSourceCode = null;
   private String footerTemplateMethodSourceCode;
   private StringTemplateSuperClass footerFormatTemplate;
   private String headerTemplateMethodSourceCode;
   private StringTemplateSuperClass headerFormatTemplate;
   public static final String JStemplateVariableIdentifiyer = "";

   public FileOutputSkeleton(String description) throws ConfigurationException {
      super(description);
   }

   @Override
   public synchronized void initialize(int workerCount) throws ConfigurationException, XmlException {
      this.workerCount = workerCount;
      Project project = this.getProject();
      this.encodedDelimiter = String.valueOf(this.delimiter).getBytes(this.charset);
      if (this.fileNameTemplateMethodSourceCode != null && !this.fileNameTemplateMethodSourceCode.isEmpty()) {
         String def = this.getProject().getDefaultOutputPath();
         boolean defPathSpecified = def != null && !def.isEmpty() && !def.equals("\"\"");
         if (defPathSpecified && !Constants.OUTPUT_FILE_KEEP_OUTPUTDIR) {
            log.debug(
               "def path != null: '"
                  + def
                  + "' && !Constants.OUTPUT_FILE_KEEP_OUTPUTDIR:"
                  + Constants.OUTPUT_FILE_KEEP_OUTPUTDIR
                  + " => ignoring specified <ouputDir> nodes"
            );
            this.outputDir = "";
         }

         this.fileNameFormatTemplate.set(this, project, this.outputDir, this.fileEnding);
      }

      if (this.headerFormatTemplate != null) {
         this.headerFormatTemplate.set(this, project, this.outputDir, this.fileEnding);
      }

      if (this.footerFormatTemplate != null) {
         this.footerFormatTemplate.set(this, project, this.outputDir, this.fileEnding);
      }

      this.bytesTotalSoFar = 0L;
      this.byteCounter_IO_diabled = new AtomicLong(1L);
      this.currentFileWriter = null;
      this.fileWriters = new ConcurrentHashMap<>();

      try {
         this.initialize_(workerCount);
      } catch (IOException var5) {
         throw new ConfigurationException(var5);
      }

      this.initialized = true;
   }

   protected AppendableCache[] initThreadLineBuffers(int workerCount, int cacheSize, MemoryManager mm) {
      AppendableCache[] threadLineBuffers = new AppendableCache[workerCount];

      for (int i = 0; i < threadLineBuffers.length; i++) {
         threadLineBuffers[i] = EncodingCacheFactory.getAppendableCache(this.charset, mm);
      }

      return threadLineBuffers;
   }

   protected abstract void initialize_(int var1) throws ConfigurationException, XmlException, IOException;

   @Override
   public void append(RowDataDTO r, long sortingID, int threadID) throws IOException {
      assert !this.closed : this.getClass().getName() + " tried to write to closed Output";

      AppendableCache lineBuffer = this.currentFileWriter.getOutputBuilderCache(sortingID, threadID);
      this.assembleLine(r, lineBuffer, threadID);
   }

   protected abstract void assembleLine(RowDataDTO var1, AppendableCache var2, int var3) throws IOException;

   @Override
   public void flush(long sortingID, int threadID) throws IOException {
      if (this.currentFileWriter != null) {
         AppendableCache lineBuffer = this.currentFileWriter.getOutputBuilderCache(sortingID, threadID);
         if (Constants.BENCHMARK_OUTPUT_IO_DISABLED) {
            this.benchmarkByteCounter(lineBuffer);
         } else {
            this.currentFileWriter.notifyEntryFinished(threadID, sortingID);
         }
      }
   }

   protected void benchmarkByteCounter(AppendableCache buffer) {
      ByteBuffer b = buffer.flushToNewByteBuffer();
      buffer.clear();
      if (b != null) {
         this.byteCounter_IO_diabled.addAndGet(b.remaining());
      }
   }

   @Override
   public synchronized void open() throws ConfigurationException, IOException {
      if (!this.initialized) {
         throw new RuntimeException("Must initialize() before open()");
      } else {
         if (this.closed) {
            this.currentTableID = Integer.MIN_VALUE;
            this.currentTableUpdateID = Integer.MIN_VALUE;
            this.currentFirstRowID = -2147483648L;
            if (this.hasChildOutput) {
               this.childOutput.open();
            }
         }

         this.closed = false;
      }
   }

   @Override
   public synchronized void close() throws IOException {
      this.closed = true;
      if (this.fileWriters != null) {
         for (Entry<String, OutputFileWriter> e : this.fileWriters.entrySet()) {
            OutputFileWriter ofw = e.getValue();
            if (ofw != null) {
               ofw.flush();
               if (ofw.isOpen()) {
                  ofw.close(this.getFooter(ofw));
               }

               this.bytesTotalSoFar = this.bytesTotalSoFar + ofw.getWrittenBytes();
            }
         }

         this.fileWriters.clear();
      }

      if (this.hasChildOutput) {
         this.childOutput.close();
      }
   }

   @Override
   public boolean isClosed() {
      return this.closed;
   }

   public char getDelimiter() {
      return this.delimiter;
   }

   @Override
   public String getOutputDir() {
      return this.outputDir;
   }

   @Override
   public synchronized long getWritenBytes() {
      if (Constants.BENCHMARK_OUTPUT_IO_DISABLED) {
         return this.byteCounter_IO_diabled.get();
      } else {
         long bytes = 0L;

         for (Entry<String, OutputFileWriter> e : this.fileWriters.entrySet()) {
            bytes += e.getValue().getWrittenBytes();
         }

         return bytes + this.bytesTotalSoFar;
      }
   }

   @Override
   public Charset getCharset() {
      return this.charset;
   }

   public String getFileEnding() {
      return this.fileEnding;
   }

   public String getHeader(OutputFileWriter ofw, int tableID, int updateID) {
      return this.headerFormatTemplate != null ? this.headerFormatTemplate.getComposedString(this.getProject().getTable(tableID), tableID, updateID, null) : "";
   }

   public String getFooter(OutputFileWriter ofw) {
      return this.footerFormatTemplate != null
         ? this.footerFormatTemplate
            .getComposedString(
               this.getProject().getTable((Integer)ofw.getProperty("TableID")), (Integer)ofw.getProperty("TableID"), (Integer)ofw.getProperty("UpdateID"), null
            )
         : "";
   }

   @Override
   public void tableChanged(int tableID, int newTableUpdateID, long firstRowID) {
      if (this.initialized && !this.closed) {
         try {
            if (tableID == -2147483647) {
               if (this.currentFileWriter != null && this.currentFileWriter.isOpen()) {
                  this.currentFileWriter.close(this.getFooter(this.currentFileWriter));
               }

               return;
            }

            if (newTableUpdateID != this.currentTableUpdateID || tableID != this.currentTableID || firstRowID != this.currentFirstRowID) {
               this.currentTableID = tableID;
               this.currentTableUpdateID = newTableUpdateID;
               this.currentFirstRowID = firstRowID;
               OutputFileWriter ofw = this.getFileWriter(this.getFilePath(tableID, newTableUpdateID), tableID, newTableUpdateID);
               boolean fileChanged = this.currentFileWriter == null || ofw != this.currentFileWriter;
               if (this.closeWriterAtTableChangedEvent && this.currentFileWriter != null && fileChanged && this.currentFileWriter.isOpen()) {
                  this.currentFileWriter.close(this.getFooter(this.currentFileWriter));
               }

               this.currentFileWriter = ofw;
               this.currentFileWriter.setFirstRow(firstRowID);
               this.tableChanged_(tableID, newTableUpdateID, firstRowID, fileChanged);
            }
         } catch (IOException var7) {
            log.fatal(var7);
            Controller.getInstance().doQuitCMD(true);
         }

         if (this.hasChildOutput) {
            this.childOutput.tableChanged(tableID, newTableUpdateID, firstRowID);
         }
      } else {
         throw new RuntimeException("Must initialize() and open() before tableChanged(). Initialized: " + this.initialized + " close: " + this.closed);
      }
   }

   protected abstract void tableChanged_(int var1, int var2, long var3, boolean var5);

   protected OutputFileWriter getFileWriter(String newFilePath, int tableID, int updateID) throws IOException {
      OutputFileWriter fileWriter = this.fileWriters.get(newFilePath);
      if (fileWriter == null) {
         fileWriter = this.newWriter(newFilePath, false);
         this.fileWriters.put(newFilePath, fileWriter);
         fileWriter.directWrite(this.getHeader(fileWriter, tableID, updateID));
         fileWriter.setProperty("TableID", tableID);
         fileWriter.setProperty("UpdateID", updateID);
         log.debug(this.getNodeInfo() + " writing to file: " + newFilePath + " Absolute:" + fileWriter.getAbsolutePath());
      }

      return fileWriter;
   }

   protected String getFilePath(int tableID, int updateID, Object... var) {
      Table table = this.getProject().getTable(tableID);
      String finalPath;
      if (this.fileNameFormatTemplate != null) {
         finalPath = this.fileNameFormatTemplate.getComposedString(table, tableID, updateID, var);
      } else {
         StringBuilder fileName = new StringBuilder();
         String defOut = this.getProject().getDefaultOutputPath();
         if (defOut != null) {
            fileName.append(defOut);
         }

         if (this.outputDir != null && !this.outputDir.isEmpty()) {
            fileName.append(this.outputDir);
            fileName.append(this.outputDir.endsWith(File.separator) ? "" : File.separator);
         }

         fileName.append(table.getName());
         if (updateID > 0) {
            fileName.append("_Update-");
            fileName.append(updateID);
         }

         Project project = this.getProject();
         int nodeCount = project.getNodeCount();
         if (nodeCount > 1) {
            fileName.append('_');
            fileName.append(project.getNodeNumber());
            fileName.append("#");
            fileName.append(nodeCount);
         }

         fileName.append(this.fileEnding);
         finalPath = fileName.toString();
      }

      return finalPath;
   }

   @Override
   public String getCurrentlyActiveFile() {
      return this.currentFileWriter != null ? this.currentFileWriter.getFileName() : null;
   }

   public OutputFileWriter getCurrentOutputFileWriter() {
      return this.currentFileWriter;
   }

   public int getCurrentTableUpdateID() {
      return this.currentTableUpdateID;
   }

   public int getCurrentTableID() {
      return this.currentTableID;
   }

   public boolean isCloseWriterAtTableChangedEvent() {
      return this.closeWriterAtTableChangedEvent;
   }

   public void setCloseWriterAtTableChangedEvent(boolean closeWriterAtTableChangedEvent) {
      this.closeWriterAtTableChangedEvent = closeWriterAtTableChangedEvent;
   }

   protected OutputFileWriter newWriter(String fileName, boolean append) throws FileNotFoundException, IOException {
      return OutputFileWriter.newOutputFileWriter(this, fileName, append, this.charset, this.internalSortingEnabled, this.bufsize, this.workerCount);
   }

   private StringTemplateSuperClass getCompiledTemplate(String methodSourceCode) throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException {
      String[] sourcesForMethods = new String[]{methodSourceCode};
      return (StringTemplateSuperClass)CompileableTemplateFactory.instance()
         .getTemplateClass(this.getNodeInfo(), sourcesForMethods, this.stringTemplateSuperclass, this.stringTemplateInterfaces);
   }

   private void debugHelper_checkThreadLineBuffers(AppendableCache[] threadLineBuffers) {
      if (threadLineBuffers == null) {
         throw new RuntimeException("threadLineBuffers == null initialized:" + this.initialized + " open: " + !this.closed + " " + this.getNodeInfo());
      } else {
         for (int i = 0; i < threadLineBuffers.length; i++) {
            if (threadLineBuffers[i] == null) {
               throw new RuntimeException(
                  "threadLineBuffers[" + i + "] == null initialized:" + this.initialized + " open: " + !this.closed + " " + this.getNodeInfo()
               );
            }
         }

         log.info("All " + threadLineBuffers.length + " threadLineBuffers are ok " + this.getNodeInfo());
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new FileOutputSkeleton.OutputDirParser(false, true, this));
      this.addNodeParser(new FileOutputSkeleton.BufferSizeNodeParser(false, true, this));
      this.addNodeParser(new FileOutputSkeleton.FileEndingNodeParser(false, true, this));
      this.addNodeParser(new FileOutputSkeleton.CharsetNodeParser(false, true, this));
      this.addNodeParser(new FileOutputSkeleton.DelimiterNodeParser(false, true, this));
      this.addNodeParser(
         new BooleanParser(false, true, "sortByRowID", "Enables sorting of RowDataDTOs by rowid. Default: " + this.internalSortingEnabled, this) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               FileOutputSkeleton.this.internalSortingEnabled = value;
               FileOutputSkeleton.log
                  .debug(this.getParserParent().getNodeInfo() + " - Internal sorting enabled: " + FileOutputSkeleton.this.internalSortingEnabled);
            }
         }
      );
      this.addNodeParser(new FileOutputSkeleton.FileNameTemplateParser(true, true, this));
      this.addNodeParser(new FileOutputSkeleton.HeaderNodeParser(false, true, this));
      this.addNodeParser(new FileOutputSkeleton.FooterNodeParser(false, true, this));
      this.configParsers_();
   }

   protected abstract void configParsers_() throws ConfigurationException;

   public Output getChildOutput() {
      return this.childOutput;
   }

   public void setChildOutput(Output childOutput) {
      this.childOutput = childOutput;
      this.hasChildOutput = childOutput != null;
   }

   private class BufferSizeNodeParser extends AbstractParser<Element> {
      public BufferSizeNodeParser(boolean isRequired, boolean b, Element csvRowOutput) throws ConfigurationException {
         super(
            isRequired,
            b,
            "bufferSize",
            csvRowOutput,
            "Buffersize for Output. Buffersize is the amount of bytes cached before a write to a file occurs. Default: " + FileOutputSkeleton.this.bufsize
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = node.getTextContent();
         if (text != null && !text.isEmpty()) {
            try {
               int val = Integer.parseInt(text);
               if (val < 1) {
                  throw new NumberFormatException();
               }

               FileOutputSkeleton.this.bufsize = val;
            } catch (NumberFormatException var4) {
               this.error(node, " must be a number value between 1 and 2147483647 value was: " + text);
            }
         }
      }
   }

   private class CharsetNodeParser extends AbstractParser<Element> {
      public CharsetNodeParser(boolean isRequired, boolean b, Element csvRowOutput) throws ConfigurationException {
         super(isRequired, b, "charset", csvRowOutput, "Charset used for output encoding. Default: " + FileOutputSkeleton.this.charset);
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String chars = node.getTextContent();
         if (chars != null && !chars.isEmpty()) {
            if (Charset.isSupported(chars)) {
               FileOutputSkeleton.this.charset = Charset.forName(chars);
               FileOutputSkeleton.log.debug("Using charset \"" + FileOutputSkeleton.this.charset + "\" for output files");
            } else {
               this.error(node, " Charset '" + chars + "' is not supported by this java version!");
            }
         }
      }
   }

   private class DelimiterNodeParser extends AbstractParser<FileOutputSkeleton> {
      public DelimiterNodeParser(boolean isRequired, boolean isUsed, FileOutputSkeleton csvRowOutput) throws ConfigurationException {
         super(isRequired, isUsed, "delimiter", csvRowOutput, "Delimiter char used in CSV. examples: { , ; | \\t}. Default: '" + ';' + "'");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String del = node.getTextContent();
         if (del != null && !del.isEmpty()) {
            if (del.length() != 1) {
               throw new XmlException(XMLUtil.getXmlNodePath(node) + " Delmiter must be exactly one character! " + " Value was: " + del);
            }

            FileOutputSkeleton.this.delimiter = del.charAt(0);
            FileOutputSkeleton.this.addDelimiter = true;
         } else {
            FileOutputSkeleton.this.addDelimiter = false;
            FileOutputSkeleton.this.delimiter = ' ';
         }
      }
   }

   private class FileEndingNodeParser extends AbstractParser<Element> {
      public FileEndingNodeParser(boolean isRequired, boolean b, Element parent) throws ConfigurationException {
         super(isRequired, b, "fileEnding", parent, "Ending of output files. Default:" + FileOutputSkeleton.this.fileEnding);
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String ending = node.getTextContent();
         if (ending != null && !ending.isEmpty()) {
            FileOutputSkeleton.this.fileEnding = (ending.startsWith(".") ? "" : '.') + ending;
         }

         FileOutputSkeleton.log.debug("CSVRowOutput - use File ending for output: " + FileOutputSkeleton.this.fileEnding);
      }
   }

   private class FileNameTemplateParser extends AbstractParser<Element> {
      public FileNameTemplateParser(boolean isRequired, boolean isUsed, Element output) throws ConfigurationException {
         super(
            isRequired,
            isUsed,
            "fileTemplate",
            output,
            "Generic directory and filename of file to put the generated data in. Available variables: "
               + FileOutputSkeleton.TemplateVars.getAllVariableNames()
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         text = FileOutputSkeleton.this.getProject().getDefaultOutputPath() + " + " + text;
         StringBuilder sb = new StringBuilder(
            "public String getComposedString(pdgf.core.dbSchema.Table table, int tableID, int updateID,  Object[] var){\n\tString result =  "
         );

         try {
            sb.append(StaticHelper.stripAllDollarWrapers(text, " project.getXMLProperty((\"", "\")) "));
            sb.append(";\n\treturn result;\n}");
            FileOutputSkeleton.this.fileNameTemplateMethodSourceCode = sb.toString();
            FileOutputSkeleton.this.fileNameFormatTemplate = FileOutputSkeleton.this.getCompiledTemplate(
               FileOutputSkeleton.this.fileNameTemplateMethodSourceCode
            );
         } catch (Exception var6) {
            String helper = "\nCopy this class in an IDE of your choice to ease debugging:\nprivate class FileNameFormatTemplateTester extends StringTemplateSuperClass {\n"
               + FileOutputSkeleton.this.fileNameTemplateMethodSourceCode
               + "\n}";
            this.error(node, " The template contains errors: " + var6.getClass().getName() + ": " + var6.getMessage() + helper);
         }
      }
   }

   private class FooterNodeParser extends AbstractParser<Element> {
      public FooterNodeParser(boolean isRequired, boolean b, Element parent) throws ConfigurationException {
         super(isRequired, b, "footer", parent, "Footer of output file. ");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         if (text == null || text.isEmpty()) {
            text = "\"\"";
         }

         StringBuilder sb = new StringBuilder(
            "public String getComposedString(pdgf.core.dbSchema.Table table, int tableID, int updateID,  Object[] var){\n\tString result =  "
         );
         sb.append(text);
         sb.append(";\n\treturn result;\n}");
         FileOutputSkeleton.this.footerTemplateMethodSourceCode = sb.toString();

         try {
            FileOutputSkeleton.this.footerFormatTemplate = FileOutputSkeleton.this.getCompiledTemplate(FileOutputSkeleton.this.footerTemplateMethodSourceCode);
         } catch (Exception var5) {
            this.error(node, " The template contains errors: " + var5.getClass().getName() + ": " + var5.getMessage(), var5);
         }
      }
   }

   private class HeaderNodeParser extends AbstractParser<Element> {
      public HeaderNodeParser(boolean isRequired, boolean b, Element parent) throws ConfigurationException {
         super(isRequired, b, "header", parent, "Header of output file.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         if (text == null || text.isEmpty()) {
            text = "null";
         }

         StringBuilder sb = new StringBuilder(
            "public String getComposedString(pdgf.core.dbSchema.Table table, int tableID, int updateID,  Object[] var){\n\tString result =  "
         );
         sb.append(text);
         sb.append(";\n\treturn result;\n}");
         FileOutputSkeleton.this.headerTemplateMethodSourceCode = sb.toString();

         try {
            FileOutputSkeleton.this.headerFormatTemplate = FileOutputSkeleton.this.getCompiledTemplate(FileOutputSkeleton.this.headerTemplateMethodSourceCode);
         } catch (Exception var5) {
            this.error(node, " The template contains errors: " + var5.getClass().getName() + ": " + var5.getMessage());
         }
      }
   }

   private class OutputDirParser extends AbstractParser<Element> {
      public OutputDirParser(boolean isRequired, boolean b, Element csvRowOutput) throws ConfigurationException {
         super(isRequired, b, "outputDir", csvRowOutput, "Directory to put the generated files in.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         FileOutputSkeleton.this.outputDir = node.getTextContent();
      }
   }

   private class SortingNodeParser_ extends AbstractParser<Element> {
      public SortingNodeParser_(boolean isRequired, boolean b, Element csvRowOutput) throws ConfigurationException {
         super(
            isRequired, b, "sortByRowID", csvRowOutput, "Enables sorting of RowDataDTOs by rowid. Default: " + FileOutputSkeleton.this.internalSortingEnabled
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         FileOutputSkeleton.this.internalSortingEnabled = StaticHelper.getXMLNodeTextContentAsBoolean(node);
         FileOutputSkeleton.log
            .info(this.getParserParent().getClass().getSimpleName() + " - Internal sorting enabled: " + FileOutputSkeleton.this.internalSortingEnabled);
      }
   }

   private class StringFormatTemplateTester extends StringTemplateSuperClass {
      @Override
      public String getComposedString(Table table, int tableID, int updateID, Object[] var) {
         return "<?xml version=\"1.0\" encoding=\""
            + this.output.getCharset().displayName()
            + "\"?>\n<TPCDI:Actions xmlns:TPCDI=\"http://www.tpc.org/tpc-di\">";
      }
   }

   public static enum TemplateVars {
      project_variableName("project"),
      table_variableName("table"),
      tableID_variableName("tableID"),
      updateID_variableName("updateID"),
      output_variableName("output"),
      nodeCount_variableName("nodeCount"),
      nodeNumber_variableName("nodeNumber"),
      outputDir_variableName("outputDir"),
      fileEnding_variableName("fileEnding");

      private String varIdentifiyer = "";
      private final String varName;

      private TemplateVars(String varName) {
         this.varName = varName;
      }

      public String getVarIdentifiyer() {
         return this.varIdentifiyer;
      }

      public String getName() {
         return this.varIdentifiyer + this.varName;
      }

      @Override
      public String toString() {
         return this.varIdentifiyer + this.varName;
      }

      public static String getAllVariableNames() {
         StringBuilder s = new StringBuilder();
         String separator = ", ";

         for (FileOutputSkeleton.TemplateVars t : values()) {
            s.append(t.getName());
            s.append(separator);
         }

         s.delete(s.length() - separator.length(), s.length());
         return s.toString();
      }
   }
}
