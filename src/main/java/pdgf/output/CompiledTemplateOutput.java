package pdgf.output;

import java.io.IOException;
import javassist.CannotCompileException;
import javassist.NotFoundException;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.output.template.WriteLineTemplate;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.caching.AppendableCache;

public class CompiledTemplateOutput extends FileOutputSkeleton {
   private static final Logger log = Logger.getLogger(CompiledTemplateOutput.class);
   public static final String NODE_PARSER_TemplateParser = "template";
   private static final String methodSignature = "public void writeLine("
      + RowDataDTO.class.getName()
      + " rowDataDTO, "
      + FieldValueDTO.class.getName()
      + " [] fields, "
      + AppendableCache.class.getName()
      + " buffer){";
   private static final String methodTail = "}";
   private CompileableTemplateFactory templateFactory = CompileableTemplateFactory.instance();
   private WriteLineTemplate[] outputFormatTemplates;
   private Class<WriteLineTemplate> templateSuperclass = WriteLineTemplate.class;
   private Class[] templateInterfaces = new Class[0];
   private String writeMethodSourceCode;
   private String template_source;

   public CompiledTemplateOutput() throws ConfigurationException {
      super(
         "Generic output. The RowDataDTO's are formated by a template which can be specified within the xml file. The template is pure Java and represents the body of the method: FileNameTemplateSuperClass.public void writeLine(pdgf.core.dataGenerator.beans.FieldValueDTO [] fields,\tpdgf.util.caching.EncodingCharLineCache buffer). The contents of the provided FieldValueDTO[] must! be appended to the provided buffer."
      );
   }

   @Override
   public void open() throws ConfigurationException, IOException {
      super.open();
      this.outputFormatTemplates = new WriteLineTemplate[this.getWorkersCount()];

      try {
         for (int i = 0; i < this.outputFormatTemplates.length; i++) {
            this.outputFormatTemplates[i] = this.getCompiledTemplate();
         }
      } catch (Exception var2) {
         throw new ConfigurationException("Problem with ouptut line format template", var2);
      }
   }

   @Override
   public void close() throws IOException {
      super.close();
      this.outputFormatTemplates = null;
   }

   @Override
   protected void initialize_(int workerCount) throws ConfigurationException {
   }

   @Override
   protected void assembleLine(RowDataDTO r, AppendableCache encodingCharLineCache, int threadID) {
      this.outputFormatTemplates[threadID].writeLine(r, r.fieldValues, encodingCharLineCache);
   }

   @Override
   protected void tableChanged_(int tableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
   }

   @Override
   protected void configParsers_() throws ConfigurationException {
      this.addNodeParser(new CompiledTemplateOutput.TemplateParser(true, true, this));
   }

   WriteLineTemplate getCompiledTemplate() throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException {
      String[] sourcesForMethods = new String[]{this.writeMethodSourceCode};
      WriteLineTemplate wlt = this.templateFactory.getTemplateClass(this.getNodeInfo(), sourcesForMethods, this.templateSuperclass, this.templateInterfaces);
      wlt.configure(Constants.DEFAULT_LINESEPARATOR, this.getDelimiter(), this);
      return wlt;
   }

   private class TemplateParser extends AbstractParser<Element> {
      public TemplateParser(boolean isRequired, boolean isUsed, Element output) throws ConfigurationException {
         super(isRequired, isUsed, "template", output, "Template for output formating.");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = XMLUtil.getXmlNodeTreeCommentAsString(node, this.getName());
         CompiledTemplateOutput.this.template_source = text;
         StringBuilder sb = new StringBuilder(CompiledTemplateOutput.methodSignature);

         try {
            sb.append(StaticHelper.stripAllDollarWrapers(text, " PROJECT.getXMLProperty(\"", "\") "));
            sb.append("}");
            CompiledTemplateOutput.this.writeMethodSourceCode = sb.toString();
            CompiledTemplateOutput.this.getCompiledTemplate();
         } catch (Throwable var5) {
            this.error(
               node,
               " The template contains errors: "
                  + var5.getClass().getName()
                  + ": "
                  + var5.getMessage()
                  + "Generated template SourceCode:\n"
                  + CompiledTemplateOutput.this.writeMethodSourceCode
                  + "\n",
               var5
            );
         }
      }
   }
}
