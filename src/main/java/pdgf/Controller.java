package pdgf;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileDescriptor;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.lang.management.ManagementPermission;
import java.lang.management.RuntimeMXBean;
import java.lang.reflect.Method;
import java.lang.reflect.ReflectPermission;
import java.net.InetAddress;
import java.net.URL;
import java.security.Permission;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Observable;
import java.util.PropertyPermission;
import java.util.Set;
import java.util.Map.Entry;
import javax.management.MBeanPermission;
import javax.management.MBeanServerPermission;
import javax.management.MBeanTrustPermission;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import pdgf.actions.Action;
import pdgf.actions.ActionFactory;
import pdgf.actions.ActionPrioritySortObject;
import pdgf.actions.LicenseAction;
import pdgf.actions.StopAction;
import pdgf.common.PDGFProperties;
import pdgf.common.events.GenerationEvent;
import pdgf.common.io.resources.ResourceManager;
import pdgf.common.jmx.PDGFDebugger;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;
import pdgf.util.io.messaging.Log4JObserverableAppender;
import pdgf.util.io.messaging.MyObserver;
import pdgf.util.io.messaging.MyObserverable;
import pdgf.util.random.PdgfDefaultRandom;
import pdgf.util.text.PseudoTextGenerator;
import pdgf.util.text.suggest.MySpellChecker;

public final class Controller extends Observable implements MyObserver {
   private static final ResourceManager resouceManager = ResourceInitializer.initResouceSystem();
   private static final Controller me = new Controller();
   private static final String PROGRAM_NAME = "Parallel Data Generation Framework";
   private final String PROGRAM_NAME_SHORT = "PDGF";
   private final String PROGRAM_NAME_AND_VERSION = "PDGF v" + StaticHelper.VERSION;
   private final String PROMPT = "PDGF:> ";
   private static final String ERROR = "ERROR! ";
   private final Logger log;
   private Project project = null;
   private DataGenerator dataGen = null;
   private boolean shellRunning = false;
   private Log4JObserverableAppender oberserableAppender;
   private BufferedReader consoleInputStream = new BufferedReader(new InputStreamReader(System.in));
   private String[] startArguments;
   private long commandHistoryCounter = 0L;
   private static final int COMMAND_LRU_CACHE_SIZE = 20;
   private LinkedHashMap<Long, String[]> comandLRUcache = new LinkedHashMap<Long, String[]>(21, 0.7F, false) {
      @Override
      public boolean removeEldestEntry(Entry eldest) {
         return this.size() > 20;
      }
   };
   private Exception lastException;
   public final long startTime = System.currentTimeMillis();
   private boolean standAlone;
   private final int check1;
   private final int check2;
   private Integer exitCode = null;
   private HashMap<String, Double> systemProperties = new HashMap<>();

   public Controller() {
      Thread t = new Thread() {
         @Override
         public void run() {
            while (true) {
               this.checkJVMArgs();

               try {
                  Thread.currentThread();
                  Thread.sleep(100L);
               } catch (InterruptedException var2) {
                  var2.printStackTrace();
               }
            }
         }

         private void checkJVMArgs() {
            RuntimeMXBean RuntimemxBean = ManagementFactory.getRuntimeMXBean();

            for (String arg : RuntimemxBean.getInputArguments()) {
               arg = arg.toLowerCase();
               if (arg.contains(" -agent") || arg.contains("jmx") || arg.contains(" -xrun")) {
                  Controller.ft("Illegal JVM option: " + arg);
               }
            }
         }
      };
      t.setDaemon(true);
      t.start();
      URL log4jconfig = null;

      try {
         log4jconfig = resouceManager.getResourceAsURL(Constants.LOG4J_CFG_FILE);
      } catch (IOException var5) {
         var5.printStackTrace();
      }

      Log4jManager.initialize(log4jconfig);
      if (Constants.DEBUG) {
         Log4jManager.activateDebugConsoleLogger(Level.DEBUG, Level.DEBUG, true);
      }

      this.log = Logger.getLogger(this.getClass());
      this.oberserableAppender = new Log4JObserverableAppender();
      this.oberserableAppender.addObserver(this);
      this.log.debug("init time: " + (System.currentTimeMillis() - this.startTime));
      if (!Constants.IS_EULA_ACCEPTED) {
         System.out.println("By using this software you must first agree to our terms of use. press [ENTER] to show them");

         try {
            BufferedReader r = new BufferedReader(new InputStreamReader(System.in));
            r.readLine();
            if (LicenseAction.showLicense(resouceManager)) {
               System.out.println("\nIf you have read and agree to this terms of use, please type (uppercase!):  YES  and press [ENTER]");
               String in = r.readLine();
               if (in.trim().equals("YES")) {
                  PDGFProperties.PROPERTIES_FILE.setProperty("IS_EULA_ACCEPTED", "true");
                  PDGFProperties.persistProperties();
               } else {
                  System.out.println("If you dont agree to the terms of use, you are not permited to use this software.");
                  ftt();
               }
            } else {
               ftt();
            }
         } catch (IOException var4) {
            var4.printStackTrace();
            ftt();
         }

         System.out
            .println(
               "You can view the terms of use anytime by opening the file: LICENSE.txt or by starting this programm with the -"
                  + new LicenseAction().getCommandName()
                  + " option."
            );
      }

      this.log.info(this.getHELLO_MSG());
      this.createNewProject(new Object() {});
      this.check1 = System.identityHashCode(this.project);
      this.check2 = System.identityHashCode(this.dataGen);
      DateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
      Calendar cal = Calendar.getInstance();
      this.log.debug("TIMESTAMP: " + dateFormat.format(cal.getTime()));
   }

