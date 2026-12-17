package pdgf.actions;

import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;

public abstract class Action implements Comparable {
   public static final char CMD_PREFIX = '-';
   public static final String CMD_PREFIX_AsString = "-";
   protected final String description;
   protected final String parameters;
   protected final int parametercount;
   protected final int parametercountMax;
   protected String command;
   protected final Logger log;
   public static final int DEFAULT_COMMAND_PRIORITY = 10;
   private int priority = 10;
   private String mnemonic = null;

   public Action(String command, String mnemonic, String parameters, String description, int parametercount, int parametercountMax, int priority) {
      this.log = Logger.getLogger(this.getClass());
      this.command = command;
      this.mnemonic = mnemonic;
      this.description = description;
      this.parametercount = parametercount;
      this.parameters = parameters;
      this.parametercountMax = parametercountMax;
      this.priority = priority;
   }

   public Action(String command, String mnemonic, String parameters, String description, int parametercount, int parametercountMax) {
      this(command, mnemonic, parameters, description, parametercount, parametercountMax, 10);
   }

   public abstract void execute(String[] var1) throws ActionRunPreconditionException, Exception;

   @Override
   public String toString() {
      return this.command + this.parameters + this.description;
   }

   public String getDescription() {
      return this.description;
   }

   public int getParamCountMin() {
      return this.parametercount;
   }

   public int getParamCountMax() {
      return this.parametercountMax;
   }

   public String getParametersDescription() {
      return this.parameters;
   }

   protected void checkStartPreconditions() throws ActionRunPreconditionException {
      Project project = Controller.getInstance().getProject();
      if (project == null) {
         throw new ActionRunPreconditionException(
            "Command: \""
               + this.getCommandName()
               + "\" cannot be executed because:  <"
               + Project.CONFIG_FILE_SCHEMA
               + "> and <"
               + Project.CONFIG_FILE_GENERATION
               + "> xml files are not loaded! Please execute:\n"
               + new LoadConfigAction().getShortHelp()
               + ""
         );
      } else if (!project.isSchemaConfigLoaded()) {
         throw new ActionRunPreconditionException(
            "Command: \""
               + this.getCommandName()
               + "\" cannot be executed because: <"
               + Project.CONFIG_FILE_SCHEMA
               + "> xml file was not loaded! Please execute:\n"
               + new LoadConfigAction().getShortHelp()
               + ""
         );
      } else if (!project.isGenerationConfigLoaded()) {
         throw new ActionRunPreconditionException(
            "Command: \""
               + this.getCommandName()
               + "\" cannot be executed because: <"
               + Project.CONFIG_FILE_GENERATION
               + "> Xml file was not loaded! Please execute:\n"
               + new LoadConfigAction().getShortHelp()
               + ""
         );
      } else if (project.getNodeNumber() == Integer.MIN_VALUE || project.getNodeCount() == Integer.MIN_VALUE) {
         throw new ActionRunPreconditionException(
            "Command: \""
               + this.getCommandName()
               + "\" cannot be executed because nodeNumber and/or nodeCount are not set. Please execute:\n"
               + new LoadConfigAction().getCommandName()
               + " or:\n"
               + new SetNodeCountAction().getCommandName()
               + " and "
               + new SetNodeNumberAction().getCommandName()
         );
      } else if (project.getNodeNumber() > project.getNodeCount()) {
         throw new ActionRunPreconditionException(
            "Command: \""
               + this.getCommandName()
               + "\" cannot be executed because the  NodeNumber of this node is greater the the overall NodeCount of this Project! please correct this error using: \n"
               + new SetNodeCountAction().getCommandName()
               + " or\n"
               + new SetNodeNumberAction().getCommandName()
         );
      }
   }

   protected int checkParamQuantity(String[] tokens) throws ActionRunPreconditionException {
      if (tokens != null) {
         int count = tokens.length - 1;
         if (count > 0 && this.parametercountMax == 0) {
            throw new ActionRunPreconditionException("No parameters allowed for command '" + this.getCommandName() + "'.");
         } else if (count < this.parametercount) {
            throw new ActionRunPreconditionException(
               "Parameters are missing. Command '" + this.getCommandName() + "' requires at least " + this.parametercount + " parameters."
            );
         } else if (count > this.parametercountMax) {
            throw new ActionRunPreconditionException(
               "To much parameters for this command. Command '" + this.getCommandName() + "'only supports " + this.parametercountMax + " parameters."
            );
         } else {
            return count;
         }
      } else {
         return 0;
      }
   }

   public void setPriority(int priority) {
      this.priority = priority;
   }

   public int getPriority() {
      return this.priority;
   }

   @Override
   public int compareTo(Object o) {
      if (o == this) {
         return 0;
      } else {
         if (o instanceof Action) {
            Action a = (Action)o;
            if (this.priority > a.priority) {
               return 1;
            }

            if (this.priority < a.priority) {
               return -1;
            }
         }

         return 0;
      }
   }

   public String getMnemonic() {
      return this.mnemonic;
   }

   public void setMnemonic(String mnemonic2) {
      this.mnemonic = mnemonic2;
   }

   public String getCommandName() {
      return this.command;
   }

   public void setCommand(String cmd) {
      this.command = cmd;
   }

   public String getShortHelp() {
      return this.command + " " + this.parameters;
   }

   public boolean commandMatches(String in) {
      String commandName = in.toLowerCase();
      if (commandName.startsWith("-")) {
         commandName = commandName.substring(1);
      }

      return in.equals(this.command) || in.equals(this.mnemonic);
   }
}
