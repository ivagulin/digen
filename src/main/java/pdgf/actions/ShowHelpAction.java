package pdgf.actions;

import java.io.IOException;
import java.util.TreeMap;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;

public class ShowHelpAction extends Action {
   private static final String NO_PARAMETERS = "--none--";
   public static final String COMMAND_NAME = "help";

   public ShowHelpAction() {
      super("help", "h", "", "displays all available commands with a short description and needed parameters", 0, 1, 6);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, IOException, ActionRunPreconditionException, InstantiationException, IllegalAccessException {
      this.checkParamQuantity(tokens);
      if (tokens == null) {
         throw new ActionRunPreconditionException("No command given");
      } else {
         if (tokens.length > 1) {
            String commandName = tokens[1].toLowerCase();
            if (commandName.equals("42")) {
               this.log.warn("the answer to life, the universe and everything");
            } else {
               Action action;
               if ((action = ActionFactory.get(commandName)) == null) {
                  throw new ActionRunPreconditionException("The command " + tokens[1] + " is unknown. Enter help to see a list of available commands");
               }

               this.log.warn(getFullHelpForAction(action));
            }
         } else {
            this.log.warn(getActionOverview());
         }
      }
   }

   public static String getActionOverview() throws InstantiationException, IllegalAccessException {
      String PROGRAM_NAME = Controller.getInstance().getProgramName();
      char CMD_PREFIX = ActionFactory.getCmdPrefix();
      StringBuilder sb = new StringBuilder();
      sb.append("Commandline usage:\njava -jar ");
      sb.append(PROGRAM_NAME.toLowerCase());
      sb.append(".jar  <Parameters>\n\n");
      sb.append("Available Commands/command line parameters:\n");
      sb.append(String.format("%s%-13s %-10s\n%s%-14s%s\n", CMD_PREFIX, "ShortCOMMAND", "PARAMETERS", CMD_PREFIX, "LongCOMMAND", "DESCRIPTION"));
      sb.append("-----------------------------------------------\n");
      TreeMap<String, Action> sortedCommands = new TreeMap<>();
      String[] commands = ActionFactory.getCommandNames();

      for (String cmdName : commands) {
         Action tempClass = ActionFactory.get(cmdName);
         sortedCommands.put(tempClass.getCommandName(), tempClass);
      }

      for (Action action : sortedCommands.values()) {
         String firstCMD = action.getMnemonic();
         String secondCMD = action.getCommandName();
         if (firstCMD != null && !firstCMD.isEmpty()) {
            firstCMD = CMD_PREFIX + firstCMD;
            secondCMD = CMD_PREFIX + secondCMD;
         } else {
            firstCMD = CMD_PREFIX + secondCMD;
            secondCMD = "";
         }

         sb.append(
            String.format(
               "%-13s %-10s\n%-13s %s\n\n",
               firstCMD,
               action.getParametersDescription() != null && !action.getParametersDescription().isEmpty() ? action.getParametersDescription() : "--none--",
               secondCMD,
               action.getDescription()
            )
         );
      }

      sb.append("Note: some commands depend on other commands. For example: you can not start the datageneration if the config files are not loaded.");
      return sb.toString();
   }

   public static String getFullHelpForAction(Action a) {
      char CMD_PREFIX = ActionFactory.getCmdPrefix();
      StringBuilder sb = new StringBuilder();
      sb.append("Description: ");
      sb.append(a.getDescription());
      sb.append("\nCommand priority: ");
      sb.append(a.getPriority());
      sb.append(" (Default ").append(10).append(")");
      getHelpForAction(a, CMD_PREFIX, sb);
      return sb.toString();
   }

   public static String getHelpForAction(Action a) {
      char CMD_PREFIX = ActionFactory.getCmdPrefix();
      StringBuilder sb = new StringBuilder();
      getHelpForAction(a, CMD_PREFIX, sb);
      return sb.toString();
   }

   private static void getHelpForAction(Action a, char CMD_PREFIX, StringBuilder sb) {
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