   public final void createNewProject(Object o) {
      try {
         StackTraceElement[] st = Thread.currentThread().getStackTrace();
         StackTraceElement ste = st[2];
         if ((
               !ste.getClassName().equals("pdgf.core.dbSchema.Project")
                  || !ste.getMethodName().equals("initStage1_parseByteConfig")
                  || !o.getClass()
                     .getEnclosingMethod()
                     .toString()
                     .equals(
                        "public final void pdgf.core.dbSchema.Project.initStage1_parseByteConfig(byte[]) throws org.xml.sax.SAXException,pdgf.common.util.xml.XmlException,pdgf.core.exceptions.ConfigurationException,java.io.IOException"
                     )
            )
            && (
               !ste.getClassName().equals("pdgf.Controller")
                  || !ste.getMethodName().equals("<init>")
                  || !o.getClass().getEnclosingConstructor().toString().equals("public pdgf.Controller()")
            )) {
            ft("Illegal call to Controller.createNewProject() from " + ste);
         }
      } catch (Throwable var5) {
         ft("Illegal call to newProject ", var5);
      }

      try {
         this.project = new Project(this, new Object() {});
      } catch (ConfigurationException var4) {
         this.log.fatal(var4);
      }

      this.dataGen = new DataGenerator(this, this.project);
   }

   public static final synchronized Controller getInstance() {
      return me;
   }

   public static void main(String[] args) throws Exception {
      Controller controller = getInstance();
      controller.start(args, controller.getConsoleInputStream(), true);
   }

   public final void parseCmdLineArgs(String[] args) throws ActionRunPreconditionException, Exception {
      ActionPrioritySortObject[] commandsArray = this.parseCMDArguments(args);

      for (ActionPrioritySortObject actionSortObj : commandsArray) {
         if (actionSortObj != null) {
            actionSortObj.execute();
         }
      }
   }

   private ActionPrioritySortObject[] parseCMDArguments(String[] args) throws ActionRunPreconditionException, InstantiationException, IllegalAccessException {
      int arraypos = 0;
      ArrayList<ActionPrioritySortObject> commandsList = new ArrayList<>();

      while (arraypos < args.length) {
         ArrayList<String> commandParams = new ArrayList<>();
         String cmdName = args[arraypos];
         if (!cmdName.startsWith(String.valueOf('-'))) {
            throw new ActionRunPreconditionException("Programm commands have to start with: -. Error on command: " + cmdName);
         }

         commandParams.add(cmdName.substring(1));
         arraypos++;

         while (arraypos < args.length && !args[arraypos].startsWith(String.valueOf('-'))) {
            commandParams.add(args[arraypos]);
            arraypos++;
         }

         String[] commandParamsArray = commandParams.toArray(new String[1]);
         Action command = ActionFactory.get(commandParamsArray[0].toLowerCase());
         if (command == null) {
            this.unknownCommandError(cmdName, commandParamsArray);
         } else {
            commandsList.add(new ActionPrioritySortObject(command, commandParamsArray));
         }
      }

      if (System.identityHashCode(this.project) != this.check1) {
         ft("Replacement of final fields in Controller");
      }

      ActionPrioritySortObject load = new ActionPrioritySortObject(new Action("lhc", "lhc", "", "", 0, 0, 100) {
         @Override
         public void execute(String[] tokens) throws ActionRunPreconditionException, Exception {
            Controller.this.project.loadhc(new Object() {});
         }
      }, null);
      commandsList.add(load);
      if (System.identityHashCode(this.project) != this.check1 || System.identityHashCode(this.dataGen) != this.check2) {
         ft("Replacement of final fields in Controller");
      }

      ActionPrioritySortObject[] commandsArray = commandsList.toArray(new ActionPrioritySortObject[commandsList.size()]);
      Arrays.sort((Object[])commandsArray);
      return commandsArray;
   }

   private void unknownCommandError(String cmdName, String[] commandParamsArray) {
      StringBuilder sb = new StringBuilder();
      sb.append("unknown command: ").append(cmdName).append('\n');
      String[] suggest = null;

      try {
         suggest = MySpellChecker.suggest(commandParamsArray[0].toLowerCase(), 3, ActionFactory.getCommandNames());
      } catch (IOException var6) {
         var6.printStackTrace();
      }

      if (suggest != null && suggest.length > 0) {
         sb.append("Suggestions: ");
         int i = 0;

         while (true) {
            sb.append('<').append(suggest[i]).append('>');
            if (i >= suggest.length - 1) {
               break;
            }

            sb.append(", ");
            i++;
         }
      }

      if (this.log != null) {
         this.log.error(sb.toString());
      }
   }

