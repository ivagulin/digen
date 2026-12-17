package pdgf.output.template;

import java.io.File;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.output.FileOutputIF;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.StaticHelper;

public abstract class StringTemplateSuperClass implements StringTemplate {
   public FileOutputIF output;
   public Project project;
   public int nodeCount;
   public int nodeNumber;
   public String outputDir;
   public String fileEnding;
   public String separator;
   public String File_separator;
   private static final String methodSignature = "public String getComposedString(pdgf.core.dbSchema.Table table, int tableID, int updateID,  Object[] var){\n\tString result =  ";
   private static final String methodTail = ";\n\treturn result;\n}";

   public StringTemplateSuperClass() {
      this.separator = File.separator;
      this.File_separator = this.separator;
   }

   public static StringTemplateSuperClass instance_(String name, String methodBody) throws ConfigurationException {
      StringBuilder sb = new StringBuilder(
         "public String getComposedString(pdgf.core.dbSchema.Table table, int tableID, int updateID,  Object[] var){\n\tString result =  "
      );

      try {
         sb.append(StaticHelper.stripAllDollarWrapers(methodBody, " project.getXMLProperty((\"", "\")) "));
         sb.append(";\n\treturn result;\n}");
         String[] sourcesForMethods = new String[]{sb.toString()};
         return CompileableTemplateFactory.instance()
            .getTemplateClass(name, sourcesForMethods, StringTemplateSuperClass.class, new Class[]{StringTemplate.class});
      } catch (Exception var5) {
         String helper = "\nCopy this class in an IDE of your choice to ease debugging:\nprivate class FileNameFormatTemplateTester extends StringTemplateSuperClass {\n"
            + sb.toString()
            + "\n}";
         throw new ConfigurationException(" The template contains errors: " + var5.getClass().getName() + ": " + var5.getMessage() + helper);
      }
   }

   public FileOutputIF getOutput() {
      return this.output;
   }

   public void setOutput(FileOutputIF output) {
      this.output = output;
   }

   public Project getProject() {
      return this.project;
   }

   public void setProject(Project project) {
      this.project = project;
   }

   public int getNodeCount() {
      return this.nodeCount;
   }

   public void setNodeCount(int nodeCount) {
      this.nodeCount = nodeCount;
   }

   public int getNodeNumber() {
      return this.nodeNumber;
   }

   public void setNodeNumber(int nodeNumber) {
      this.nodeNumber = nodeNumber;
   }

   public String getOutputdir() {
      return this.outputDir;
   }

   public void setOutputdir(String outputdir) {
      this.outputDir = outputdir;
   }

   public String getFileending() {
      return this.fileEnding;
   }

   public void setFileending(String fileending) {
      this.fileEnding = fileending;
   }

   public double getProperty(String name) throws XmlException {
      return this.project.getXMLProperty(name);
   }

   public void set(FileOutputIF output, Project project, String outputdir, String fileending) {
      this.output = output;
      this.project = project;
      this.nodeCount = project.getNodeCount();
      this.nodeNumber = project.getNodeNumber();
      this.outputDir = outputdir;
      this.fileEnding = fileending;
   }
}
