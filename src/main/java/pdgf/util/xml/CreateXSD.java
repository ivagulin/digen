package pdgf.util.xml;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.List;
import java.util.Stack;
import pdgf.Controller;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.PDGFPlugin;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;

public class CreateXSD {
   private static final boolean DEBUG = true;
   private static final String TAB = "  ";
   static final int VERSION_v2 = 2;
   static final int VERSION_v3 = 3;
   static final int VERSION_DEFAULT = 2;
   private final boolean WRITE_DOCUMENTATION = true;
   private HashMap<String, Element> elements = new HashMap<>();
   private Stack<Element> pluginStack = new Stack<>();

   public static void main(String[] args) throws IOException, NoSuchFieldException, SecurityException, InstantiationException, IllegalAccessException, ConfigurationException {
      CreateXSD.Version version = CreateXSD.Version.DEFAULT_VERSION;
      if (args.length > 0) {
         version = CreateXSD.Version.getVersion(Integer.parseInt(args[0]));
      }

      File destFile = new File(Constants.CONFIG_FILE_DIR + File.separator + "structure" + File.separator + "pdgfSchema.xsd");
      System.out.println("Generating XSD schema for PDGF " + version + "\nOutput to file: " + destFile);
      FileOutputStream destination = new FileOutputStream(destFile);
      OutputStreamWriter outWriter = new OutputStreamWriter(destination);

      try {
         StringBuilder sb = new StringBuilder();
         CreateXSD xsdGen = new CreateXSD();
         xsdGen.writeSchemaXSD(new Project(null, new Object() {}), sb);
         outWriter.write(sb.toString());
      } finally {
         outWriter.close();
      }

      System.out.println("Finished generating XSD");
   }

   public void writeSchemaXSD(Project project, StringBuilder sb) {
      print(sb, "<xs:schema xmlns:xs=\"http://www.w3.org/2001/XMLSchema\">\n");
      this.writePDGFElement(project, Project.CONFIG_FILE_SCHEMA, -1, -1, sb, 1);
      this.writePDGFPlugins(Project.CONFIG_FILE_SCHEMA, sb, 1);
      print(sb, "</xs:schema>\n");
   }

   private void writePDGFPlugins(String whichConfigFile, StringBuilder sb, int tabs) {
      while (!this.pluginStack.isEmpty()) {
         Element e = this.pluginStack.pop();
         this.writePDGFPlugin(e, whichConfigFile, -1, -1, sb, tabs);
      }
   }

   private void writePDGFPlugin(Element e, String whichConfigFile, int min, int max, StringBuilder sb, int tabs) {
      int curTabDepth = this.writeXSDNestedComplexElementStartTag(this.getPluginElementName(e), e.getDescription(), min, max, sb, tabs);
      this.writePDGFElementChildDetails(e, whichConfigFile, sb, curTabDepth + 1);
      this.writePDGFElementAttributes(e, whichConfigFile, sb, curTabDepth + 1);
      this.writeXSDNestedComplexElementEndTag(sb, tabs);
   }

   protected String getPluginElementName(Element e) {
      return e.getNodeTagName() + "_" + e.getClass().getName();
   }

   private void writePDGFElement(Element e, String whichConfigFile, int min, int max, StringBuilder sb, int tabs) {
      this.writePDGFElement(e.getNodeTagName(), e.getDescription(), e, whichConfigFile, min, max, sb, tabs);
   }

   private void writePDGFElement(String name, String description, Element e, String whichConfigFile, int min, int max, StringBuilder sb, int tabs) {
      int curTabDepth = this.writeXSDNestedComplexElementStartTag(name, description, min, max, sb, tabs);
      this.writePDGFElementChildDetails(e, whichConfigFile, sb, curTabDepth + 1);
      this.writePDGFElementAttributes(e, whichConfigFile, sb, curTabDepth + 1);
      this.writeXSDNestedComplexElementEndTag(sb, tabs);
   }

   private void writePDGFElementChildDetails(Element e, String whichConfigFile, StringBuilder sb, int tabs) {
      List<AbstractParser> nodeParsers = e.getNodeParserList(whichConfigFile);
      if (nodeParsers != null && !nodeParsers.isEmpty()) {
         tab(sb, tabs);
         print(sb, "<xs:sequence>\n");

         for (AbstractParser parser : nodeParsers) {
            if (parser != null && parser.isUsed() && parser.getChildType() == null) {
               this.writeXSDNestedSimpleElement(
                  parser.getName(), parser.getDescription(), "xs:string", parser.getMinRequiredExecutions(), parser.getMaxRequiredExecutions(), sb, tabs
               );
            }
         }

         for (AbstractParser parserx : nodeParsers) {
            if (parserx != null && parserx.isUsed() && parserx.getChildType() != null) {
               this.writePDGFElementDetails(
                  parserx.getName(),
                  parserx.getDescription(),
                  e,
                  parserx.getChildType(),
                  whichConfigFile,
                  parserx.getMinRequiredExecutions(),
                  parserx.getMaxRequiredExecutions(),
                  sb,
                  tabs
               );
            }
         }

         tab(sb, tabs);
         print(sb, "</xs:sequence>\n");
      }
   }

