package pdgf.generator.template;

import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.CompileableTemplateFactory;
import pdgf.util.StaticHelper;
import pdgf.util.io.generator.LongWriteable;

public abstract class NextValueTemplate {
   public static final String prop_findPrefix = "${";
   public static final String prop_findPostfix = "}";
   public static final String prop_replacePrefix = "project.getXMLProperty(\"";
   public static final String prop_replacePostFix = "\")";
   public static final String subGen_findPrefix = "generator[";
   public static final String subGen_findPost = "]";
   public static final String subGen_replacePrefix = "generator(";
   public static final String subGen_replacePostFix = ", rng, gc, fvdto)";
   public Object staticValue;
   public Generator parent;
   public Project project;
   public StringBuilder stringBuffer = new StringBuilder();
   private static final StaticHelper.StringTransformer intTransformer = new StaticHelper.StringTransformer() {
      @Override
      public Object transform(String in) {
         return !Character.isDigit(in.charAt(0)) ? in : Integer.parseInt(in);
      }
   };
   private static final String METHOD_SIGNATURE = "public void getValue(pdgf.plugin.AbstractPDGFRandom rng,pdgf.core.dataGenerator.beans.FieldValueDTO fvdto,\tpdgf.core.dataGenerator.beans.GenerationContext gc) throws Exception{";
   private static final String METHOD_TAIL = "\n}";

   public abstract void getValue(AbstractPDGFRandom var1, FieldValueDTO var2, GenerationContext var3) throws Exception;

   public void initialize(Object theStaticValue, Generator parent) {
      this.parent = parent;
      this.staticValue = theStaticValue;
      this.project = parent.getProject();
   }

   public static NextValueTemplate instance(String name, String methodBody) throws ConfigurationException {
      StringBuilder sb = new StringBuilder(
         "public void getValue(pdgf.plugin.AbstractPDGFRandom rng,pdgf.core.dataGenerator.beans.FieldValueDTO fvdto,\tpdgf.core.dataGenerator.beans.GenerationContext gc) throws Exception{"
      );
      sb.append("\n");
      String insertGetPropertiesCalls = StaticHelper.replaceInString(methodBody, "${", "}", "project.getXMLProperty(\"", "\")", null);
      String insertSubGeneratorCalls = StaticHelper.replaceInString(
         insertGetPropertiesCalls, "generator[", "]", "generator(", ", rng, gc, fvdto)", intTransformer
      );
      sb.append(insertSubGeneratorCalls);
      sb.append("\n}");

      try {
         String[] sourcesForMethods = new String[]{sb.toString()};
         return CompileableTemplateFactory.instance().getTemplateClass(name, sourcesForMethods, NextValueTemplate.class, new Class[0]);
      } catch (Exception var7) {
         String helper = "\nCopy this class in an IDE of your choice to ease debugging:\nprivate class TemplateTester extends "
            + NextValueTemplate.class.getName()
            + " {\n"
            + sb.toString()
            + "\n}";
         throw new ConfigurationException(" The template contains errors: " + var7.getClass().getName() + ": " + var7.getMessage() + helper);
      }
   }

   public FieldValueDTO generator(int idx, AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      this.parent.runSubGenerator(idx, rng, gc, currentFieldValue);
      return currentFieldValue;
   }

   public Generator getSubGenerator(int idx) throws Exception {
      return this.parent.getSubGenerators()[idx];
   }

   public static void main(String[] args) throws ConfigurationException {
      instance("foo", "long l = ((Number)generator[1].getValue()).longValue();\t\n fvdto.setValue(generator[2].getValue());");
   }

   public static String getMethodSignature() {
      return "public void getValue(pdgf.plugin.AbstractPDGFRandom rng,pdgf.core.dataGenerator.beans.FieldValueDTO fvdto,\tpdgf.core.dataGenerator.beans.GenerationContext gc) throws Exception{";
   }

   public static String getMethodTail() {
      return "\n}";
   }

   class MyTemplate extends NextValueTemplate {
      @Override
      public void getValue(AbstractPDGFRandom rng, FieldValueDTO fvdto, GenerationContext gc) throws Exception {
         long lineItems = this.generator(0, rng, gc, fvdto).getLongValue();
         long extendedPrice = 0L;

         for (int i = 0; i < lineItems; i++) {
            extendedPrice = this.generator(i + 1, rng, gc, fvdto).getLongValue();
         }

         fvdto.setBothValues(((LongWriteable)this.staticValue).setValue(extendedPrice));
      }
   }
}
