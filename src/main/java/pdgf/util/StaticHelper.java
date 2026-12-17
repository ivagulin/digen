package pdgf.util;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.InetAddress;
import java.net.URL;
import java.net.URLConnection;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.sql.Types;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import org.apache.commons.net.ntp.NTPUDPClient;
import org.apache.commons.net.ntp.TimeInfo;
import org.apache.xerces.impl.dv.util.Base64;
import org.pf.joi.Inspector;
import org.w3c.dom.Node;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.io.IOUtil;
import pdgf.common.io.StreamIOUtil;
import pdgf.common.io.resources.CallerClassFinder;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.CycleException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;
import pdgf.plugin.Generator;
import pdgf.plugin.Output;
import pdgf.util.random.PdgfDefaultRandom;

public class StaticHelper {
   public static final String VERSION = Controller.class.getPackage().getImplementationVersion() != null
      ? Controller.class.getPackage().getImplementationVersion()
      : "PDGF 2.5 Dev - non Jar";
   private static String types = "java.sql.Types.";
   private static final long TIMES_1000 = 1000L;
   public static final long TIMES_3600 = 3600L;
   private static final long TIMES_60 = 60L;
   private static final long BYTES_Kibi_MULTIPLIER = 1024L;
   private static final long BYTES_Mibi_MULTIPLIER = 1048576L;
   private static final long BYTES_Gibi_MULTIPLIER = 1073741824L;
   private static final double BYTES_Kibi_MULTIPLIER_d = 1024.0;
   private static final double BYTES_Mibi_MULTIPLIER_d = 1048576.0;
   private static final double BYTES_Gibi_MULTIPLIER_d = 1.0737418E9F;
   StaticHelper.ElementProperty elementPropertyID = new StaticHelper.ElementProperty() {
      @Override
      public String getElementProperty(Element e) {
         return e.getElementID();
      }
   };
   private static int fSAMPLE_SIZE = 100;
   private static long fSLEEP_INTERVAL = 100L;
   private static final String TAB = "  ";
   private static final boolean DEBUG = false;
   private static final char[] DIGITS = new char[]{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};

   public static Integer getSQLType(String text) {
      if (text.contains(".") && text.substring(0, types.length()).equalsIgnoreCase(types)) {
         text = text.substring(types.length(), text.length());
      }

      if (!text.contains(".")) {
         try {
            Field f = Types.class.getField(text);
            return f.getInt(f);
         } catch (IllegalArgumentException var2) {
         } catch (IllegalAccessException var3) {
         } catch (SecurityException var4) {
         } catch (NoSuchFieldException var5) {
         }
      }

      return null;
   }

   public static boolean needSingleQuote(String type) {
      return needSingleQuote(getSQLType(type));
   }

   public static boolean needSingleQuote(int type) {
      switch (type) {
         case -16:
            return true;
         case -15:
            return true;
         case -9:
            return true;
         case -8:
            return false;
         case -7:
            return false;
         case -6:
            return false;
         case -5:
            return false;
         case -4:
            return true;
         case -3:
            return true;
         case -2:
            return true;
         case -1:
            return true;
         case 0:
            return false;
         case 1:
            return true;
         case 2:
            return false;
         case 3:
            return false;
         case 4:
            return false;
         case 5:
            return false;
         case 6:
            return false;
         case 7:
            return false;
         case 8:
            return false;
         case 12:
            return true;
         case 16:
            return true;
         case 70:
            return true;
         case 91:
            return true;
         case 92:
            return true;
         case 93:
            return true;
         case 1111:
            return true;
         case 2000:
            return true;
         case 2001:
            return true;
         case 2002:
            return true;
         case 2003:
            return true;
         case 2004:
            return true;
         case 2005:
            return true;
         case 2006:
            return true;
         case 2009:
            return true;
         case 2011:
            return true;
         default:
            return true;
      }
   }

   public static boolean validateRange(int min, int max, int value) {
      return value >= min && value <= max;
   }

   public static boolean validateRange(long min, long max, long value) {
      return value >= min && value <= max;
   }

   public static boolean validateRange(double min, double max, double value) {
      return !(value < min) && !(value > max);
   }

   public static boolean getXMLNodeTextContentAsBoolean(Node node) throws XmlException {
      String prop = node.getTextContent();
      if (prop != null && !prop.isEmpty()) {
         return prop.charAt(0) == 't' || prop.charAt(0) == '1';
      } else {
         String nodeName = node.getNodeName();
         StringBuilder errMsg = new StringBuilder();
         errMsg.append(XMLUtil.getXmlNodePath(node));
         errMsg.append(" must not be empty. Example: <");
         errMsg.append(nodeName);
         errMsg.append(">1</");
         errMsg.append(nodeName);
         errMsg.append("> or <");
         errMsg.append(nodeName);
         errMsg.append(">true</");
         errMsg.append(nodeName);
         errMsg.append('>');
         throw new XmlException(errMsg.toString());
      }
   }

   public static int getXMLNodeTextContentAsInt(Node node, int max, Element caller) throws XmlException {
      return getXMLNodeTextContentAsInt(node, 1, max, caller);
   }

