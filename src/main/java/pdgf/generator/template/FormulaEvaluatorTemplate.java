package pdgf.generator.template;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Arrays;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.CompileableTemplateFactory;

public abstract class FormulaEvaluatorTemplate {
   public Object staticValue = null;
   private static final String methodSignature = "public double getValue(pdgf.plugin.AbstractPDGFRandom random,\tpdgf.plugin.Generator parent, pdgf.core.dataGenerator.beans.GenerationContext gc, double[] generator,\tpdgf.generator.template.PropertiesWrapper property){";

   public abstract double getValue(AbstractPDGFRandom var1, Generator var2, GenerationContext var3, double[] var4, PropertiesWrapper var5);

   public static void main(String[] args) {
      for (Method m : FormulaEvaluatorTemplate.class.getDeclaredMethods()) {
         System.out.println(m);

         for (Annotation[] a : m.getParameterAnnotations()) {
            System.out.println(Arrays.toString((Object[])a));
         }
      }
   }

   public static FormulaEvaluatorTemplate instance(String name, String methodBody) throws ConfigurationException {
      StringBuilder sb = new StringBuilder(
         "public double getValue(pdgf.plugin.AbstractPDGFRandom random,\tpdgf.plugin.Generator parent, pdgf.core.dataGenerator.beans.GenerationContext gc, double[] generator,\tpdgf.generator.template.PropertiesWrapper property){"
      );

      try {
         sb.append("\n");
         sb.append("double result = ");
         sb.append(methodBody);
         sb.append(";\nreturn result;\n}");
         String[] sourcesForMethods = new String[]{sb.toString()};
         return CompileableTemplateFactory.instance().getTemplateClass(name, sourcesForMethods, FormulaEvaluatorTemplate.class, new Class[0]);
      } catch (Exception var5) {
         String msg = getDebugTemplate(sb.toString(), var5);
         throw new ConfigurationException(msg, var5);
      }
   }

   public static String getDebugTemplate(String formulaSource, Exception e) {
      return " The template contains errors: "
         + e.getClass().getName()
         + ": "
         + e.getMessage()
         + "\nCopy this class in an IDE of your choice to ease debugging:\npublic class TemplateTester extends "
         + FormulaEvaluatorTemplate.class.getName()
         + " {\n"
         + formulaSource.toString()
         + "\n}";
   }
}
