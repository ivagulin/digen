package pdgf.actions;

import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;

public class PluginDetailAction extends Action {
   private static final Logger log = Logger.getLogger(PluginDetailAction.class);
   public static final Comparator<AbstractParser> PARSER_COMPARATOR = new Comparator<AbstractParser>() {
      public int compare(AbstractParser o1, AbstractParser o2) {
         int comp = this.compare(o2.getMinRequiredExecutions(), o1.getMinRequiredExecutions());
         if (comp == 0) {
            comp = this.compare(o2.getMaxRequiredExecutions(), o1.getMaxRequiredExecutions());
         }

         if (comp == 0) {
            comp = o1.getName().compareTo(o2.getName());
         }

         return comp;
      }

      private int compare(int x, int y) {
         return x < y ? -1 : (x == y ? 0 : 1);
      }
   };

   public PluginDetailAction() {
      super("plugin", "p", "<name>", "displays information on a plugin. Parameter <name>: the plugin name (like myProject.generator.MyCustomGenerator)", 1, 1);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);

      try {
         log.warn(pluginDetailsToString(tokens[1]));
      } catch (ClassNotFoundException var3) {
         log.warn(var3.getMessage());
      }
   }

   private static String stringPadEnd(String content, int len, char c) {
      if (content.length() >= len) {
         return content;
      } else {
         StringBuilder sb = new StringBuilder(len);
         sb.append(content);

         for (int i = content.length(); i < len; i++) {
            sb.append(c);
         }

         return sb.toString();
      }
   }

   public static String pluginDetailsToString(String pluginName) throws ClassNotFoundException {
      return pluginDetailsToString(ElementFactory.instance().getElementInstance(pluginName).getClass());
   }

   public static String pluginDetailsToString(Class pluginClass) {
      if (pluginClass == null) {
         return null;
      } else {
         StringBuilder sb = new StringBuilder();
         String pluginDescription = "Error getting description";
         Element pluginInstance = null;
         String pluginClassName = pluginClass.getName();
         String tagName = "";
         sb.append("Details for: ").append(pluginClassName).append('\n');
         if (pluginClass.isInterface() || Modifier.isAbstract(pluginClass.getModifiers())) {
            pluginDescription = ">>is abstract or Interface<<";
         } else if (StaticHelper.isSubClassOf(pluginClass, Element.class)) {
            try {
               pluginInstance = (Element)pluginClass.newInstance();
               pluginDescription = pluginInstance.getDescription();
               sb.append("Tag usage:\n ");
               printXMLTemplate(pluginInstance, sb, 0);
               sb.append('\n');
               sb.append("\nDescription:\n------------").append('\n');
               sb.append(pluginDescription).append('\n');
               sb.append("\nSupported tag attributes:\n-------------------------").append('\n');
               sb.append(String.format("%-4s|%-19s|%s", "Req.", "Attribute name", "Description")).append('\n');
               List<AbstractParser> subAttrParser = pluginInstance.getAttrParserList();
               printAttrParsers(sb, subAttrParser);
               sb.append("\nRegistred Child Node Parsers:\n-----------------------------").append('\n');
               sb.append(String.format("%-4s|%-3s|%-7s|%-20s|%s", "Req.", "Min", "Max", "Attribute name", "Description")).append('\n');
               List<AbstractParser> subParser = pluginInstance.getNodeParserList();
               printNodeParsers(sb, subParser);
            } catch (InstantiationException var8) {
               log.fatal(var8);
            } catch (IllegalAccessException var9) {
               log.fatal(var9);
            }
         } else if (StaticHelper.isSubClassOf(pluginClass, AbstractPDGFRandom.class)) {
            sb.append("No further information available for Random Plugins").append('\n');
         }

         return sb.toString();
      }
   }

   public static void printXMLTemplate(Element pluginInstance, StringBuilder sb, int level) {
      String tagName = pluginInstance.getNodeTagName() + "_" + pluginInstance.getName();
      printTabs(sb, level);
      sb.append("<!--Description: ").append(pluginInstance.getDescription()).append(" -->\n");
      printTabs(sb, level);
      sb.append('<').append(tagName);
      printXMLAttributes(pluginInstance.getAttrParserList(), sb, level + 1);
      sb.append(">\n");
      if (printXMLNodes(pluginInstance.getNodeParserList(), sb, level + 1)) {
         printTabs(sb, level);
      }

      sb.append("</").append(tagName).append(">\n");
   }

   private static boolean printXMLNodes(List<AbstractParser> subParser, StringBuilder sb, int level) {
      if (subParser != null && !subParser.isEmpty()) {
         Collections.sort(subParser, PARSER_COMPARATOR);

         for (int j = 0; j < subParser.size(); j++) {
            AbstractParser p = subParser.get(j);
            if (p.isUsed()) {
               String pluginParserDetail = String.format(
                  "<!--Required: %4s Executions(min|max): (%s|%s) -->\n",
                  p.isRequired() ? "[x]" : "[ ]",
                  p.getMinRequiredExecutions(),
                  p.getMaxRequiredExecutions() == Integer.MAX_VALUE ? "INT.MAX" : p.getMaxRequiredExecutions()
               );
               printTabs(sb, level);
               sb.append(pluginParserDetail);
               printTabs(sb, level);
               sb.append("<!--Description: ").append(p.getDescription().trim()).append("-->\n");
               String tagName = p.getName();
               if (tagName.equals("gen")) {
                  tagName = tagName + "_" + "(pluginName)";
               }

               printTabs(sb, level);
               sb.append('<').append(tagName);
               printXMLAttributes(p.getSubAttrParserList(), sb, level + 1);
               sb.append(">");
               String[] vals = p.getAllowedValues();
               boolean hasValues = false;
               if (vals != null && vals.length > 0) {
                  sb.append("Allowed values: {\n");
                  hasValues = true;
                  int i = 0;

                  while (true) {
                     printTabs(sb, level + 1);
                     sb.append(vals[i]);
                     sb.append("\n");
                     if (i == vals.length - 1) {
                        printTabs(sb, level + 1);
                        sb.append("}");
                        break;
                     }

                     i++;
                  }
               }

               sb.append("\n");
               boolean hasSubNodes = printXMLNodes(p.getSubNodeParserList(), sb, level + 1);
               if (!hasValues && !hasSubNodes) {
                  sb.setLength(sb.length() - 1);
               } else {
                  printTabs(sb, level);
               }

               sb.append("</").append(tagName).append(">\n");
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean printXMLAttributes(List<AbstractParser> subAttrParser, StringBuilder sb, int level) {
      if (subAttrParser != null && !subAttrParser.isEmpty()) {
         Collections.sort(subAttrParser, PARSER_COMPARATOR);

         for (AbstractParser attrParser : subAttrParser) {
            if (attrParser.getParserParent() == null
               || !attrParser.getParserParent().getNodeTagName().equals("gen")
               || !attrParser.getName().equals(Element.ATTRIBUTE_PARSER_Name)) {
               sb.append("\n");
               printTabs(sb, level);
               sb.append(attrParser.getName()).append("=\"");
               if (!attrParser.isRequired()) {
                  sb.append("(optional) ");
               }

               sb.append("Desc: ");
               sb.append(attrParser.getDescription());
               String[] vals = attrParser.getAllowedValues();
               if (vals != null && vals.length > 0) {
                  sb.append(" Allowed values: {\n");
                  int i = 0;

                  while (true) {
                     printTabs(sb, level + 1);
                     sb.append(vals[i]);
                     sb.append("\n");
                     if (i == vals.length - 1) {
                        printTabs(sb, level + 1);
                        sb.append("}");
                        break;
                     }

                     i++;
                  }
               }

               sb.append("\"");
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private static void printTabs(StringBuilder sb, int level) {
      for (int i = 0; i < level; i++) {
         sb.append('\t');
      }
   }

   private static void printNodeParsers(StringBuilder sb, List<AbstractParser> subParser) {
      if (subParser != null && !subParser.isEmpty()) {
         Collections.sort(subParser, PARSER_COMPARATOR);
         int charsBeforeDesc = 38;
         String delim = stringPadEnd("\n", charsBeforeDesc, ' ') + "|";

         for (AbstractParser p : subParser) {
            if (p.isUsed()) {
               String pluginParserDetail = String.format(
                  "%-4s %-3s %-7s %-19s |%s",
                  p.isRequired() ? "[x]" : "[ ]",
                  p.getMinRequiredExecutions(),
                  p.getMaxRequiredExecutions() == Integer.MAX_VALUE ? "INT.MAX" : p.getMaxRequiredExecutions(),
                  String.format("<%s>", p.getName()),
                  p.getDescription().trim()
               );
               String wrapped = StaticHelper.wrapString(pluginParserDetail, delim, Constants.UI_CONSOLE_MAX_LINE_LENGTH);
               sb.append(wrapped).append('\n');
               List<AbstractParser> subsubAttrParser = p.getSubAttrParserList();
               List<AbstractParser> subsubNodeParser = p.getSubNodeParserList();
               if (subsubAttrParser != null && !subsubAttrParser.isEmpty() || subsubNodeParser != null && !subsubNodeParser.isEmpty()) {
                  sb.append("sub Nodes and Attributes for: <").append(p.getName()).append(">\n-------------\n");
                  printAttrParsers(sb, subsubAttrParser);
                  printNodeParsers(sb, subsubNodeParser);
                  sb.append("-------------\n");
               }
            }
         }
      }
   }

   private static void printAttrParsers(StringBuilder sb, List<AbstractParser> subAttrParser) {
      if (subAttrParser != null && !subAttrParser.isEmpty()) {
         Collections.sort(subAttrParser, PARSER_COMPARATOR);
         int charsBeforeDesc = 25;
         String delimiter = stringPadEnd("\n", charsBeforeDesc, ' ') + "|";

         for (AbstractParser p : subAttrParser) {
            if (p.isUsed()) {
               String pluginParserDetail = String.format(
                  "%-4s %-18s |%s", p.isRequired() ? "[x]" : "[ ]", String.format("%s=\"..\"", p.getName()), p.getDescription().trim()
               );
               String wrapped = StaticHelper.wrapString(pluginParserDetail, delimiter, Constants.UI_CONSOLE_MAX_LINE_LENGTH);
               sb.append(wrapped).append('\n');
            }
         }
      }
   }
}