   public static int getXMLNodeTextContentAsInt(Node node, int min, int max, Element caller) throws XmlException {
      String numberString = node.getTextContent();
      String nodeName = node.getNodeName();
      boolean valid = false;
      Exception ex = null;
      int value = 0;
      if (numberString != null && !numberString.isEmpty()) {
         try {
            value = Integer.parseInt(numberString);
            valid = validateRange(min, max, value);
         } catch (NumberFormatException var11) {
            ex = var11;
         }

         if (!valid) {
            try {
               value = (int)parsePropertiesTerm(numberString, caller, caller.getProject().getXMLProperties());
               valid = validateRange(min, max, value);
            } catch (ParseException var10) {
               ex = var10;
            }
         }
      }

      if (!valid) {
         StringBuilder errMsg = new StringBuilder();
         errMsg.append(XMLUtil.getXmlNodePath(node));
         errMsg.append(" must not be empty and a number between: ");
         errMsg.append(min);
         errMsg.append(" and ");
         errMsg.append(max);
         errMsg.append("\n Value was: ");
         errMsg.append(numberString);
         errMsg.append(" TextValue was:").append(numberString);
         if (ex != null) {
            errMsg.append(". ").append(ex.getMessage());
         }

         throw new XmlException(errMsg.toString());
      } else {
         return value;
      }
   }

   public static long getXMLNodeTextContentAsLong(Node node, Element caller) throws XmlException {
      return getXMLNodeTextContentAsLong(node, Long.MIN_VALUE, Long.MAX_VALUE, caller);
   }

   public static long getXMLNodeTextContentAsLong(Node node, long min, long max, Element caller) throws XmlException {
      String numberString = node.getTextContent();
      String nodeName = node.getNodeName();
      boolean valid = false;
      Exception ex = null;
      long value = 0L;
      if (numberString != null && !numberString.isEmpty()) {
         try {
            value = Long.parseLong(numberString);
            valid = validateRange(min, max, value);
         } catch (NumberFormatException var14) {
            ex = var14;
         }

         if (!valid) {
            try {
               value = (long)parsePropertiesTerm(numberString, caller, caller.getProject().getXMLProperties());
               valid = validateRange(min, max, value);
            } catch (ParseException var13) {
               ex = var13;
            }
         }
      }

      if (!valid) {
         StringBuilder errMsg = new StringBuilder();
         errMsg.append(XMLUtil.getXmlNodePath(node));
         errMsg.append(" must not be empty and a number between: ");
         errMsg.append(min);
         errMsg.append(" and ");
         errMsg.append(max);
         errMsg.append("\n Value was: ");
         errMsg.append(numberString);
         errMsg.append(" TextValue was:").append(numberString);
         if (ex != null) {
            errMsg.append(". ").append(ex.getMessage());
         }

         throw new XmlException(errMsg.toString());
      } else {
         return value;
      }
   }

   public static double getXMLNodeTextContentAsDouble(Node node, Element caller) throws XmlException {
      return getXMLNodeTextContentAsDouble(node, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, caller);
   }

   public static double getXMLNodeTextContentAsDouble(Node node, double min, double max, Element caller) throws XmlException {
      String numberString = node.getTextContent();
      String nodeName = node.getNodeName();
      boolean valid = false;
      Exception ex = null;
      double value = 0.0;
      if (numberString != null && !numberString.isEmpty()) {
         try {
            value = Double.parseDouble(numberString);
            valid = validateRange(min, max, value);
         } catch (NumberFormatException var14) {
            ex = var14;
         }

         if (!valid) {
            try {
               value = parsePropertiesTerm(numberString, caller, caller.getProject().getXMLProperties());
               valid = validateRange(min, max, value);
            } catch (ParseException var13) {
               ex = var13;
            }
         }
      }

      if (!valid) {
         StringBuilder errMsg = new StringBuilder();
         errMsg.append(XMLUtil.getXmlNodePath(node));
         errMsg.append(" must not be empty and a number between: ");
         errMsg.append(min);
         errMsg.append(" and ");
         errMsg.append(max);
         errMsg.append("\n Value was: ");
         errMsg.append(numberString);
         errMsg.append(" TextValue was:").append(numberString);
         if (ex != null) {
            errMsg.append(". ").append(ex.getMessage());
         }

         throw new XmlException(errMsg.toString());
      } else {
         return value;
      }
   }

   public static long getPartitionStart(long count, long partitions, long partitionNumber) {
      assert partitionNumber > 0L;

      return count < partitions ? 1L : count / partitions * (partitionNumber - 1L) + 1L;
   }

   public static long getPartitionStop(long count, long partitions, long partitionNumber) {
      assert partitionNumber > 0L;

      if (partitions != partitionNumber && (count >= partitions || partitions != partitionNumber)) {
         return count < partitions ? 0L : count / partitions * partitionNumber;
      } else {
         return count;
      }
   }

   public static Element getElementByID(Element root, String id) {
      Queue<Element> searchQueue = new ArrayDeque<>();
      Element[] childs = root.getChildren();
      String tmpID = null;
      if (childs != null) {
         for (int i = 0; i < childs.length; i++) {
            if ((tmpID = childs[i].getElementID()) != null && tmpID.equals(id)) {
               return childs[i];
            }

            searchQueue.add(childs[i]);
         }
      }

      while (!searchQueue.isEmpty()) {
         Element current = searchQueue.poll();
         if (current == root) {
            throw new CycleException();
         }

         if ((tmpID = current.getElementID()) != null && tmpID.equals(id)) {
            return current;
         }

         childs = current.getChildren();
         if (childs != null) {
            for (int i = 0; i < childs.length; i++) {
               Element tmp = childs[i];
               if (tmp != null) {
                  searchQueue.add(tmp);
               }
            }
         }
      }

      return null;
   }

