package pdgf.util.xml;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.Charset;
import java.util.Stack;

public class MigrateSchemaXml_v2_to_v3 {
   private static final String OLD_TAG_NAME = "generator";
   private static final String NEW_GENERATOR_PREFIX_END = "</gen_";
   private static final String NEW_GENERATOR_PREFIX = "<gen_";
   private static String nameTag = "name=\"";

   public static void main(String[] args) throws IOException {
      if (args != null && args.length >= 1) {
         File srcFile = new File(args[0]);
         File destFile = new File(args[0] + "_v3.xml");
         System.out.println("Proccessing File: " + srcFile.getAbsolutePath());
         System.out.println("Transform all <generator name=\"aName\"></generator> nodes to: <gen_aName></gen_aName>");
         System.out.println("write transformed schema to: " + destFile.getAbsolutePath() + "\n\n");
         Stack<String> endNodeStack = new Stack<>();
         BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(srcFile), Charset.forName("UTF-8")));
         BufferedWriter out = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(destFile), Charset.forName("UTF-8")));
         StringBuilder buf = new StringBuilder();

         String line;
         while ((line = in.readLine()) != null) {
            int startIDX;
            if ((startIDX = line.indexOf("<generator ")) >= 0) {
               int endIDX = line.indexOf(">", startIDX) + 1;
               if (endIDX < 0) {
                  throw new IllegalArgumentException();
               }

               String generatorNodeAsString = line.substring(startIDX, endIDX);
               String generatorName = extractGeneratorName(generatorNodeAsString);
               String otherAttributes = "";
               int count = numberOfDoubleTicks(generatorNodeAsString);
               if (count > 2) {
                  String[] parts = line.split(" ");

                  for (int i = 1; i < parts.length; i++) {
                     if (!parts[i].startsWith("name=\"")) {
                        otherAttributes = otherAttributes + " " + extractAttribute(parts[i]);
                     }
                  }
               }

               if (generatorNodeAsString.charAt(generatorNodeAsString.length() - 2) == '/') {
                  buf.append(line.replace(generatorNodeAsString, getNewGeneratorTagSimple(generatorName, otherAttributes))).append('\n');
               } else {
                  buf.append(line.replace(generatorNodeAsString, getNewGeneratorStartTag(generatorName, otherAttributes))).append('\n');
                  endNodeStack.push(getNewGeneratorEndTag(generatorName));
               }
            } else if (line.indexOf("</generator>") >= 0) {
               buf.append(line.replace("</generator>", endNodeStack.pop())).append('\n');
            } else {
               buf.append(line).append('\n');
            }
         }

         out.write(buf.toString());
         out.close();
         in.close();
         System.out.println("Done");
      } else {
         System.out.println("Missing argument: <schema file to transform>");
      }
   }

   private static String extractAttribute(String string) {
      return string.substring(0, string.lastIndexOf(34) + 1);
   }

   protected static int numberOfDoubleTicks(String generatorNodeTag) {
      int count = 0;

      for (int i = 0; i < generatorNodeTag.length(); i++) {
         if (generatorNodeTag.charAt(i) == '"') {
            count++;
         }
      }

      return count;
   }

   private static String extractGeneratorName(String generatorNodeTag) {
      int startIDX = generatorNodeTag.indexOf(nameTag) + nameTag.length();
      int endIDX = generatorNodeTag.indexOf(34, startIDX);
      return generatorNodeTag.substring(startIDX, endIDX);
   }

   private static String getNewGeneratorStartTag(String generatorName, String otherAttributes) {
      return "<gen_" + generatorName + otherAttributes + ">";
   }

   private static String getNewGeneratorTagSimple(String generatorName, String otherAttributes) {
      return "<gen_" + generatorName + otherAttributes + "/>";
   }

   private static String getNewGeneratorEndTag(String generatorNodeTag) {
      return "</gen_" + generatorNodeTag + ">";
   }
}