   public final void start(String[] args) {
      this.start(args, this.getConsoleInputStream());
   }

   public final void start(String[] args, BufferedReader in) {
      this.start(args, in, false);
   }

   private final void start(String[] args, BufferedReader in, boolean standalone) {
      this.startArguments = args;
      this.standAlone = standalone;
      this.shellRunning = true;
      this.log
         .debug(
            "Configuration:\n"
               + PDGFDebugger.getControllerConfigAndCommandHistory()
               + "\n"
               + PDGFDebugger.getPDGFConstants()
               + "\n=================================="
         );

      try {
         this.parseCmdLineArgs(args);
         if (System.identityHashCode(this.project) != this.check1 || System.identityHashCode(this.dataGen) != this.check2) {
            ft("Replacement of final fields in Controller");
         }
      } catch (ActionRunPreconditionException var6) {
         this.log.warn("ERROR! " + var6.getLocalizedMessage());
         this.log.debug(var6);
         PDGFDebugger.addException(var6, this);
      } catch (Exception var7) {
         this.lastException = var7;
         this.log
            .info(
               "ERROR!  (See "
                  + Constants.PDGF_LOG_FOLDER.getAbsolutePath()
                  + File.separator
                  + Constants.PDGF_LOG_FILE_NAME
                  + "for further information)\n"
                  + var7.getClass().getName()
                  + ":\n"
                  + var7.getLocalizedMessage()
            );
         this.log.debug(var7);
         PDGFDebugger.addException(var7, this);
         this.log.debug("Full dump initiated by: " + this.getClass().getName() + "\n" + PDGFDebugger.fullDump());
      }

      if (!this.shellRunning) {
         this.log.debug("Shell is disabled");
      }

      this.runShell(in);
   }

   public static final void ft(String msg) {
      ft(msg, null);
   }

   public static final void ft(String msg, Throwable ex) {
      SecurityException e = new SecurityException(
         "Access violation: \""
            + (msg != null ? msg : (ex != null ? ex.getMessage() : "-none-"))
            + "\".\nYou are not permited to execute this operation. This action is regared as a violation against our terms of use.",
         null
      );
      Logger log = Logger.getLogger(Controller.class);
      log.debug(msg, ex);
      log.debug(e.getMessage(), e);
      Thread t = new Thread() {
         @Override
         public void run() {
            Controller.getInstance().doQuitCMD(false);
         }
      };
      t.start();
      throw e;
   }

   private static void ftt() {
      try {
         Class s = Class.forName("java.lang.Shutdown");
         Method m = s.getDeclaredMethod("halt", int.class);
         m.setAccessible(true);
         m.invoke(null, 1);
      } catch (Exception var2) {
         System.exit(1);
      }
   }

   private final void runShell(BufferedReader in) {
      int errorCount = 0;

      while (this.shellRunning) {
         try {
            System.out.print("\nPDGF:> ");
            String input = in.readLine();
            if (errorCount > 10) {
               this.log.error("ERROR!  Flooding prevention! to much failed commands in a row...terminating application");
               this.doQuitCMD(true);
            }

            this.log.debug("USER COMMAND: " + input);
            if (input == null || input.isEmpty()) {
               errorCount++;
               this.log.error("Please enter a command. Enter 'help' for a list of available commands");
            } else if (input.startsWith("<")) {
               this.executeCommandHistory(input);
            } else if (input.equalsIgnoreCase("foo")) {
               StringBuilder sb = new StringBuilder("random text: ");
               PseudoTextGenerator.instance().newSentence(sb, new PdgfDefaultRandom());
               this.log.warn(sb.toString());
            } else if (input.equalsIgnoreCase("42")) {
               this.log.warn("42 is the answer to life the universe and everything");
            } else if (!input.startsWith("inspect") && !input.startsWith("Inspect")) {
               if (input.toLowerCase().startsWith("debug")) {
                  this.log
                     .warn(
                        "Following debug commands are available:\ndump - Creates a stack trace\ninspect - lets you review the previous exection and inspect the contents of causing object with a gui"
                     );
               } else {
                  String[] cmdAndParameters = input.trim().split("\\s+");
                  this.executeCommand(cmdAndParameters);
                  errorCount = 0;
               }
            } else {
               this.inspect(input);
            }
         } catch (ActionRunPreconditionException var5) {
            errorCount++;
            this.log.warn("ERROR! " + var5.getLocalizedMessage());
            this.log.debug(var5);
            PDGFDebugger.addException(var5, this);
         } catch (Exception var6) {
            this.lastException = var6;
            this.log.info("ERROR! " + var6.getClass().getName() + ":" + var6.getLocalizedMessage() + "\nSee pdgf.log for further information", var6);
            PDGFDebugger.addException(var6, this);
            this.log.debug("Full dump initiated by: " + this.getClass().getName() + "\n" + PDGFDebugger.fullDump());
         }
      }
   }

   private static final String centerStringInLine(String s, int lineLen) {
      if (s.length() >= lineLen) {
         return s;
      } else {
         char[] result = new char[(lineLen - s.length()) / 2];
         Arrays.fill(result, ' ');
         return result + s;
      }
   }