   public static Element getElementByAttribute(Element root, String search, StaticHelper.ElementProperty prop) {
      Queue<Element> searchQueue = new ArrayDeque<>();
      Element[] childs = root.getChildren();
      String tmpID = null;
      if (childs != null) {
         for (int i = 0; i < childs.length; i++) {
            if ((tmpID = prop.getElementProperty(childs[i])) != null && tmpID.equals(search)) {
               return childs[i];
            }

            searchQueue.add(childs[i]);
         }
      }

      while (!searchQueue.isEmpty()) {
         Element current = searchQueue.poll();
         if (current == root) {
            throw new CycleException();
         }

         if ((tmpID = prop.getElementProperty(current)) != null && tmpID.equals(search)) {
            return current;
         }

         childs = current.getChildren();
         if (childs != null) {
            for (int i = 0; i < childs.length; i++) {
               Element tmp = childs[i];
               if (tmp != null) {
                  searchQueue.add(tmp);
               }
            }
         }
      }

      return null;
   }

   public static Element getCloneSource(Element e) {
      ArrayList<Integer> elementIDs = new ArrayList<>();
      elementIDs.add(e.getChildID());
      Element tmp = e;

      while ((tmp = tmp.getParent()) != null) {
         elementIDs.add(tmp.getChildID());
      }

      tmp = e.getProject();

      for (int j = elementIDs.size() - 2; j >= 0; j--) {
         tmp = tmp.getChild(elementIDs.get(j));
      }

      return tmp;
   }

   public static final boolean isSubClassOf(Class subClass, Class superclass) {
      return superclass.isAssignableFrom(subClass);
   }

   public static String getPluginClassName(Node node) throws XmlException {
      String nodeName = node.getNodeName();
      int idx = nodeName.indexOf("_".charAt(0));
      return idx >= 0 ? nodeName.substring(idx + 1, nodeName.length()) : XMLUtil.getXmlNodeAttributeValue(node, "name");
   }

   public static Class getPluginSuperClass(String type) {
      Class c;
      if (type.equalsIgnoreCase("all")) {
         c = Element.class;
      } else if (type.equalsIgnoreCase(Generator.class.getSimpleName())) {
         c = Generator.class;
      } else if (type.equalsIgnoreCase(Distribution.class.getSimpleName())) {
         c = Distribution.class;
      } else if (type.equalsIgnoreCase(SchedulerIF.class.getSimpleName())) {
         c = SchedulerIF.class;
      } else if (!type.equalsIgnoreCase(AbstractPDGFRandom.class.getSimpleName()) && !type.equalsIgnoreCase("random")) {
         if (!type.equalsIgnoreCase(Output.class.getSimpleName())) {
            return null;
         }

         c = Output.class;
      } else {
         c = AbstractPDGFRandom.class;
      }

      return c;
   }

   public List<AbstractParser> getElementPluginAttrParsers(Class pluginClass) {
      Element pluginInstance = null;
      if (!pluginClass.isInterface() && !Modifier.isAbstract(pluginClass.getModifiers()) && isSubClassOf(pluginClass, Element.class)) {
         try {
            pluginInstance = (Element)pluginClass.newInstance();
            return pluginInstance.getAttrParserList();
         } catch (InstantiationException var4) {
            var4.printStackTrace();
         } catch (IllegalAccessException var5) {
            var5.printStackTrace();
         }
      }

      return null;
   }

   public List<AbstractParser> getElementPluginNodeParsers(Class pluginClass) {
      Element pluginInstance = null;
      if (!pluginClass.isInterface() && !Modifier.isAbstract(pluginClass.getModifiers()) && isSubClassOf(pluginClass, Element.class)) {
         try {
            pluginInstance = (Element)pluginClass.newInstance();
            return pluginInstance.getNodeParserList();
         } catch (InstantiationException var4) {
            var4.printStackTrace();
         } catch (IllegalAccessException var5) {
            var5.printStackTrace();
         }
      }

      return null;
   }

   public static String getXmlNodePath(Element e) {
      return XMLUtil.getXmlNodePath(e.getXmlNode());
   }

   public static boolean restartApplication(String[] jvmSettings, String[] args, boolean waitForChildExit) throws ConfigurationException {
      String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
      String path = null;
      if (!Constants.JARPACKAGED) {
         throw new ConfigurationException(
            "PDGF is not located within a JAR file. Automatic restart not possible. Please restart manually with recommended JVM settings"
         );
      } else {
         File currentJar = getJarFolder(Controller.class);
         path = currentJar.getPath();
         System.out.println(path);
         ArrayList<String> command = new ArrayList<>();
         command.add(javaBin);

         for (int i = 0; i < jvmSettings.length; i++) {
            command.add(jvmSettings[i]);
         }

         if (Constants.JARPACKAGED) {
            command.add("-jar");
         }

         command.add(path);

         for (int i = 0; i < args.length; i++) {
            command.add(args[i]);
         }

         ProcessBuilder builder = new ProcessBuilder(command);

         try {
            System.out.println("restarting: " + command.toString().replace(',', ' ').replace('[', ' ').replace(']', ' '));
            Process p = builder.start();
            StreamIOUtil.pipeInputToSystem(p);
            StreamIOUtil.pipeInToOut(System.in, p.getOutputStream(), "");
            Controller.getInstance().doNoShellCMD();
            if (waitForChildExit) {
               p.waitFor();
            }

            System.out.println("doQuit:");
            Controller.getInstance().doQuitCMD(true);
         } catch (IOException var8) {
            var8.printStackTrace();
         } catch (InterruptedException var9) {
            var9.printStackTrace();
         }

         return true;
      }
   }

   public static String getExecutionRootFolder(Class clazz) {
      String configured = System.getProperty("pdgf.home");
      if (configured != null && !configured.isEmpty()) {
         return new File(configured).getAbsolutePath();
      }
      File f = getJarFolder(clazz);
      String result;
      if (f.isDirectory()) {
         result = f.getAbsolutePath();
      } else {
         result = f.getParent();
      }

      if (!Constants.JARPACKAGED && (result.endsWith("bin") || result.endsWith("bin" + File.separator))) {
         result = f.getParent();
      }

      if (result == null) {
         ClassLoader cl = clazz.getClassLoader();
         URL u = cl.getResource(".");
         result = IOUtil.urlToFile(u).getAbsolutePath();
      }

      return result;
   }

