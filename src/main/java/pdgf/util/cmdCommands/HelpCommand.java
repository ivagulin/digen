package pdgf.util.cmdCommands;

import java.util.Map;
import java.util.TreeMap;

public class HelpCommand extends Command {
   private static final String NO_PARAMETERS = "--none--";

   public HelpCommand() {
      super("help", "h", "Displays all available commands>", "<commandName>(optional)", 0, 1);
   }

   @Override
   public void execute(Object invoker, String[] tokens) {
      if (tokens != null && tokens.length > 1) {
         String commandName = tokens[1].toLowerCase();
         if (commandName.equals("42")) {
            this.log.warn("the answer to life, the universe and everything");
         } else {
            Command c = this.getCommandFactory().getCommandInstance(commandName);
            this.log.warn(this.getFullHelpForCommand(c));
         }
      } else {
         this.log.warn(this.getCommandOverview());
      }
   }

   public String getCommandOverview() {
      StringBuilder sb = new StringBuilder();
      sb.append("Available Commands/command line parameters:\n");
      sb.append(String.format("%s%-13s %-10s\n%s%-14s%s\n", '-', "ShortCOMMAND", "PARAMETERS", '-', "LongCOMMAND", "DESCRIPTION"));
      sb.append("-----------------------------------------------\n");
      Map<String, Class<? extends Command>> commands = this.getCommandFactory().getCommands();
      TreeMap<String, Command> sortedCommands = new TreeMap<>();

      for (String name : commands.keySet()) {
         Command tempClass = this.getCommandFactory().getCommandInstance(name);
         sortedCommands.put(tempClass.getCommandName(), tempClass);
      }

      for (Command action : sortedCommands.values()) {
         sb.append(this.getShortHelpForCommand(action));
      }

      sb.append("Note: some commands depend on other commands. For example: you can not start the datageneration if the config files are not loaded.");
      return sb.toString();
   }

   public String getShortHelpForCommand(Class<? extends Command> a) {
      return this.getShortHelpForCommand(this.getCommandFactory().getCommandInstance(a));
   }

   public String getShortHelpForCommand(Command action) {
      String firstCMD = action.getMnemonic();
      String secondCMD = action.getCommandName();
      if (firstCMD != null && !firstCMD.isEmpty()) {
         firstCMD = '-' + firstCMD;
         secondCMD = '-' + secondCMD;
      } else {
         firstCMD = '-' + secondCMD;
         secondCMD = "";
      }

      return String.format(
         "%-13s %-10s\n%-13s %s\n\n",
         firstCMD,
         action.getParametersDescription() != null && !action.getParametersDescription().isEmpty() ? action.getParametersDescription() : "--none--",
         secondCMD,
         action.getDescription()
      );
   }

   public String getFullHelpForCommand(Class<? extends Command> a) {
      return this.getFullHelpForCommand(this.getCommandFactory().getCommandInstance(a));
   }

   public String getFullHelpForCommand(Command a) {
      StringBuilder sb = new StringBuilder();
      sb.append("Description: ");
      sb.append(a.getDescription());
      sb.append("\nCommand priority: ");
      sb.append(a.getPriority());
      sb.append(" (Default ").append(10).append(")");
      this.getHelpForCommand(a, '-', sb);
      return sb.toString();
   }

   public String getHelpForCommand(Class<? extends Command> a) {
      return this.getHelpForCommand(this.getCommandFactory().getCommandInstance(a));
   }

   public String getHelpForCommand(Command a) {
      StringBuilder sb = new StringBuilder();
      this.getHelpForCommand(a, '-', sb);
      return sb.toString();
   }

   private void getHelpForCommand(Command a, char CMD_PREFIX, StringBuilder sb) {
      sb.append("\nRequired parameters (min-max):");
      sb.append(a.getParamCountMin());
      sb.append("-");
      sb.append(a.getParamCountMax());
      if (a.getMnemonic() != null && !a.getMnemonic().isEmpty()) {
         sb.append("\nUsage:\n");
         sb.append(CMD_PREFIX);
         sb.append(a.getMnemonic());
         sb.append(" ");
         sb.append(a.getParametersDescription());
         sb.append("\nor\n");
         sb.append(CMD_PREFIX);
         sb.append(a.getCommandName());
         sb.append(" ");
         sb.append(a.getParametersDescription());
      } else {
         sb.append("\nUsage:\n");
         sb.append(CMD_PREFIX);
         sb.append(a.getCommandName());
         sb.append(" ");
         sb.append(a.getParametersDescription());
      }
   }
}
