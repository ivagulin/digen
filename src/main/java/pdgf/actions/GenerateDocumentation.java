package pdgf.actions;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import pdgf.common.io.IOUtil;
import pdgf.common.io.resources.ResourceManager;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.parser.AbstractParser;
import pdgf.generator.IdGenerator;
import pdgf.plugin.PDGFPlugin;
import pdgf.util.Constants;

public class GenerateDocumentation extends Action {
   public GenerateDocumentation() {
      super(
         "makePluginDocumentation",
         "gd",
         "",
         "Creates a LaTeX file containing a detailed documentation of all PDGF plugins. Use pdflatex to generate a PDF document from this output.",
         0,
         0
      );
   }

   @Override
   public void execute(String[] tokens) throws ActionRunPreconditionException, Exception {
      GenerateDocumentation.LatexPluginVisitor lpv = new GenerateDocumentation.LatexPluginVisitor();
      lpv.makeDocumentation();
   }

   public class LatexPluginVisitor implements GenerateDocumentation.PluginVisitor {
      private final HashMap<String, String> escape = new HashMap<String, String>() {
         {
            this.put("\\", "\\textbackslash{}");
            this.put("{", "\\{");
            this.put("}", "\\}");
            this.put("\n", "\\newline ");
            this.put("#", "\\#");
            this.put("$", "\\$");
            this.put("%", "\\%");
            this.put("&", "\\&");
            this.put("^", "\\textasciicircum{}");
            this.put("_", "\\_");
            this.put("~", "\\textasciitilde{}");
            this.put("|", "\\textbar{}");
            this.put("'", "\\texttt{\\textquotesingle}");
            this.put("\u0000", "");
         }
      };
      private final Pattern replacePattern = Pattern.compile(this.makePattern(this.escape));
      StringBuilder sb = new StringBuilder();
      public static final String TABLE_COL_PREFIX = "";
      public static final String TABLE_DELIM = " & ";
      public static final String TABLE_LINE_END = " \\\\ \\hline \n";

      private String makePattern(HashMap<String, String> escape2) {
         StringBuilder sb = new StringBuilder();

         for (Entry<String, String> e : escape2.entrySet()) {
            sb.append(Pattern.quote(e.getKey())).append('|');
         }

         sb.setLength(sb.length() - 1);
         return sb.toString();
      }

      private String sanetizeText(String input) {
         Matcher m = this.replacePattern.matcher(input);
         StringBuffer sb = new StringBuffer();

         while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(this.escape.get(m.group())));
         }