   private final String getHELLO_MSG() {
      int LINE_LENGTH = Constants.UI_CONSOLE_MAX_LINE_LENGTH;
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < LINE_LENGTH; i++) {
         sb.append('#');
      }

      sb.append('\n');
      sb.append(StaticHelper.wrapString(centerStringInLine("PDGF v" + Constants.VERSION, LINE_LENGTH), "\n", LINE_LENGTH));
      sb.append('\n');
      sb.append(StaticHelper.wrapString(centerStringInLine("Parallel Data Generation Framework", LINE_LENGTH), "\n", LINE_LENGTH)).append('\n');
      String C = StaticHelper.a("3BKWWZVWkFCcQ4UI8BqXEtcb0AnREtgGyQHfEdQLxw/MCtNX1luwb6NgpivLSMlErWGiZrh2sz7eXdxRrmKtbOEYmxbTCtMOmRuZQ5lDwA/DAMYGyhXTUJlR");
      sb.append(StaticHelper.wrapString(centerStringInLine(C, LINE_LENGTH), "\n", LINE_LENGTH)).append('\n');

      for (int i = 0; i < LINE_LENGTH; i++) {
         sb.append('#');
      }

      sb.append("\n");
      String L = StaticHelper.a("oGWtIN4c1w7UGMcPgkaYFcgX1Q7KA8sCj1aUGc0P11qWSMUY1AvSX51W2wLHD4J7hmjlCsIBzwrKBtkfknufHJE=");
      if (L != null) {
         sb.append(StaticHelper.wrapString(centerStringInLine(StaticHelper.a("uHyyerlnryLmJe4s8zP/JuIg4w=="), LINE_LENGTH), "\n", LINE_LENGTH)).append('\n');
         sb.append(StaticHelper.wrapString(centerStringInLine(L, LINE_LENGTH), "\n", LINE_LENGTH)).append('\n');
      }

      String LD = StaticHelper.a(
         "o2aubeA45iLhK6Z/un6gLfMx+iP5Neoir3u5Yews9CrzfrJ4p2+nKvMxvGWgaOUk4C7mJfszvmO8fqVhqGCpJOAjrk+rRa1OsFjbItcuo2GqJ/47/yGscb1ztXmze/h1jVObFtIMgV6WSJFOikSdVZwRyAqHfoNt4AntYK9npGqvb6N8un69d/on/yD9P+Ep93q2aOU75i7gJO8r4yqnY6AtzCjGLs0z21ihVK0uo0eMAdUXz0KYWoJDigfGAsQMgViaF88R2VSNSIAN0xHaA9kVygKPRIZZ1BbPCsIdkE2VSpdVi0OdHJFFh1/SEsoUzUCOTI9WmlSNAM8DwAbGCtUTnmaMAYRBjUafR4ROkF+XSYdCnVGZWpxFwUzJDNUM0UbERpxGnB/QHN8Z2RXKDI9GjgqHXpwRzBTLBcAM0hqXW9YdxQTFEZxdmVefXIJKgw7AAt8LhkSPAtse1lulZ6x1r2O8dPc="
      );
      if (L != null) {
         sb.append(StaticHelper.wrapString(centerStringInLine(LD, LINE_LENGTH), "\n", LINE_LENGTH)).append('\n');
      }

      for (int i = 0; i < LINE_LENGTH; i++) {
         sb.append('#');
      }