   public static File getJarFolder(Class clazz) {
      return IOUtil.urlToFile(clazz.getProtectionDomain().getCodeSource().getLocation());
   }

   public static void debugObject(String nameOrDescription, Object o) {
      try {
         Inspector.inspect(nameOrDescription, o);
      } catch (Throwable var3) {
         System.out.println("3rd party internal inspector class is not available in your release. Please use an external debugger.");
      }
   }

   public static int countBytes(Object value) {
      return value == null ? 0 : value.toString().length();
   }

   public static long getMemoryUse() {
      putOutTheGarbage();
      long totalMemory = Runtime.getRuntime().totalMemory();
      putOutTheGarbage();
      long freeMemory = Runtime.getRuntime().freeMemory();
      return totalMemory - freeMemory;
   }

   public static void putOutTheGarbage() {
      collectGarbage();
      collectGarbage();
      collectGarbage();
   }

   public static void collectGarbage() {
      try {
         System.gc();
         Thread.currentThread();
         Thread.sleep(fSLEEP_INTERVAL);
         System.runFinalization();
         Thread.currentThread();
         Thread.sleep(fSLEEP_INTERVAL);
      } catch (InterruptedException var1) {
         var1.printStackTrace();
      }
   }

   public static String getCallerTree(int deepth) {
      return CallerClassFinder.getCallerTree(2, deepth);
   }

   public static String getCallerTree(int offset, int deepth) {
      return CallerClassFinder.getCallerTree(offset + 2, deepth);
   }

   public static double parsePropertiesTerm_old(String term, Map<String, Double> scaleFactors) throws ParseException {
      term = term.replace(" ", "");
      if (term.isEmpty()) {
         throw new ParseException("Unable to parse an empty string", 0);
      } else if (!term.startsWith("+") && !term.startsWith("*") && !term.startsWith("/")) {
         if (!term.endsWith("+") && !term.endsWith("-") && !term.endsWith("*") && !term.endsWith("/")) {
            int termLength = term.length();
            double[] operands = new double[3];
            char[] operators = new char[2];
            int currentOperandIndex = -1;
            int currentOperatorIndex = -1;
            int indexOfLastOperator = -1;
            int bracketLevel = 0;
            boolean negativeNumberAhead = term.startsWith("-");
            boolean isLastCharacter = false;

            for (int i = 0; i < termLength; i++) {
               isLastCharacter = i == termLength - 1;
               if (negativeNumberAhead) {
                  negativeNumberAhead = false;
                  if (isLastCharacter) {
                     throw new ParseException("Term must not end with -", i);
                  }
               } else {
                  char currentChar = term.charAt(i);
                  if (currentChar == '(') {
                     bracketLevel++;
                     if (isLastCharacter) {
                        throw new ParseException("Term must not end with " + currentChar, i);
                     }
                  } else {
                     if (currentChar == ')') {
                        bracketLevel--;
                        if (!isLastCharacter) {
                           continue;
                        }
                     }

                     if (bracketLevel < 0) {
                        throw new ParseException("Too many closing brackets in the term", i);
                     }

                     if (isLastCharacter && bracketLevel != 0) {
                        throw new ParseException("Not enough closing brackets in the term", i);
                     }

                     if (bracketLevel == 0 && (currentChar == '+' || currentChar == '-' || currentChar == '*' || currentChar == '/' || isLastCharacter)) {
                        String termBetweenOperators;
                        if (!isLastCharacter) {
                           termBetweenOperators = term.substring(indexOfLastOperator + 1, i);
                        } else {
                           termBetweenOperators = term.substring(indexOfLastOperator + 1);
                        }

                        char firstCharacterOfOperand = termBetweenOperators.charAt(0);
                        char lastCharacterOfOperand = termBetweenOperators.charAt(termBetweenOperators.length() - 1);
                        double newNumber;
                        if (firstCharacterOfOperand == '(' && lastCharacterOfOperand == ')') {
                           newNumber = parsePropertiesTerm_old(termBetweenOperators.substring(1, termBetweenOperators.length() - 1), scaleFactors);
                        } else if (scaleFactors.containsKey(termBetweenOperators)) {
                           newNumber = scaleFactors.get(termBetweenOperators);
                        } else {
                           if (firstCharacterOfOperand == '(' || lastCharacterOfOperand == ')') {
                              throw new ParseException("Format error while parsing: " + termBetweenOperators + ", begins or ends with bracket", 0);
                           }

                           try {
                              newNumber = Double.parseDouble(termBetweenOperators);
                           } catch (NumberFormatException var26) {
                              throw new ParseException(
                                 "Term element '" + termBetweenOperators + "' is neither an existing propertie nor a number or an operator like: + - * / ( )",
                                 0
                              );
                           }
                        }

                        if (!isLastCharacter) {
                           if (currentOperandIndex == -1 && currentOperatorIndex == -1) {
                              operands[++currentOperandIndex] = newNumber;
                              operators[++currentOperatorIndex] = currentChar;
                           } else {
                              double previousOperand = operands[currentOperandIndex];
                              char previousOperator = operators[currentOperatorIndex];
                              if (previousOperator != '*' && previousOperator != '/') {
                                 if (currentChar != '*' && currentChar != '/') {
                                    if (previousOperator == '+') {
                                       operands[currentOperandIndex] = previousOperand + newNumber;
                                    } else {
                                       operands[currentOperandIndex] = previousOperand - newNumber;
                                    }

                                    operators[currentOperatorIndex] = currentChar;
                                 } else {
                                    operands[++currentOperandIndex] = newNumber;
                                    operators[++currentOperatorIndex] = currentChar;
                                 }
                              } else {
                                 if (previousOperator == '*') {
                                    operands[currentOperandIndex] = previousOperand * newNumber;
                                 } else {
                                    operands[currentOperandIndex] = previousOperand / newNumber;
                                 }

                                 if (currentOperatorIndex > 0 && (currentChar == '+' || currentChar == '-')) {
                                    double firstOperand = operands[currentOperandIndex - 1];
                                    double secondOperand = operands[currentOperandIndex];
                                    char operator = operators[currentOperatorIndex - 1];
                                    if (operator == '+') {
                                       operands[currentOperandIndex - 1] = firstOperand + secondOperand;
                                    } else {
                                       if (operator != '-') {
                                          throw new InternalError("There should be no * or / earlier in the array");
                                       }

                                       operands[currentOperandIndex - 1] = firstOperand - secondOperand;
                                    }

                                    operators[currentOperatorIndex - 1] = currentChar;
                                    currentOperandIndex--;
                                    currentOperatorIndex--;
                                 } else {
                                    operators[currentOperatorIndex] = currentChar;
                                 }
                              }
                           }

                           char nextChar = term.charAt(i + 1);
                           negativeNumberAhead = nextChar == '-';
                           indexOfLastOperator = i;
                        } else if (currentOperandIndex == -1 && currentOperatorIndex == -1) {
                           operands[++currentOperandIndex] = newNumber;
                        } else {
                           if (currentOperandIndex != currentOperatorIndex) {
                              throw new InternalError("At the end of the string, both indexes should be equal");
                           }

                           for (operands[currentOperandIndex + 1] = newNumber; currentOperandIndex >= 0; currentOperatorIndex--) {
                              double firstOperand = operands[currentOperandIndex];
                              double secondOperand = operands[currentOperandIndex + 1];
                              char operator = operators[currentOperatorIndex];
                              switch (operator) {
                                 case '*':
                                    operands[currentOperandIndex] = firstOperand * secondOperand;
                                    break;
                                 case '+':
                                    operands[currentOperandIndex] = firstOperand + secondOperand;
                                 case ',':
                                 case '.':
                                 default:
                                    break;
                                 case '-':
                                    operands[currentOperandIndex] = firstOperand - secondOperand;
                                    break;
                                 case '/':
                                    operands[currentOperandIndex] = firstOperand / secondOperand;
                              }

                              currentOperandIndex--;
                           }
                        }
                     }
                  }
               }
            }

            return operands[0];
         } else {
            throw new ParseException("Term must not end with an operator", 0);
         }
      } else {
         throw new ParseException("Term must not start with an operator", 0);
      }
   }

