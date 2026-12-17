package pdgf.generator.template;

import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Generator;
import pdgf.util.CompileableTemplateFactory;

public abstract class StaticValueEvaluatorTemplate {
   private static final String methodSignature = "public Object getStaticValue(pdgf.plugin.Generator parent, pdgf.generator.template.PropertiesWrapper property) throws Exception{";

   public abstract Object getStaticValue(Generator var1, PropertiesWrapper var2) throws Exception;

   public static StaticValueEvaluatorTemplate instance(String name, String methodBody) throws ConfigurationException {
      StringBuilder sb = new StringBuilder(
         "public Object getStaticValue(pdgf.plugin.Generator parent, pdgf.generator.template.PropertiesWrapper property) throws Exception{"
      );

      try {
         sb.append("\n");
         sb.append("Object result = ");
         sb.append(methodBody);
         sb.append(";\nreturn result;\n}");
         String[] sourcesForMethods = new String[]{sb.toString()};
         return CompileableTemplateFactory.instance().getTemplateClass(name, sourcesForMethods, StaticValueEvaluatorTemplate.class, new Class[0]);
      } catch (Exception var5) {
         String helper = "\nCopy this class in an IDE of your choice to ease debugging:\nprivate class TemplateTester extends "
            + StaticValueEvaluatorTemplate.class.getName()
            + " {\n"
            + sb.toString()
            + "\n}";
         throw new ConfigurationException(" The template contains errors: " + var5.getClass().getName() + ": " + var5.getMessage() + helper);
      }
   }

   public class Tester extends StaticValueEvaluatorTemplate {
      @Override
      public Object getStaticValue(Generator parrent, PropertiesWrapper property) {
         return null;
      }
   }
}