   private void writePDGFElementChilds(Element e, String whichConfigFile, StringBuilder sb, int tabs) {
      List<AbstractParser> nodeParsers = e.getNodeParserList(whichConfigFile);
      if (nodeParsers != null && nodeParsers.size() > 0) {
         tab(sb, tabs);
         print(sb, "<xs:sequence>\n");

         for (AbstractParser parser : nodeParsers) {
            if (parser != null && parser.isUsed() && parser.getChildType() == null) {
               this.writeXSDRefElement(parser.getName(), parser.getMinRequiredExecutions(), parser.getMaxRequiredExecutions(), sb, tabs + 1);
            }
         }

         for (AbstractParser parserx : nodeParsers) {
            if (parserx != null && parserx.isUsed() && parserx.getChildType() != null) {
               this.writeXSDRefElement(parserx.getName(), parserx.getMinRequiredExecutions(), parserx.getMaxRequiredExecutions(), sb, tabs + 1);
            }
         }

         tab(sb, tabs);
         print(sb, "</xs:sequence>\n");
      }
   }

   private void writePDGFElementAttributes(Element e, String whichConfigFile, StringBuilder sb, int tabs) {
      List<AbstractParser> attrParsers = e.getAttrParserList(whichConfigFile);
      if (attrParsers != null && attrParsers.size() > 0) {
         for (AbstractParser parser : attrParsers) {
            if (parser != null && parser.isUsed() && parser.isRequired()) {
               this.writeXSDAttribute(parser.getName(), parser.getDescription(), parser.isRequired(), parser.getAllowedValues(), sb, tabs);
            }
         }

         for (AbstractParser parserx : attrParsers) {
            if (parserx != null && parserx.isUsed() && !parserx.isRequired()) {
               this.writeXSDAttribute(parserx.getName(), parserx.getDescription(), parserx.isRequired(), sb, tabs);
            }
         }
      }
   }

   private void writePDGFElementDetails(
      String name, String description, Element parent, Class<? extends Element> childType, String whichConfigFile, int min, int max, StringBuilder sb, int tabs
   ) {
      Element elementInstance = null;
      if (Modifier.isAbstract(childType.getModifiers())) {
         List<Class> plugins = Controller.getInstance().getPlugins(childType);
         if (plugins == null) {
            return;
         }

         int foundPlugins = 0;

         for (Class<?> pluginClazz : plugins) {
            if (pluginClazz == null || Modifier.isAbstract(pluginClazz.getModifiers())) {
               return;
            }

            elementInstance = null;

            try {
               elementInstance = (Element)ElementFactory.instance().getElementInstance(pluginClazz.getName());
            } catch (ClassNotFoundException var17) {
            }

            String key;
            if (elementInstance != null && !this.elements.containsKey(key = elementInstance.getName())) {
               this.elements.put(key, elementInstance);
               if (elementInstance instanceof PDGFPlugin) {
                  this.pluginStack.add(elementInstance);
                  if (foundPlugins <= 0) {
                     tab(sb, tabs);
                     print(sb, "<xs:choice>\n");
                  }

                  foundPlugins++;
                  this.writeXSDRefElement(this.getPluginElementName(elementInstance), -1, -1, sb, tabs + 1);
               } else {
                  this.writePDGFElement(name, description, elementInstance, whichConfigFile, min, max, sb, tabs);
               }
            }
         }

         if (foundPlugins > 0) {
            tab(sb, tabs);
            print(sb, "</xs:choice>\n");
         }
      } else {
         try {
            elementInstance = (Element)ElementFactory.instance().getElementInstance(childType.getName());
         } catch (ClassNotFoundException var16) {
            var16.printStackTrace();
         }

         if (elementInstance != null) {
            this.writePDGFElement(name, description, elementInstance, whichConfigFile, min, max, sb, tabs);
         }
      }
   }

   private void writeXSDRefElement(String name, int min, int max, StringBuilder sb, int tabs) {
      tab(sb, tabs);
      print(sb, "<xs:element ref=\"");
      print(sb, name);
      print(sb, "\"");
      if (min >= 0) {
         print(sb, " minOccurs=\"");
         print(sb, min);
         print(sb, "\"  maxOccurs=\"");
         if (max != Integer.MAX_VALUE && max >= 0) {
            print(sb, max);
         } else {
            print(sb, "unbounded");
         }
      }

      print(sb, "/>\n");
   }

   private void writeXSDNestedSimpleElement(String name, String documentation, String type, int min, int max, StringBuilder sb, int tabs) {
      tab(sb, tabs);
      print(sb, "<xs:element name=\"");
      print(sb, name);
      print(sb, "\"");
      if (type != null && !type.isEmpty()) {
         print(sb, " type=\"");
         print(sb, type);
         print(sb, "\"");
      }

      if (min >= 0) {
         print(sb, " minOccurs=\"");
         print(sb, min);
         print(sb, "\"  maxOccurs=\"");
         if (max != Integer.MAX_VALUE && max >= 0) {
            print(sb, max);
            print(sb, '"');
         } else {
            print(sb, "unbounded");
         }
      }

      if (documentation != null && !documentation.isEmpty()) {
         print(sb, ">\n");
         this.writeXSDDocumentation(documentation, sb, tabs + 1);
         tab(sb, tabs);
         print(sb, "</xs:element>\n");
      } else {
         print(sb, "/>\n");
      }
   }