   public static double parsePropertiesTerm(String term, Element e, Map<String, Double> s) throws ParseException {
      StaticHelper.TermEvaluatorTemplate t = StaticHelper.TermEvaluatorTemplate.instance(term, e);
      return t.evaluate(s);
   }

   public static String stripSingleDollarWrapper(String propName) throws ParseException {
      propName = propName.trim();
      if (!propName.startsWith("${")) {
         return propName;
      } else {
         int from = propName.indexOf("${") + 2;
         int to = propName.indexOf("}", from);
         int errIDX = propName.indexOf(36, to);
         if (errIDX > 0) {
            throw new ParseException("Property contains a second property identifier: '$' at position:" + errIDX + " property:" + propName, errIDX);
         } else {
            return propName.substring(from, to);
         }
      }
   }

   public static String replacePropertiesTermsWithValues(String term, Project p) throws ParseException, XmlException {
      int start = 0;
      int end = 0;
      boolean termStarted = false;
      StringBuilder sb = new StringBuilder();
      int term_length = term.length();

      for (int i = 0; i < term_length; i++) {
         char curChar = term.charAt(i);
         if (curChar == '$' && term.charAt(i + 1) == '{') {
            if (termStarted) {
               throw new ParseException(term, i);
            }

            if (i > start) {
               sb.append(term.substring(start, i));
            }

            start = i + 2;
            i++;
            termStarted = true;
         } else if (curChar == '}' && termStarted) {
            String termName = term.substring(start, i);
            double paramValue = p.getXMLProperty(termName);
            String paramValueJavaString = Double.toString(paramValue);
            sb.append(' ').append(paramValueJavaString).append("d ");
            start = i + 1;
            termStarted = false;
         }
      }

      if (termStarted) {
         throw new ParseException(term, start);
      } else {
         if (start < term_length) {
            sb.append(term.substring(start, term_length));
         }

         return sb.toString();
      }
   }

   public static String stripAllDollarWrapers(String term, String replacePre, String replacePost) throws ParseException {
      int start = 0;
      int end = 0;
      boolean termStarted = false;
      StringBuilder sb = new StringBuilder();
      int term_length = term.length();

      for (int i = 0; i < term_length; i++) {
         char curChar = term.charAt(i);
         if (curChar == '$' && term.charAt(i + 1) == '{') {
            if (termStarted) {
               throw new ParseException(
                  "Second term ${..} started while inside a term (${term1 ... ${  }}). Term nesting not allowed. Position: '"
                     + term.substring(start, i + 1)
                     + "'",
                  i
               );
            }

            if (i > start) {
               sb.append(term.substring(start, i));
            }

            start = i + 2;
            i++;
            termStarted = true;
         } else if (curChar == '}' && termStarted) {
            sb.append(replacePre).append(term.substring(start, i)).append(replacePost);
            start = i + 1;
            termStarted = false;
         }
      }

      if (termStarted) {
         throw new ParseException(term, start);
      } else {
         if (start < term_length) {
            sb.append(term.substring(start, term_length));
         }

         return sb.toString();
      }
   }