      sb.append("\nfor a command overview start with commandline parameter: -");
      sb.append("help");
      sb.append("\nor type \"");
      sb.append("help\" in the built in shell: PDGF:> \n");
      return sb.toString();
   }

   protected final void inspect(String input) {
      if (this.lastException != null) {
         this.log.warn("Last Exception:\n===================================\n", this.lastException);
      }

      PDGFDebugger.DebugEntry entry = null;
      List<PDGFDebugger.DebugEntry> list = PDGFDebugger.getExceptions();
      int size = list.size();
      if (list != null && (size = list.size()) < 1) {
         this.log.warn("nothing to inspect");
      } else {
         StringBuilder sb = new StringBuilder();
         sb.append("Inspectable Objects:\n===================================\n");

         for (int i = 0; i < size; i++) {
            entry = list.get(i);
            String err = entry.getE().getMessage();
            sb.append(i).append(':').append(entry.getCulprit().getClass().getSimpleName()).append(" Err: ");
            if (err != null && err.length() > 50) {
               sb.append(err, 0, 50).append(" ..");
            } else {
               sb.append(err);
            }

            sb.append('\n');
         }

         this.log.warn(sb.toString());
         if (input.equalsIgnoreCase("inspect")) {
            entry = PDGFDebugger.getLastException();
            this.log.warn("opening inspector");
            StaticHelper.debugObject(entry.getCulprit().getClass().getName() + ":" + entry.getE().getMessage(), entry.getCulprit());
         } else {
            String[] cmdAndParameters = input.trim().split("\\s+");
            if (cmdAndParameters.length > 1) {
               boolean err = true;
               int number = -1;

               try {
                  number = Integer.parseInt(cmdAndParameters[1]);
               } catch (NumberFormatException var9) {
               }

               err = number < 0 || number >= PDGFDebugger.getExceptionsCount();
               if (err) {
                  this.log.warn("Input '" + cmdAndParameters[1] + "' is not a number beteween [0," + PDGFDebugger.getExceptionsCount() + "]");
               } else {
                  entry = PDGFDebugger.getExceptions(number);
                  String name = entry.getCulprit().getClass().getName() + ":" + entry.getE().getMessage();
                  this.log.warn("inspecting '" + number + "' : " + name, entry.getE());
                  StaticHelper.debugObject(name, entry.getCulprit());
               }
            } else {
               this.log.warn("unknown command");
            }
         }
      }
   }

   protected final void executeCommandHistory(String input) throws ActionRunPreconditionException, Exception {
      int len = input.length();
      if (len == 1) {
         this.executeCommand(this.comandLRUcache.get(this.commandHistoryCounter - 1L));
      } else if (len > 1) {
         if (input.charAt(1) == '?') {
            Set<Entry<Long, String[]>> s = this.comandLRUcache.entrySet();
            StringBuilder sb = new StringBuilder();
            sb.append("-Last ").append(20).append(" commands-\nID : Command\n------------------------\n");

            for (Entry<Long, String[]> entry : s) {
               String[] value = entry.getValue();
               sb.append(entry.getKey()).append(": ");

               for (int j = 0; j < value.length; j++) {
                  sb.append(value[j]).append(' ');
               }

               sb.append('\n');
            }

            this.log.info(sb.toString());
         } else if (input.charAt(1) == '<') {
            int offset = input.lastIndexOf(60) + 1;
            this.log.info("executing the " + offset + "th last command");
            String[] command = this.comandLRUcache.get(this.commandHistoryCounter - offset);
            if (command == null) {
               this.log
                  .warn(
                     "Invalid history index '"
                        + (this.commandHistoryCounter - offset)
                        + "'  ! possible are : "
                        + Math.max(0L, this.commandHistoryCounter - 20L)
                        + "-"
                        + (this.commandHistoryCounter - 1L)
                  );
            }

            this.executeCommand(command);
         } else {
            String indexAsString = input.substring(1);

            try {
               long index = Long.parseLong(indexAsString);
               String[] command = this.comandLRUcache.get(index);
               if (command == null) {
                  this.log
                     .warn(
                        "Invalid history index '"
                           + indexAsString
                           + "'  ! possible are : "
                           + Math.max(0L, this.commandHistoryCounter - 20L)
                           + "-"
                           + (this.commandHistoryCounter - 1L)
                     );
               }

               this.executeCommand(command);
            } catch (NumberFormatException var9) {
               this.log
                  .warn(
                     "Invalid history index '"
                        + indexAsString
                        + "'  ! possible are : "
                        + Math.max(0L, this.commandHistoryCounter - 20L)
                        + "-"
                        + (this.commandHistoryCounter - 1L)
                  );
            }
         }
      }
   }

   public final List<String[]> getCommandHistory() {
      return new ArrayList<>(this.comandLRUcache.values());
   }

   public void executeCommand(String... command) throws ActionRunPreconditionException, Exception {
      if (command != null) {
         this.comandLRUcache.put(this.commandHistoryCounter++, command);
         String commandName = command[0].toLowerCase();
         this.log.debug("Controller execute command: " + commandName);
         if (commandName.startsWith(new String(new char[]{'-'}))) {
            commandName = commandName.substring(1);
         }

         Action actionClass = null;
         Throwable cause = null;
         if ((actionClass = ActionFactory.get(commandName)) == null) {
            throw new ActionRunPreconditionException(
               "Command '" + command[0] + "' is unknown. Enter '" + "help" + "' to see a list of available commands.", cause
            );
         }

         actionClass.execute(command);
      } else {
         this.log.error("command was null");
      }
   }

   public final void doNoShellCMD() {
      this.shellRunning = false;
   }

   public Double getSystemProperty(String propertieName) {
      return this.systemProperties.get(propertieName);
   }

   public Map<String, Double> getSystemProperties() {
      return this.systemProperties;
   }

   public void setSystemProperty(String string, double number) {
      this.systemProperties.put(string, number);
   }

   public final void doQuitCMD(boolean error) {
      this.shellRunning = false;

      try {
         new StopAction().execute(null);
         this.exitCode = error ? -1 : 0;
         this.dataGen.notifyGenerationEventListners(new GenerationEvent("" + this.exitCode, GenerationEvent.GenEvent.PDGFQuit));
      } catch (Exception var3) {
         this.exitCode = -1;
         this.log.fatal(var3);
      }

      if (this.standAlone) {
         System.exit(this.exitCode);
      }
   }

   public final DataGenerator getDataGenerator() {
      return this.dataGen;
   }

   public final Project getProject() {
      return this.project;
   }

   public final LinkedList<String> getPluginFields(String pluginName) throws ClassNotFoundException, InstantiationException, IllegalAccessException {
      LinkedList<String> fields = null;
      Class<? extends Object> pluginClass = (Class<? extends Object>)ElementFactory.instance().getElementInstance(pluginName).getClass();
      if (StaticHelper.isSubClassOf(pluginClass, Element.class)) {
         try {
            Element<?> pluginInstance = (Element<?>)pluginClass.newInstance();
            fields = new LinkedList<>();

            for (AbstractParser<?> p : pluginInstance.getNodeParserList()) {
               if (p.isRequired() || p.isUsed() || p.isExecuted()) {
                  fields.add(p.getName());
                  fields.add(p.getDescription());
                  fields.add("" + p.isRequired());
               }
            }
         } catch (InstantiationException var7) {
            this.log.error("Cannot find specified plugin.");
         } catch (IllegalAccessException var8) {
            this.log.error("This plugin does not exist. ");
         }
      } else if (StaticHelper.isSubClassOf(pluginClass, AbstractPDGFRandom.class)) {
         this.log.error("No further information available for Random Plugins");
      } else {
         this.log.error("No information available for Class " + pluginClass.getSimpleName() + ". Class has to be subclass of " + Element.class.getSimpleName());
      }

      return fields;
   }

   public final String getProgramName() {
      return "PDGF";
   }

   public final char getCmdPrefix() {
      return '-';
   }

   public final List<Class> getPlugins(Class c) {
      return this.getResourceManager().findSubclasses(c);
   }

   public final ResourceManager getResourceManager() {
      return ResourceManager.instance();
   }

   public final BufferedReader getConsoleInputStream() {
      return this.consoleInputStream;
   }

   public final void setInputStream(BufferedReader bufferedReader) {
      this.consoleInputStream = bufferedReader;
   }

   @Override
   public final void update(MyObserverable o, Object arg) {
      this.setChanged();
      this.notifyObservers(arg);
   }

   public final String[] getStartArguments() {
      return this.startArguments;
   }

   public final Integer getExitCode() {
      return this.exitCode;
   }

   static final class PDGFSecurityManager extends SecurityManager {
      private static Controller.PDGFSecurityManager instance;
      private static final RuntimePermission CHECK_MEMBER_ACCESS_PERMISSION = new RuntimePermission("accessDeclaredMembers");
      private static final RuntimePermission SET_SECURITY_MANAGER_PERMISSION = new RuntimePermission("setSecurityManager");
      private final SecurityManager next;

      protected static boolean securityManagerIsSuitableReplacement(SecurityManager securityManager) {
         return false;
      }

      private static void installSecurityManagerWithParent(SecurityManager parent) {
         try {
            instance = new Controller.PDGFSecurityManager(parent);
            System.setSecurityManager(instance);
         } catch (SecurityException var2) {
            throw new RuntimeException(var2);
         }
      }

      private PDGFSecurityManager(SecurityManager next) {
         this.next = next;
      }

      public void checkMemberAccess(Class<?> reflectionClass, int memberAccessType) {
         if (reflectionClass == null) {
            throw new IllegalArgumentException("Parameter reflectionClass cannot be null.");
         } else {
            this.inCheck = true;

            try {
               if (memberAccessType != 0) {
                  Package packageObject = reflectionClass.getPackage();
                  if (packageObject != null && packageObject.getName().startsWith("pdgf.")) {
                     StackTraceElement[] st = Thread.currentThread().getStackTrace();
                     String callerClass = st[4].getClassName();
                     String callerName = st[4].getClassName() + "." + st[4].getMethodName();
                     if (!reflectionClass.getName().equals(callerClass)
                        && (
                           !callerName.equals("java.lang.Thread$1.run")
                              || !st[7].getClassName().equals("java.lang.Thread")
                              || !st[7].getMethodName().equals("auditSubclass")
                        )
                        && (
                           !reflectionClass.getName().equals("pdgf.core.dbSchema.Project")
                              || !callerName.equals("java.lang.Class.getEnclosingMethod")
                              || !st[5].getClassName().equals("pdgf.core.dbSchema.Project")
                              || !st[5].getMethodName().equals("getConf")
                                 && !st[5].getMethodName().equals("parseSchemaConfig")
                                 && !st[5].getMethodName().equals("parseGenerationXMLTree")
                                 && !st[5].getMethodName().equals("clone")
                                 && !st[5].getMethodName().equals("<init>")
                        )) {
                        StringBuilder sb = new StringBuilder();
                        sb.append("~~ILLEGAL~~Reflection access to non-public members of  class: [");
                        sb.append(reflectionClass.getName());
                        sb.append("]\npackage: ");
                        sb.append(packageObject.getName());
                        sb.append(" prohibited.\nreflectionClass.getName().equals(\"");
                        sb.append(reflectionClass.getName());
                        sb.append("\") && callerName.equals(\"");
                        sb.append(callerName);
                        sb.append("\")");
                        SecurityException ex = new SecurityException(sb.toString());
                        ex.printStackTrace();
                        throw ex;
                     }
                  }

                  if (reflectionClass == Class.class || reflectionClass == System.class) {
                     Class[] stack = this.getClassContext();
                     if (stack.length < 4 || !stack[3].getPackage().getName().startsWith("java.")) {
                        throw new SecurityException("Reflection access to non-public members of java.lang.Class and java.lang.System prohibited.");
                     }
                  }

                  if (this.next != null) {
                     Class[] stack = this.getClassContext();
                     if (stack.length < 4 || stack[3].getClassLoader() != reflectionClass.getClassLoader()) {
                        this.checkPermission(CHECK_MEMBER_ACCESS_PERMISSION);
                     }
                  }
               }
            } catch (Throwable var12) {
               Controller.ft("Access restricted", var12);
            } finally {
               this.inCheck = false;
            }
         }
      }

      @Override
      public void checkPermission(Permission perm) {
         this.inCheck = true;

         try {
            if (perm.getName().equals("setSecurityManager")) {
               throw new SecurityException("Setting a SecurityManager other than the LicenseSecurityManager is prohibited.");
            }

            StackTraceElement[] st = Thread.currentThread().getStackTrace();
            if (st == null || st.length <= 3) {
               throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
            }

            if (perm instanceof MBeanTrustPermission) {
               throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
            }

            if (perm instanceof MBeanPermission) {
               throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
            }

            if (perm instanceof MBeanServerPermission) {
               throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
            }

            if (perm instanceof ManagementPermission) {
               if (!st[5].getClassName().equals("pdgf.common.jmx.SelfMonitoring")
                  && !st[6].getClassName().equals("pdgf.common.jmx.SelfMonitoring")
                  && (!st[5].getClassName().equals("pdgf.Controller$2") || !st[5].getMethodName().equals("checkJVMArgs"))
                  && (
                     !st[5].getClassName().equals("pdgf.common.jmx.ThreadMonitor")
                        || !st[5].getMethodName().equals("findDeadlock")
                        || !st[6].getClassName().equals("pdgf.common.jmx.PDGFDebugger")
                        || !st[6].getMethodName().equals("getThreadDump")
                        || !st[7].getClassName().equals("pdgf.common.jmx.PDGFDebugger")
                        || !st[7].getMethodName().equals("fullDump")
                  )
                  && (
                     !st[6].getClassName().equals("pdgf.common.jmx.ThreadMonitor")
                        || !st[6].getMethodName().equals("dumpThreadInfoWithLocks")
                        || !st[7].getClassName().equals("pdgf.common.jmx.ThreadMonitor")
                        || !st[7].getMethodName().equals("threadDump")
                  )) {
                  throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
               }
            } else if (perm instanceof PropertyPermission) {
               if (!((PropertyPermission)perm).getActions().equals("read")
                  && (
                     st.length < 4
                        || !st[4].getClassName().equals("pdgf.common.jmx.PDGFDebugger")
                        || !st[4].getMethodName().equals("getControllerConfigAndCommandHistory")
                  )) {
                  throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
               }
            } else if (perm instanceof ReflectPermission) {
               ReflectPermission rp = (ReflectPermission)perm;
               String rpName = rp.getName();
               if (!rpName.equals("suppressAccessChecks")) {
                  throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
               }

               if ((!st[3].getClassName().equals("org.apache.lucene.util.Constants") || !st[3].getMethodName().equals("<clinit>"))
                  && (!st[3].getClassName().equals("javassist.ClassPool") || !st[3].getMethodName().equals("toClass2"))
                  && !st[2].getClassName().equals("sun.management.Util")
                  && !st[3].getClassName().equals("java.io.ObjectStreamClass")
                  && (!st[3].getClassName().equals("java.lang.Class$1") || !st[3].getMethodName().equals("run"))) {
                  throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
               }
            } else if (perm instanceof RuntimePermission) {
               RuntimePermission runtimeperm = (RuntimePermission)perm;
               String permName = runtimeperm.getName();
               if (!permName.equals("reflectionFactoryAccess") && !permName.equals("charsetProvider")) {
                  if (permName.equals("shutdownHooks")) {
                     if (st.length < 3 || !st[3].getClassName().equals("pdgf.core.dataGenerator.DataGenerator") || !st[3].getMethodName().equals("<init>")) {
                        throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
                     }
                  } else if (permName.equals("accessDeclaredMembers")) {
                     if (!st[5].getClassName().equals("pdgf.Controller")
                        || !st[5].getMethodName().equals("createNewProject")
                        || !st[6].getClassName().equals("pdgf.Controller")
                        || !st[6].getMethodName().equals("<init>")) {
                        throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
                     }
                  } else if (!permName.equals("modifyThread")) {
                     throw new SecurityException("denied: " + perm + "\n" + this.getStackTrace(st));
                  }
               }
            }

            if (this.next != null) {
               this.next.checkPermission(perm);
            }
         } catch (Throwable var8) {
            Controller.ft("Access restricted", var8);
         } finally {
            this.inCheck = false;
         }
      }

      private String getStackTrace(StackTraceElement[] st) {
         if (st == null) {
            return "-stacktrace was null-";
         } else {
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < st.length; i++) {
               sb.append(
                  "&& st["
                     + i
                     + "].getClassName().equals(\""
                     + st[i].getClassName()
                     + "\") && st["
                     + i
                     + "].getMethodName().equals(\""
                     + st[i].getMethodName()
                     + "\")\n"
               );
            }

            return sb.toString();
         }
      }

      @Override
      public void checkPackageAccess(String packageName) {
         if (this.next != null) {
            this.next.checkPackageAccess(packageName);
         }
      }

      @Override
      public void checkPermission(Permission permission, Object object) {
         if (this.next != null) {
            this.next.checkPermission(permission, object);
         }
      }

      @Override
      public void checkCreateClassLoader() {
         if (this.next != null) {
            this.next.checkCreateClassLoader();
         }
      }

      @Override
      public void checkAccess(Thread thread) {
         if (this.next != null) {
            this.next.checkAccess(thread);
         }
      }

      @Override
      public void checkAccess(ThreadGroup threadGroup) {
         if (this.next != null) {
            this.next.checkAccess(threadGroup);
         }
      }

      @Override
      public void checkExit(int i) {
         if (this.next != null) {
            this.next.checkExit(i);
         }
      }

      @Override
      public void checkExec(String s) {
         if (this.next != null) {
            this.next.checkExec(s);
         }
      }

      @Override
      public void checkLink(String s) {
         if (this.next != null) {
            this.next.checkLink(s);
         }
      }

      @Override
      public void checkRead(FileDescriptor fileDescriptor) {
         if (this.next != null) {
            this.next.checkRead(fileDescriptor);
         }
      }

      @Override
      public void checkRead(String s) {
         if (this.next != null) {
            this.next.checkRead(s);
         }
      }

      @Override
      public void checkRead(String s, Object o) {
         if (this.next != null) {
            this.next.checkRead(s);
         }
      }

      @Override
      public void checkWrite(FileDescriptor fileDescriptor) {
         if (this.next != null) {
            this.next.checkWrite(fileDescriptor);
         }
      }

      @Override
      public void checkWrite(String s) {
         if (this.next != null) {
            this.next.checkWrite(s);
         }
      }

      @Override
      public void checkDelete(String s) {
         if (this.next != null) {
            this.next.checkDelete(s);
         }
      }

      @Override
      public void checkConnect(String s, int i) {
         if (this.next != null) {
            this.next.checkConnect(s, i);
         }
      }

      @Override
      public void checkConnect(String s, int i, Object o) {
         if (this.next != null) {
            this.next.checkConnect(s, i, o);
         }
      }

      @Override
      public void checkListen(int i) {
         if (this.next != null) {
            this.next.checkListen(i);
         }
      }

      @Override
      public void checkAccept(String s, int i) {
         if (this.next != null) {
            this.next.checkAccept(s, i);
         }
      }

      @Override
      public void checkMulticast(InetAddress inetAddress) {
         if (this.next != null) {
            this.next.checkMulticast(inetAddress);
         }
      }

      @Override
      public void checkMulticast(InetAddress inetAddress, byte b) {
         if (this.next != null) {
            this.next.checkMulticast(inetAddress, b);
         }
      }

      @Override
      public void checkPropertiesAccess() {
         if (this.next != null) {
            this.next.checkPropertiesAccess();
         }
      }

      @Override
      public void checkPropertyAccess(String s) {
         if (this.next != null) {
            this.next.checkPropertyAccess(s);
         }
      }

      @Override
      public void checkPrintJobAccess() {
         if (this.next != null) {
            this.next.checkPrintJobAccess();
         }
      }

      public void checkSystemClipboardAccess() {
         if (this.next != null) {
            this.next.checkSystemClipboardAccess();
         }
      }

      public void checkAwtEventQueueAccess() {
         if (this.next != null) {
            this.next.checkAwtEventQueueAccess();
         }
      }

      @Override
      public void checkPackageDefinition(String s) {
         if (this.next != null) {
            this.next.checkPackageDefinition(s);
         }
      }

      @Override
      public void checkSetFactory() {
         if (this.next != null) {
            this.next.checkSetFactory();
         }
      }

      @Override
      public void checkSecurityAccess(String s) {
         if (this.next != null) {
            this.next.checkSecurityAccess(s);
         }
      }

      public boolean checkTopLevelWindow(Object window) {
         return this.next == null || this.next.checkTopLevelWindow(window);
      }

      @Override
      public ThreadGroup getThreadGroup() {
         return this.next != null ? this.next.getThreadGroup() : super.getThreadGroup();
      }

      @Override
      public Object getSecurityContext() {
         return this.next != null ? this.next.getSecurityContext() : super.getSecurityContext();
      }

      protected static Controller.PDGFSecurityManager getInstance() {
         return instance;
      }

      static {
         SecurityManager manager = System.getSecurityManager();
         if (manager == null) {
            installSecurityManagerWithParent(null);
         } else if (!manager.getClass().equals(Controller.PDGFSecurityManager.class) && !securityManagerIsSuitableReplacement(manager)) {
            installSecurityManagerWithParent(manager);
         }
      }
   }

   private static final class RestrictingClassLoader extends ClassLoader {
      RestrictingClassLoader() {
      }

      @Override
      public Class<?> loadClass(String name) throws ClassNotFoundException {
         ByteArrayOutputStream buffer = new ByteArrayOutputStream();
         byte[] classData = buffer.toByteArray();
         return this.defineClass("reflection.MyObject", classData, 0, classData.length);
      }
   }
}