   private int writeXSDNestedComplexElementStartTag(String name, String documentation, int min, int max, StringBuilder sb, int tabs) {
      tab(sb, tabs);
      print(sb, "<xs:element name=\"");
      print(sb, name);
      print(sb, "\"");
      if (min >= 0) {
         print(sb, " minOccurs=\"");
         print(sb, min);
         print(sb, "\"  maxOccurs=\"");
         if (max != Integer.MAX_VALUE && max >= 0) {
            print(sb, max);
            print(sb, '"');
         } else {
            print(sb, "unbounded");
         }
      }

      print(sb, ">\n");
      if (documentation != null && !documentation.isEmpty()) {
         this.writeXSDDocumentation(documentation, sb, tabs + 1);
      }

      tab(sb, tabs + 1);
      print(sb, "<xs:complexType>\n");
      return tabs + 1;
   }

   private void writeXSDNestedComplexElementEndTag(StringBuilder sb, int tabs) {
      tab(sb, tabs + 1);
      print(sb, "</xs:complexType>\n");
      tab(sb, tabs);
      print(sb, "</xs:element>\n");
   }

   private void writeXSDAttribute(String name, String documentation, boolean required, StringBuilder sb, int tabs) {
      tab(sb, tabs);
      print(sb, "<xs:attribute name=\"");
      print(sb, name);
      print(sb, "\"");
      if (required) {
         print(sb, " use=\"required\"");
      }

      if (documentation != null && !documentation.isEmpty()) {
         print(sb, ">\n");
         this.writeXSDDocumentation(documentation, sb, tabs + 1);
         tab(sb, tabs);
         print(sb, "</xs:attribute>\n");
      } else {
         print(sb, "/>\n");
      }
   }

   private void writeXSDAttribute(String name, String documentation, boolean required, String[] restriction, StringBuilder sb, int tabs) {
      tab(sb, tabs);
      print(sb, "<xs:attribute name=\"");
      print(sb, name);
      print(sb, "\"");
      if (required) {
         print(sb, " use=\"required\"");
      }

      boolean isMultiline = documentation != null && !documentation.isEmpty() || restriction != null && restriction.length > 0;
      if (isMultiline) {
         print(sb, ">\n");
      }

      if (documentation != null && !documentation.isEmpty()) {
         this.writeXSDDocumentation(documentation, sb, tabs + 1);
      }

      if (restriction != null && restriction.length > 0) {
         tab(sb, tabs + 1);
         print(sb, "<xs:simpleType>\n");
         tab(sb, tabs + 2);
         print(sb, "<xs:restriction base=\"xs:token\">\n");

         for (String string : restriction) {
            tab(sb, tabs + 3);
            print(sb, "<xs:enumeration value=\"");
            print(sb, string);
            print(sb, "\"/>\n");
         }

         tab(sb, tabs + 2);
         print(sb, "</xs:restriction>\n");
         tab(sb, tabs + 1);
         print(sb, "</xs:simpleType>\n");
      }

      if (isMultiline) {
         tab(sb, tabs);
         print(sb, "</xs:attribute>\n");
      } else {
         print(sb, "/>\n");
      }
   }

   private void writeXSDDocumentation(String documentation, StringBuilder sb, int tabs) {
      tab(sb, tabs);
      print(sb, "<xs:annotation>\n");
      tab(sb, tabs + 1);
      print(sb, "<xs:documentation>");
      documentation = documentation.replaceAll("&", "&amp;").replaceAll("<", "&lt;").replaceAll(">", "&gt;");
      print(sb, documentation);
      print(sb, "</xs:documentation>\n");
      tab(sb, tabs);
      print(sb, "</xs:annotation>\n");
   }

   public static void tab(StringBuilder sb, int tabs) {
      for (int i = 0; i < tabs; i++) {
         print(sb, "  ");
      }
   }

   public static void print(StringBuilder sb, int toString) {
      System.out.print(toString);
      sb.append(toString);
   }

   public static void print(StringBuilder sb, String string) {
      System.out.print(string);
      sb.append(string);
   }

   public static void print(StringBuilder sb, char c) {
      System.out.print(c);
      sb.append(c);
   }

   static enum Version {
      Version_v2(2),
      Version_v3(3);

      public static CreateXSD.Version DEFAULT_VERSION = Version_v2;
      int version;

      private Version(int version) {
         this.version = version;
      }

      public int getVersioNumber() {
         return this.version;
      }

      public static CreateXSD.Version getVersion(int versionNumber) {
         if (versionNumber <= values()[0].version) {
            return values()[0];
         } else {
            if (versionNumber >= values()[values().length - 1].version) {
            }

            for (CreateXSD.Version v : values()) {
               if (v.version == versionNumber) {
                  return v;
               }
            }

            return null;
         }
      }

      @Override
      public String toString() {
         return this.name() + "=" + this.version;
      }
   }
}