   public static String replaceInString(
      String input, String findPreFix, String findPostFix, String replacePrefix, String replacePostfix, StaticHelper.StringTransformer trans
   ) {
      StringBuilder sb = new StringBuilder();
      int pos = 0;
      int findIDX = 0;

      while ((findIDX = input.indexOf(findPreFix, pos)) != -1) {
         int cutStart = findIDX + findPreFix.length();
         int cutEnd = input.indexOf(findPostFix, cutStart);
         if (cutEnd < 0) {
            break;
         }

         String before = input.substring(pos, findIDX);
         String extractPart = input.substring(cutStart, cutEnd);
         sb.append(before);
         sb.append(replacePrefix);
         sb.append(trans == null ? extractPart : trans.transform(extractPart));
         sb.append(replacePostfix);
         pos = cutEnd + findPostFix.length();
      }

      sb.append(input.substring(pos, input.length()));
      return sb.toString();
   }

   private static void addsTerm(String name, String term, Element caller, Map<String, Double> props) throws ParseException {
      double result = parsePropertiesTerm(term, caller, props);
      System.out.println(name + ": " + result);
      props.put(name, result);
   }

   public static String dump(Object o) {
      return dump(o, true);
   }

   public static String dump(Object o, boolean pretty) {
      HashMap<Object, Object> duplicates = new HashMap<>();
      return dump(null, o, duplicates, pretty, 0);
   }

   private static String dump(Object parent, Object o, HashMap<Object, Object> duplicates, boolean prety, int tidx) {
      StringBuilder buffer = new StringBuilder();
      if (duplicates.containsKey(o)) {
         Object dupParent = duplicates.get(o);
         return "--duplicate ref "
            + (dupParent == null ? "" : "see: " + dupParent.getClass().getName() + "@" + Integer.toHexString(dupParent.hashCode()))
            + "--";
      } else {
         duplicates.put(o, parent);
         Class oClass = o.getClass();
         if (oClass.isArray()) {
            buffer.append("Array[").append(Array.getLength(o)).append("]").append("@").append(Integer.toHexString(o.hashCode()));
            buffer.append(":[\n");

            for (int i = 0; i < Array.getLength(o); i++) {
               Object value = Array.get(o, i);
               if (prety) {
                  buffer.setLength(buffer.length() + tidx + 2);
               }

               if (value == null) {
                  buffer.append("NULL");
               } else if (!value.getClass().isPrimitive()
                  && value.getClass() != Long.class
                  && value.getClass() != Integer.class
                  && value.getClass() != Boolean.class
                  && value.getClass() != String.class
                  && value.getClass() != Double.class
                  && value.getClass() != Short.class
                  && value.getClass() != Byte.class) {
                  buffer.append(dump(o, value, duplicates, prety, tidx + 2));
               } else {
                  buffer.append(value);
               }

               buffer.append("\n");
            }

            if (prety) {
               buffer.setLength(buffer.length() + tidx);
            }

            buffer.append("]");
         } else {
            buffer.append("Class: ").append(oClass.getName()).append("@").append(Integer.toHexString(o.hashCode()));
            buffer.append("{\n");

            while (oClass != null) {
               Field[] fields = oClass.getDeclaredFields();

               for (int i = 0; i < fields.length; i++) {
                  if (prety) {
                     buffer.setLength(buffer.length() + tidx + 2);
                  }

                  fields[i].setAccessible(true);
                  buffer.append(fields[i].getName());
                  buffer.append("=");
                  if (Modifier.isTransient(fields[i].getModifiers())) {
                     buffer.append("-TRAINSIENT-");
                  } else {
                     try {
                        Object valuex = fields[i].get(o);
                        if (valuex != null) {
                           if (!valuex.getClass().isPrimitive()
                              && valuex.getClass() != Long.class
                              && valuex.getClass() != String.class
                              && valuex.getClass() != Integer.class
                              && valuex.getClass() != Boolean.class
                              && valuex.getClass() != Double.class
                              && valuex.getClass() != Short.class
                              && valuex.getClass() != Byte.class) {
                              buffer.append(dump(o, valuex, duplicates, prety, tidx + 2));
                           } else {
                              buffer.append(valuex);
                           }
                        }
                     } catch (IllegalAccessException var10) {
                        buffer.append(var10.getMessage());
                     }
                  }

                  buffer.append("\n");
               }

               oClass = oClass.getSuperclass();
            }

            if (prety) {
               buffer.setLength(buffer.length() + tidx);
            }

            buffer.append("}");
         }

         return buffer.toString();
      }
   }

   public static String toString_(Object o) {
      ArrayList<String> result = new ArrayList<>();
      toString(o, o.getClass(), result);
      return o.getClass().getName() + result.toString();
   }

   private static void toString(Object o, Class clazz, List<String> list) {
      Field[] f = clazz.getDeclaredFields();
      AccessibleObject.setAccessible(f, true);

      for (int i = 0; i < f.length; i++) {
         try {
            list.add("\n\t" + f[i].getName() + "=" + f[i].get(o) + "");
         } catch (IllegalAccessException var6) {
            var6.printStackTrace();
         }
      }

      if (clazz.getSuperclass().getSuperclass() != null) {
         toString(o, clazz.getSuperclass(), list);
      }
   }

   public static String printGenStatisticsProject(Project project, boolean printTimings) {
      StringBuilder sb = new StringBuilder();
      int depth = 0;
      Table[] tables = project.getTables();

      for (Table table : tables) {
         printGenStatisticsTable(table, printTimings, sb, depth);
      }

      return sb.toString();
   }

