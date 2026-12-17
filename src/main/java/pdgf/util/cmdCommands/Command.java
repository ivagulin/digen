package pdgf.util.cmdCommands;

import org.apache.log4j.Logger;

public abstract class Command<INVOKER> implements Comparable {
   public static final char CMD_PREFIX = '-';
   public static final String CMD_PREFIX_AsString = "-";
   protected final String description;
   protected final String parametersDescription;
   protected final int parameterCount_min;
   protected final int parameterCount_max;
   protected String command;
   protected final Logger log;
   private CommandFactory parent_CF = null;
   public static final int DEFAULT_COMMAND_PRIORITY = 10;
   private int priority = 10;
   private String mnemonic = null;
   private String[] tokens;

   public Command(String command, String mnemonic, String description, String parameterDescription, int minParamCound, int maxParamCount, int priority) {
      this.log = Logger.getLogger(this.getClass());
      this.command = command;
      this.mnemonic = mnemonic;
      this.description = description;
      this.parameterCount_min = minParamCound;
      this.parametersDescription = parameterDescription;
      this.parameterCount_max = maxParamCount;
      this.priority = priority;
   }

   public Command(String command, String mnemonic, String description, String parameters, int minParamCound, int maxParamCount) {
      this(command, mnemonic, description, parameters, minParamCound, maxParamCount, 10);
   }

   public void setCommandTokens(String[] tokens) {
      this.tokens = tokens;
   }

   public void execute(INVOKER invoker) throws CommandPreconditionException, Exception {
      this.checkParamQuantity(this.tokens);
      this.execute(invoker, this.tokens);
   }

   protected abstract void execute(INVOKER var1, String[] var2) throws CommandPreconditionException, Exception;

   @Override
   public String toString() {
      return this.command + this.parametersDescription + this.description;
   }

   public String getDescription() {
      return this.description;
   }

   public int getParamCountMin() {
      return this.parameterCount_min;
   }

   public int getParamCountMax() {
      return this.parameterCount_max;
   }

   public String getParametersDescription() {
      return this.parametersDescription;
   }

   public int tokenAsInteger(int pos, String[] tokens) throws CommandPreconditionException {
      try {
         return Integer.parseInt(tokens[pos]);
      } catch (NumberFormatException var4) {
         throw new CommandPreconditionException("Command token '" + tokens[pos] + "' is not a number");
      }
   }

   protected int checkParamQuantity(String[] tokens) throws CommandPreconditionException {
      if (tokens != null) {
         int count = tokens.length - 1;
         if (count > 0 && this.parameterCount_max == 0) {
            throw new CommandPreconditionException("No parameters allowed for command '" + this.getCommandName() + "'. Help:\n" + this.getShortHelp());
         } else if (count < this.parameterCount_min) {
            throw new CommandPreconditionException(
               "Parameters are missing. Command '"
                  + this.getCommandName()
                  + "' requires at least "
                  + this.parameterCount_min
                  + " parameters. Help:\n"
                  + this.getShortHelp()
            );
         } else if (count > this.parameterCount_max) {
            throw new CommandPreconditionException(
               "To much parameters for this command. Command '"
                  + this.getCommandName()
                  + "'only supports "
                  + this.parameterCount_max
                  + " parameters. Help:\n"
                  + this.getShortHelp()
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
         if (o instanceof Command) {
            Command a = (Command)o;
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
      return this.command + " " + this.parametersDescription;
   }

   public boolean commandMatches(String in) {
      String commandName = in.toLowerCase();
      if (commandName.startsWith("-")) {
         commandName = commandName.substring(1);
      }

      return in.equals(this.command) || in.equals(this.mnemonic);
   }

   public CommandFactory getCommandFactory() {
      return this.parent_CF;
   }

   public void setCommandFactory(CommandFactory parent_CF) {
      this.parent_CF = parent_CF;
   }
}