         m.appendTail(sb);
         return sb.toString();
      }

      public void makeDocumentation() {
         this.appendUnescaped(this.texHeader());
         this.printSection("PDGF Plugins", "pdgfPlugins");
         Class superClass = PDGFPlugin.class;
         List<Class> plugins = ListPluginsAction.getPlugins(superClass);
         Collections.sort(plugins, new Comparator<Class>() {
            public int compare(Class o1, Class o2) {
               return o1.getName().compareTo(o2.getName());
            }
         });

         for (int i = 0; i < plugins.size(); i++) {
            try {
               this.appendUnescaped("\n\n%%% Plugin " + (i + 1) + "/" + plugins.size() + " %%%\n");
               Class plugin = ListPluginsAction.getPluginAtListPosition(i, plugins);
               GenerateDocumentation.PluginDetails.visit(plugin, this);
            } catch (Throwable var7) {
               var7.printStackTrace();
            }
         }

         this.appendUnescaped(this.texFooter());

         try {
            ResourceManager.instance();
            String root = ResourceManager.getExecutionRootFolder(GenerateDocumentation.class);
            File f = IOUtil.newFile(new File(root), "documents/pdgf-plugin-documentation.tex");
            BufferedWriter fw = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), "UTF-8"));
            fw.write(this.toString());
            fw.close();
            System.out.println("Finished generating documentation: " + f.getAbsolutePath());
         } catch (IOException var6) {
            var6.printStackTrace();
         }
      }

      public void printXMLListingHeader(String caption, String label) {
         this.sb
            .append("\n\\lstset{language=XML,upquote=true, showstringspaces=false}\r\n")
            .append("\\begin{lstlisting}[basicstyle=\\footnotesize, captionpos=b, caption=")
            .append(caption)
            .append(", label=lst:")
            .append(label)
            .append("]\n");
      }

      public void printXMLListingFooter() {
         this.sb.append("\n\\end{lstlisting}\n");
      }

      @Override
      public String toString() {
         return this.sb.toString();
      }

      public void appendUnescaped(String s) {
         this.sb.append(s);
      }

      public void appendEscaped(String s) {
         this.sb.append(s);
      }

      private void printTabs(int tabs, StringBuilder sb) {
         for (int i = 0; i < tabs; i++) {
            sb.append(' ');
         }
      }

      public String texHeader() {
         return "\\documentclass{article}\r\n \r\n\\usepackage{hyperref}\r\n\\usepackage{paralist}\r\n\\usepackage[utf8]{inputenc}\r\n\\usepackage[margin=0.5in]{geometry}\r\n\\usepackage{upquote}\r\n\\usepackage{textcomp}\r\n\\usepackage{array}\r\n\\usepackage{longtable}\r\n\\usepackage{graphicx}\r\n%\\usepackage{graphics}\r\n% \\usepackage{epsfig}\r\n\\usepackage{epstopdf}\r\n\\usepackage{float}\r\n\\usepackage{url}\r\n\\usepackage{color} % Zum Anzeigen der Farbe\r\n\\definecolor{StringColor}{rgb}{0.1,0.55,0.1} \r\n%\\usepackage[hypertexnames=false,breaklinks=true,pdfpagelabels=false]{hyperref}\r\n\\usepackage{amsmath}\r\n\\usepackage{amssymb}\r\n\\usepackage{listings} % Zum Anzeigen von Quelltexten mit Syntax-Highlighting\r\n\r\n\\lstdefinelanguage{XML}\r\n{\r\n  morestring=[b]\",\r\n  morestring=[s]{>}{<},\r\n  morecomment=[s]{<?}{?>},\r\n  morekeywords={xmlns,version,type}% list your attributes here\r\n}\r\n\\lstset{ %\r\nbasicstyle=\\scriptsize\\color{black}\\tt,   % the size of the fonts that are used for the code\r\nkeywordstyle=\\color{blue},     % color of keywords\r\nstringstyle=\\color{StringColor},         % color of strings\r\nframe=single,                  % adds a frame around the code\r\nbreaklines=true,                 % sets automatic line breaking\r\nbreakatwhitespace=true\r\n}\r\n\\makeindex %must be before \"begin{document}\r\n \r\n\\begin{document}\r\n\\begin{titlepage}\r\n\\thispagestyle{empty}\r\n\\enlargethispage{3cm}\r\n%\r\n%%%%%% Two collumn head line %%%%%%%%%%%%%%%%%%\r\n\\vspace*{-1cm}\\noindent%\r\n\\noindent\r\n%%% Left column\r\n\\begin{minipage}{0.5\\textwidth}% adapt widths of minipages to your needs\r\n\\includegraphics*[width=7cm]{bankmarkLogoEPS}\r\n\\end{minipage}%\r\n\\hfill%\r\n%%% Right column\r\n\\begin{minipage}{0.4\\textwidth}\r\n\\raggedright\r\nbankmark UG (haftungsbeschränkt) \\\\\r\nBahnhofstrasse 10  \\textbar{}  94032 Passau  \\textbar{}  Deutschland\\\\\r\nwww.bankmark.de  \\textbar{}  info@bankmark.de\\\\\r\nT  +49  851 205 490 490  \\textbar{}  F +49  851 205 490 499\\\\\r\n\\end{minipage}\r\n\r\n\r\n\\vspace{5cm}\r\n%%%%%%%%% TITLE %%%%%%%%%%%%%%%%%%%%%%%\r\n%\\vfill{}\r\n\\begin{center}\r\n\\Huge\\textbf{PDGF}\\\\\r\n\\huge -Plugin Documentation-\\\\\r\n\\normalsize for "
            + this.sanetizeText(Constants.VERSION)
            + " \\today \\\\\r\n"
            + "\r\n"
            + "%Big logo in page center\r\n"
            + "%\\vspace{3cm}\r\n"
            + "%\\includegraphics*[width=8cm]{bankmarkLogoEPS}\r\n"
            + "\r\n"
            + "%%%%%%%%% Additonal information %%%%%%%%%%%%%%%%%%%%%%%\r\n"
            + "\\vspace{3cm}\r\n"
            + "All information in this document and its appendices are property of bankmark.\\\\ bankmark requires that these documents will be kept confidential and will not be disclosed to third parties. \\\\\r\n"
            + "\r\n"
            + "\\end{center}\r\n"
            + "\r\n"
            + "\r\n"
            + "%%%%%%%%%% Footer %%%%%%%%%%%%%%%%%%%%\r\n"
            + "\\vspace{12cm}\r\n"
            + "\\noindent\r\n"
            + "\\begin{minipage}[b]{1\\columnwidth}%\r\n"
            + "\\begin{center}\r\n"
            + "\\tiny\r\n"
            + "Amtsgericht Passau  \\textbar{}  HRB 8844  \\textbar{}  Geschäftsführer: Dr. Tilmann Rabl, Manuel Danisch  \\textbar{}  St.Nr.: 153/122/00705  \\textbar{}  USt.-IdNr.: DE290483205 \\\\\r\n"
            + "Commerzbank AG Passau  \\textbar{}  Konto 62 65 06 000  \\textbar{}  BLZ 740 400 82  \\textbar{}  IBAN DE81 7404 0082 0626 5060 00  \\textbar{}  BIC COBADEFFXXX\r\n"
            + "\\end{center}\r\n"
            + "\\end{minipage}%\r\n"
            + "\r\n"
            + "\r\n"
            + "\\end{titlepage}\r\n"
            + "\\clearpage"
            + "\r\n"
            + "\r\n"
            + "\\setcounter{tocdepth}{2}\r\n"
            + "\\tableofcontents\r\n"
            + "\r\n"
            + "\\cleardoublepage ";
      }

      public String texFooter() {
         return "\n\\end{document}\n";
      }

      private void printSection(String name, String label) {
         this.sb.append("\n\n%%%%%%%%%%%%%%%%%%%%%%%% section %%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%\n");
         this.sb.append("\\section {" + this.sanetizeText(name) + "}\\label{sec:" + label + "}\n");
      }

      private void printSubSection(String name, String label) {
         this.sb.append("\n\n%%%%%%%%%%%%%%%%%%%%%%%% sub-section %%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%\n");
         this.sb.append("\\subsection {" + this.sanetizeText(name) + "}\\label{subsec:" + label + "}\n");
      }

      private void printSubSubSection(String name, String label) {
         this.sb.append("\n\n%%%%%%%%%%%%%%%%%%%%%%%% sub-sub-section %%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%%\n");
         this.sb.append("\\subsubsection {" + this.sanetizeText(name) + "}\\label{subsubsec:" + label + "}\n");
      }

      @Override
      public boolean pluginBefore(Class pluginClass, int hirachyLvl) {
         return true;
      }

      @Override
      public void pluginAfter(Class pluginClass, int hirachyLvl) {
      }

      @Override
      public boolean elementPluginBefore(Element c, int hirachyLvl) {
         String pluginName = c.getClass().getName();
         this.printSubSection(pluginName, pluginName);
         this.sb.append(this.sanetizeText(c.getDescription())).append("\n");
         return true;
      }

      @Override
      public void elementPluginAfter(Element c, int hirachyLvl) {
         String pluginName = c.getClass().getName();
         this.printSubSubSection("XML-Example", pluginName + "_XMLExample");
         this.printXMLListingHeader("XML example with all options", pluginName + "_XMLExample");
         StringBuilder xmlTemplate = new StringBuilder();
         PluginDetailAction.printXMLTemplate(c, xmlTemplate, 0);
         this.sb.append(xmlTemplate.toString());
         this.printXMLListingFooter();
         this.sb.append("\n");
      }

      @Override
      public boolean elementPluginAttributesBefore(Element c, List<AbstractParser> list, int hirachyLvl) {
         String pluginName = c.getClass().getName();
         this.printSubSubSection("Attributes", pluginName + "_Attributes");
         this.sb
            .append("\t\\begin{center}\n")
            .append(
               "\t\t\\begin{longtable}{|>{\\hspace{0pt}}p{2cm} |>{\\hspace{0pt}}p{0.5cm} |>{\\hspace{0pt}}p{1.0cm} |>{\\hspace{0pt}}p{9cm} |>{\\hspace{0pt}}p{5cm} |} \n"
            )
            .append("\t\t\\hline \n")
            .append("\t\tName &Req.&Min/Max count& Description & Values ")
            .append(" \\\\ \\hline \n");
         return true;
      }

      @Override
      public void elementPluginAttribute(Element c, AbstractParser parser, int hirachyLvl) {
         if (parser.isUsed() && (!c.getNodeTagName().equals("gen") || !parser.getName().equals("name"))) {
            this.sb
               .append("\t\t")
               .append("")
               .append(this.sanetizeText(parser.getName()))
               .append(" & ")
               .append("")
               .append(parser.isRequired() ? "x" : "")
               .append(" & ")
               .append("")
               .append(parser.getMinRequiredExecutions())
               .append("/")
               .append(parser.getMaxRequiredExecutions() == Integer.MAX_VALUE ? "Int.max" : parser.getMaxRequiredExecutions())
               .append(" & ")
               .append("")
               .append(this.sanetizeText(parser.getDescription()))
               .append(" & ")
               .append("")
               .append(this.printValues(parser.getAllowedValues()))
               .append(" \\\\ \\hline \n");
         }
      }

      private String printValues(String[] allowedValues) {
         StringBuilder sb = new StringBuilder();
         if (allowedValues != null && allowedValues.length > 0) {
            int i = 0;

            while (true) {
               sb.append(this.sanetizeText(allowedValues[i]));
               if (i == allowedValues.length - 1) {
                  return sb.toString();
               }

               sb.append("\\newline ");
               i++;
            }
         } else {
            return "";
         }
      }

      @Override
      public void elementPluginAttributesAfter(Element c, List<AbstractParser> list, int hirachyLvl) {
         this.sb.append("\t\t\\end{longtable}\n").append("\t\\end{center}\n");
      }

      @Override
      public boolean elementPluginNodesBefore(Element c, List<AbstractParser> list, int hirachyLvl) {
         String pluginName = c.getClass().getName();
         this.printSubSubSection("Nodes", pluginName + "_Nodes");
         this.sb
            .append("\t\\begin{center}\n")
            .append(
               "\t\t\\begin{longtable}{|>{\\hspace{0pt}}p{2cm} |>{\\hspace{0pt}}p{0.5cm} |>{\\hspace{0pt}}p{1.0cm} |>{\\hspace{0pt}}p{9cm} |>{\\hspace{0pt}}p{5cm} |} \n"
            )
            .append("\t\t\\hline \n")
            .append("\t\tName &Req.&Min/Max count& Description & Values ")
            .append(" \\\\ \\hline \n");
         return true;
      }

      @Override
      public void elementPluginNodesAfter(Element c, List<AbstractParser> list, int hirachyLvl) {
         this.sb.append("\t\t\\end{longtable}\n").append("\t\\end{center}\n");
      }

      @Override
      public boolean elementPluginNodeStart(Element c, AbstractParser parser, int hirachyLvl) {
         if (parser.isUsed()) {
            this.sb
               .append("\t\t")
               .append("")
               .append(this.sanetizeText(parser.getName()))
               .append(" & ")
               .append("")
               .append(parser.isRequired() ? "x" : "")
               .append(" & ")
               .append("")
               .append(parser.getMinRequiredExecutions())
               .append("/")
               .append(parser.getMaxRequiredExecutions() == Integer.MAX_VALUE ? "Int.max" : parser.getMaxRequiredExecutions())
               .append(" & ")
               .append("")
               .append(this.sanetizeText(parser.getDescription()))
               .append(" & ")
               .append("");
            if (parser.getName().equals("gen")) {
               this.sb
                  .append(
                     "Allowed values are: a Generator-plugin names. \\newline e.g.: "
                        + IdGenerator.class.getSimpleName()
                        + " \\newline or its full name: "
                        + IdGenerator.class.getName()
                  );
            } else {
               this.sb.append(this.printValues(parser.getAllowedValues()));
            }

            this.sb.append(" \\\\ \\hline \n");
         }

         return true;
      }

      @Override
      public void elementPluginNodeEnd(Element c, AbstractParser node, int hirachyLvl) {
      }

      @Override
      public boolean elementPluginSubAttributesBefore(Element c, AbstractParser parrent, List<AbstractParser> attr, int hirachyLvl) {
         return true;
      }

      @Override
      public void elementPluginSubAttributesAfter(Element c, AbstractParser parrent, List<AbstractParser> attr, int hirachyLvl) {
      }

      @Override
      public void elementPluginSubAttribute(Element c, AbstractParser parrent, AbstractParser attr, int hirachyLvl) {
      }

      @Override
      public boolean elementPluginSubNodesBefore(Element c, AbstractParser parrent, List<AbstractParser> nodes, int hirachyLvl) {
         return true;
      }

      @Override
      public void elementPluginSubNodesAfter(Element c, AbstractParser parrent, List<AbstractParser> nodes, int hirachyLvl) {
      }

      @Override
      public boolean elementPluginSubNodeStart(Element c, AbstractParser parrent, AbstractParser node, int hirachyLvl) {
         return true;
      }

      @Override
      public void elementPluginSubNodeEnd(Element c, AbstractParser parrent, AbstractParser node, int hirachyLvl) {
      }
   }

   public static class PluginDetails {
      public static void visit(Class pluginClass, GenerateDocumentation.PluginVisitor v) {
         int hirachyLvl = 0;
         if (v.pluginBefore(pluginClass, hirachyLvl)) {
            try {
               if (!Element.class.isAssignableFrom(pluginClass) || Modifier.isAbstract(pluginClass.getModifiers())) {
                  return;
               }

               Element pluginInstance = (Element)pluginClass.newInstance();
               if (v.elementPluginBefore(pluginInstance, hirachyLvl)) {
                  List<AbstractParser> subAttrParser = pluginInstance.getAttrParserList();
                  if (v.elementPluginAttributesBefore(pluginInstance, subAttrParser, hirachyLvl + 1)) {
                     for (int i = 0; i < subAttrParser.size(); i++) {
                        v.elementPluginAttribute(pluginInstance, subAttrParser.get(i), hirachyLvl + 2);
                     }

                     v.elementPluginAttributesAfter(pluginInstance, subAttrParser, hirachyLvl + 1);
                  }

                  List<AbstractParser> subParser = pluginInstance.getNodeParserList();
                  if (v.elementPluginNodesBefore(pluginInstance, subParser, hirachyLvl + 1)) {
                     for (int i = 0; i < subParser.size(); i++) {
                        if (v.elementPluginNodeStart(pluginInstance, subParser.get(i), hirachyLvl)) {
                           pluginNodeDetails(pluginInstance, subParser.get(i), hirachyLvl + 2, v);
                           v.elementPluginNodeEnd(pluginInstance, subParser.get(i), hirachyLvl);
                        }
                     }

                     v.elementPluginNodesAfter(pluginInstance, subAttrParser, hirachyLvl + 1);
                  }

                  v.elementPluginAfter(pluginInstance, hirachyLvl);
               }
            } catch (InstantiationException var7) {
               var7.printStackTrace();
            } catch (IllegalAccessException var8) {
               var8.printStackTrace();
            }
         }
      }

      private static void pluginNodeDetails(Element c, AbstractParser parrent, int hirachyLvl, GenerateDocumentation.PluginVisitor v) {
         List<AbstractParser> subAttrParser = parrent.getSubAttrParserList();
         if (v.elementPluginSubAttributesBefore(c, parrent, subAttrParser, hirachyLvl)) {
            for (int i = 0; i < subAttrParser.size(); i++) {
               v.elementPluginSubAttribute(c, parrent, subAttrParser.get(i), hirachyLvl);
            }

            v.elementPluginSubAttributesAfter(c, parrent, subAttrParser, hirachyLvl);
         }

         List<AbstractParser> subParser = parrent.getSubNodeParserList();
         if (v.elementPluginSubNodesBefore(c, parrent, subParser, hirachyLvl)) {
            for (int i = 0; i < subParser.size(); i++) {
               AbstractParser child = subParser.get(i);
               if (v.elementPluginSubNodeStart(c, parrent, child, hirachyLvl)) {
                  pluginNodeDetails(c, child, hirachyLvl + 1, v);
                  v.elementPluginSubNodeEnd(c, parrent, child, hirachyLvl);
               }
            }

            v.elementPluginSubNodesAfter(c, parrent, subParser, hirachyLvl);
         }
      }
   }

   public interface PluginVisitor {
      boolean pluginBefore(Class var1, int var2);

      void elementPluginAfter(Element var1, int var2);

      void pluginAfter(Class var1, int var2);

      boolean elementPluginBefore(Element var1, int var2);

      boolean elementPluginAttributesBefore(Element var1, List<AbstractParser> var2, int var3);

      void elementPluginAttributesAfter(Element var1, List<AbstractParser> var2, int var3);

      boolean elementPluginNodesBefore(Element var1, List<AbstractParser> var2, int var3);

      void elementPluginNodesAfter(Element var1, List<AbstractParser> var2, int var3);

      void elementPluginAttribute(Element var1, AbstractParser var2, int var3);

      boolean elementPluginNodeStart(Element var1, AbstractParser var2, int var3);

      void elementPluginNodeEnd(Element var1, AbstractParser var2, int var3);

      boolean elementPluginSubAttributesBefore(Element var1, AbstractParser var2, List<AbstractParser> var3, int var4);

      void elementPluginSubAttributesAfter(Element var1, AbstractParser var2, List<AbstractParser> var3, int var4);

      void elementPluginSubAttribute(Element var1, AbstractParser var2, AbstractParser var3, int var4);

      boolean elementPluginSubNodesBefore(Element var1, AbstractParser var2, List<AbstractParser> var3, int var4);

      void elementPluginSubNodesAfter(Element var1, AbstractParser var2, List<AbstractParser> var3, int var4);

      boolean elementPluginSubNodeStart(Element var1, AbstractParser var2, AbstractParser var3, int var4);

      void elementPluginSubNodeEnd(Element var1, AbstractParser var2, AbstractParser var3, int var4);
   }
}