   public static String printGenStatisticsTable(Table table, boolean printTimings) {
      StringBuilder sb = new StringBuilder();
      int depth = 0;
      printGenStatisticsTable(table, printTimings, sb, depth);
      return sb.toString();
   }

   public static void printGenStatisticsTable(Table table, boolean printTimings, StringBuilder sb, int depth) {
      print(sb, "\n");
      tab(sb, depth);
      print(sb, "Table:");
      print(sb, table.getName());
      print(sb, "\n");
      pdgf.core.dbSchema.Field[] fields = table.getFields();

      for (pdgf.core.dbSchema.Field field : fields) {
         print(sb, "\n");
         tab(sb, depth + 1);
         print(sb, "Field:");
         print(sb, field.getName());
         print(sb, "\n");
         Generator rootGen = field.getGenerator();
         if (rootGen != null) {
            printGeneratorStatsAndReferences(rootGen, "", sb, printTimings, depth + 2);
         }
      }
   }

   public static String printGeneratorStatsAndReferences(Generator rootGen, boolean printTimings) {
      StringBuilder sb = new StringBuilder();
      int depth = 0;
      printGeneratorStatsAndReferences(rootGen, "", sb, printTimings, depth);
      return sb.toString();
   }

   public static void printGeneratorStatsAndReferences(Generator rootGen, String prefix, StringBuilder sb, boolean printTimings, int depth) {
      tab(sb, depth);
      print(sb, prefix);
      print(sb, ";");
      print(sb, rootGen.getName());
      print(sb, ";");
      if (rootGen.getElementID() != null && !rootGen.getElementID().isEmpty()) {
         print(sb, "#ID:");
         print(sb, rootGen.getElementID());
      }

      if (printTimings) {
         long[] stats = rootGen.getGenerationStatistics();
         long times = stats[0];
         long executions = stats[1];
         long cacheHits = stats[2];
         long cacheTimes = stats[3];
         print(sb, "; total time;");
         print(sb, NumberUtils.formatNanoTime(times));
         print(sb, "; [");
         print(sb, executions - cacheHits > 0L ? (times - cacheTimes) / (executions - cacheHits) : 0L);
         print(sb, "]ns; inv:;");
         print(sb, executions - cacheHits);
         print(sb, "; cacheTime:;");
         print(sb, NumberUtils.formatNanoTime(cacheTimes));
         print(sb, "; [");
         print(sb, cacheHits > 0L ? cacheTimes / cacheHits : 0L);
         print(sb, "]ns; cacheHits:;");
         print(sb, cacheHits);
         print(sb, "; totalInv:; ");
         print(sb, executions);
         print(sb, "; vals/sec:; ");
         double seconds = ((double)times - cacheTimes) / 1.0E9;
         double valsSec = (executions - cacheHits) / seconds;
         print(sb, (long)valsSec);
      }

      print(sb, "\n");
      boolean hasSubGen = false;
      Element[] childs = rootGen.getChildren();

      for (Element element : childs) {
         if (element instanceof Generator) {
            if (!hasSubGen) {
               hasSubGen = true;
            }

            printGeneratorStatsAndReferences((Generator)element, "SubGen: ", sb, printTimings, depth + 1);
         }
      }

      int refsCount = rootGen.getReferenceCount();
      if (refsCount > 0) {
         for (int i = 0; i < refsCount; i++) {
            try {
               printReference(rootGen.getReference(i), sb, printTimings, depth + 1);
            } catch (XmlException var18) {
               var18.printStackTrace();
            }
         }
      }
   }

   private static void printReference(Reference reference, StringBuilder sb, boolean printTimings, int depth) {
      Generator referencedGen = reference.getReferencedGenerator();
      StringBuilder refString = new StringBuilder("Ref:");
      if (reference.isIntraTupelReference()) {
         print(refString, "(IntraTupel):");
      } else {
         print(refString, reference.getRefTableName());
         print(refString, ":");
      }

      print(refString, reference.getRefFieldName());
      String elementID = referencedGen.getElementID();
      if (elementID != null && !elementID.isEmpty()) {
         print(refString, "#ID:");
         print(refString, elementID);
      }

      print(refString, " ");
      printGeneratorStatsAndReferences(referencedGen, refString.toString(), sb, printTimings, depth);
   }

   private static void print(StringBuilder sb, String string) {
      sb.append(string);
   }

   private static void print(StringBuilder sb, char c) {
      sb.append(c);
   }

   private static void tab(StringBuilder sb, int tabs) {
      for (int i = 0; i < tabs; i++) {
         print(sb, "  ");
      }
   }

   private static void print(StringBuilder sb, int toString) {
      sb.append(toString);
   }

   private static void print(StringBuilder sb, long toString) {
      sb.append(toString);
   }

   public static String a(String a) {
      if (a != null && a.length() != 0) {
         byte[] bytes = Base64.decode(a);

         for (int i = bytes.length - 1; i > 0; i--) {
            bytes[i] = (byte)(bytes[i - 1] ^ bytes[i] ^ 173);
         }

         bytes[0] = (byte)(bytes[0] ^ 89 ^ 173);
         return new String(bytes);
      } else {
         return a;
      }
   }

   public static final String d(String e) {
      byte[] in = IOUtil.fromBase64(e);
      byte[] ks = new byte[in.length + 8];
      new PdgfDefaultRandom(((ByteBuffer)((Buffer)ByteBuffer.allocate(8).put(in, in.length - 8, 8)).flip()).getLong()).nextBytes(ks);

      for (int i = 0; i < in.length; i++) {
         ks[i] ^= in[i];
      }

      return new String(ks, 0, in.length - 8);
   }

