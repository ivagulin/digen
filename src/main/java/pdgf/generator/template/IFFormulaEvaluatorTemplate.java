package pdgf.generator.template;

import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.StaticHelper;

public abstract class IFFormulaEvaluatorTemplate {
   public static final String prop_findPrefix = "${";
   public static final String prop_findPost = "}";
   public static final String prop_replacePrefix = "project.getXMLProperty(\"";
   public static final String prop_replacePostFix = "\")";
   public Generator parrent;
   public PropertiesWrapper property;
   public Object staticValue;
   private static final StaticHelper.StringTransformer intTransformer = new StaticHelper.StringTransformer() {
      @Override
      public Object transform(String in) {
         return !Character.isDigit(in.charAt(0)) ? in : Integer.parseInt(in);
      }
   };
   private static final String METHOD_SIGNATURE = "public boolean getValue(pdgf.plugin.AbstractPDGFRandom random, pdgf.core.dataGenerator.beans.GenerationContext gc, Object[] generator) throws Exception{";
   private static final String METHOD_TAIL = "\n}";

   public abstract boolean getValue(AbstractPDGFRandom var1, GenerationContext var2, Object[] var3) throws Exception;

   public static IFFormulaEvaluatorTemplate instance(String name, String methodBody) throws ConfigurationException {
      String insertGetPropertiesCalls = StaticHelper.replaceInString(methodBody, "${", "${", "project.getXMLProperty(\"", "\")", null);
      StringBuilder sb = new StringBuilder(
         "public boolean getValue(pdgf.plugin.AbstractPDGFRandom random, pdgf.core.dataGenerator.beans.GenerationContext gc, Object[] generator) throws Exception{"
      );
      sb.append("\n");
      sb.append("boolean result = ");
      sb.append(insertGetPropertiesCalls);
      sb.append(";\nreturn result;\n");
      sb.append("\n}");

      try {
         String[] sourcesForMethods = new String[]{sb.toString()};
         return CompileableTemplateFactory.instance().getTemplateClass(name, sourcesForMethods, IFFormulaEvaluatorTemplate.class, new Class[0]);
      } catch (Exception var6) {
         throw new ConfigurationException(getDebugTemplate(sb.toString(), var6), var6);
      }
   }

   public long toLong(Object o) {
      return ((Number)o).longValue();
   }

   public double toDouble(Object o) {
      return ((Number)o).doubleValue();
   }

   public int toInt(Object o) {
      return ((Number)o).intValue();
   }

   public void configure(Generator g, PropertiesWrapper pw, Object theStaticValue) {
      this.parrent = g;
      this.property = pw;
      this.staticValue = theStaticValue;
   }

   public static String getDebugTemplate(String formulaSource, Exception e) {
      return " The template contains errors: "
         + e.getClass().getName()
         + ": "
         + e.getMessage()
         + "\nCopy this class in an IDE of your choice to ease debugging:\nprivate class TemplateTester extends "
         + NextValueTemplate.class.getName()
         + " {\n"
         + formulaSource
         + "\n}";
   }
}