   public static void main(String[] args) throws ParseException {
   }

   public static String toHexString(byte[] bytes) {
      char[] hexChars = new char[bytes.length * 2];
      byteArrayToHexChars(bytes, hexChars, 0);
      return new String(hexChars);
   }

   public static int byteArrayToHexChars(byte[] bytes, char[] buf, int bufferPosition) {
      for (byte b : bytes) {
         buf[bufferPosition++] = DIGITS[(b & 240) >> 4];
         buf[bufferPosition++] = DIGITS[b & 15];
      }

      return bufferPosition;
   }

   public static byte[] hexStringToByteArray(String s) {
      int offset = s.startsWith("0x") ? 2 : 0;
      int len = s.length() - offset;
      byte[] data = new byte[len / 2];

      for (int i = offset; i < len; i += 2) {
         data[i / 2] = (byte)((Character.digit(s.charAt(i), 16) << 4) + Character.digit(s.charAt(i + 1), 16));
      }

      return data;
   }

   public static long computeDate(long timestamp, int field, int value) {
      Calendar cal = Calendar.getInstance();
      cal.setTimeInMillis(timestamp);
      cal.add(field, value);
      return cal.getTimeInMillis();
   }

   public static <T extends Element> T getParentElement(Class<T> type, Element start) {
      Element e = start;

      while (!type.isAssignableFrom(e.getClass()) && e != null) {
         e = e.getParent();
      }

      return (T)(e == null ? null : e);
   }

   public static String wrapString(String s, String deliminator, int length) {
      if (s == null) {
         return s;
      } else {
         String result = "";
         int lastdelimPos = 0;
         String[] tokens = s.split(" ", -1);
         int i = 0;

         while (i < tokens.length) {
            if (result.length() - lastdelimPos + tokens[i].length() > length) {
               lastdelimPos = result.length() + 1;
               result = result + deliminator + tokens[i++];
            } else {
               result = result + (result.isEmpty() ? " " : " ") + tokens[i++].trim();
            }
         }

         return result;
      }
   }

   public static String toJavaSourcBinaryArray(byte[] byteArray) {
      StringBuilder buf = new StringBuilder();
      int lastIDX = byteArray.length - 1;
      int i = 0;

      while (true) {
         byte b = byteArray[i];
         if (b < 0) {
            buf.append("(byte)");
         }

         buf.append("0x");
         buf.append(DIGITS[(b & 240) >> 4]);
         buf.append(DIGITS[b & 15]);
         if (i == lastIDX) {
            return buf.toString();
         }

         buf.append(',');
         i++;
      }
   }

   public static long httpTimeServerTimeStamp(String address, int timeout) throws Exception {
      URL obj = new URL(address);
      URLConnection conn = obj.openConnection();
      conn.setConnectTimeout(timeout);
      conn.setReadTimeout(timeout);
      String date = conn.getHeaderField("Date");
      if (date != null && !date.isEmpty()) {
         SimpleDateFormat format = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US);
         Date d = format.parse(date);
         return d.getTime();
      } else {
         return -1L;
      }
   }

   public static long ntpTimeServerTimeStamp(String address, int timeout) throws Exception {
      NTPUDPClient timeClient = new NTPUDPClient();
      timeClient.setDefaultTimeout(timeout);
      TimeInfo timeInfo = timeClient.getTime(InetAddress.getByName(address));
      return timeInfo.getMessage().getTransmitTimeStamp().getTime();
   }

   public interface ElementProperty {
      String getElementProperty(Element var1);
   }

   public interface StringTransformer {
      Object transform(String var1);
   }

   public abstract static class TermEvaluatorTemplate {
      private Element parent;

      public static StaticHelper.TermEvaluatorTemplate instance(String term, Element parent) throws ParseException {
         StringBuilder sb = new StringBuilder();
         sb.append("public double evaluate(java.util.Map s) throws " + ParseException.class.getName() + " {");
         sb.append("\n");
         sb.append("double result = ");
         sb.append(StaticHelper.stripAllDollarWrapers(term, " getProperty(s, \"", "\").doubleValue() "));
         sb.append(";\nreturn result;\n}");

         try {
            StaticHelper.TermEvaluatorTemplate t = CompileableTemplateFactory.instance()
               .getTemplateClass("prop_", new String[]{sb.toString()}, StaticHelper.TermEvaluatorTemplate.class, new Class[0]);
            t.parent = parent;
            return t;
         } catch (Throwable var4) {
            throw new ParseException(
               var4.getClass().getSimpleName()
                  + " "
                  + var4.getMessage()
                  + ". \nOccoured at attempt to parse term:\n"
                  + term
                  + "\n\nDebugHelper:\n=======\n"
                  + sb.toString(),
               0
            );
         }
      }

      public abstract double evaluate(Map<String, Double> var1) throws ParseException;

      public Double getProperty(Map<String, Double> s, String name) throws ParseException {
         if (s == null) {
            throw new ParseException("Property map is null", 0);
         } else {
            Double result = s.get(name);
            if (result == null) {
               throw new ParseException("Property '" + name + "' does not exist", 0);
            } else {
               return result;
            }
         }
      }

      public Element getParent() {
         return this.parent;
      }

      public Generator getParentGenerator() {
         return StaticHelper.getParentElement(Generator.class, this.parent);
      }

      public pdgf.core.dbSchema.Field getParentField() {
         return StaticHelper.getParentElement(pdgf.core.dbSchema.Field.class, this.parent);
      }

      public Table getParentTable() {
         return StaticHelper.getParentElement(Table.class, this.parent);
      }

      public Project getParentProject() {
         return this.parent == null ? null : this.parent.getProject();
      }
   }
}
