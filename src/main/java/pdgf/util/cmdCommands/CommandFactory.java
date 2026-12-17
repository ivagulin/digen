package pdgf.util.cmdCommands;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CommandFactory<PARRENT> {
   private Map<String, Class<? extends Command>> commands = new HashMap<>();
   private HelpCommand help;

   public CommandFactory(Class<? extends Command>... cmds) {
      this();

      for (Class<? extends Command> c : cmds) {
         this.addCommand(c);
      }
   }

   public CommandFactory() {
      this.addCommand(HelpCommand.class);
      this.help = this.getCommandInstance(HelpCommand.class);
   }

   public void addCommand(Class<? extends Command> actionClass) {
      Command actionClassInstance = this.getCommandInstance(actionClass);
      Class<? extends Command> duplicate = null;
      if ((duplicate = this.commands.get(actionClassInstance.getCommandName())) != null) {
         throw new InstantiationError(
            "Duplicate command name key '"
               + actionClassInstance.getCommandName()
               + "'. This command '"
               + actionClass
               + "' and '"
               + duplicate
               + "' use the same command name!"
         );
      } else {
         this.commands.put(actionClassInstance.getCommandName(), actionClass);
         if (actionClassInstance.getMnemonic() != null && !actionClassInstance.getMnemonic().isEmpty()) {
            if ((duplicate = this.commands.get(actionClassInstance.getMnemonic())) != null) {
               throw new InstantiationError(
                  "Duplicate command Mnemonic key '"
                     + actionClassInstance.getMnemonic()
                     + "'. This command '"
                     + actionClass
                     + "' and '"
                     + duplicate
                     + "' use the same command Mnemonic!"
               );
            }

            this.commands.put(actionClassInstance.getMnemonic(), actionClass);
         }
      }
   }

   public Class<? extends Command> getCommandClass(String name) {
      Class<? extends Command> c = this.commands.get(name);
      if (c == null) {
         throw new InstantiationError("Command '" + name + "' does not exist.");
      } else {
         return c;
      }
   }

   public Map<String, Class<? extends Command>> getCommands() {
      return Collections.unmodifiableMap(this.commands);
   }

   public <T extends Command> T getCommandInstance(Class<T> actionClass) {
      Exception ex;
      try {
         T c = (T)actionClass.newInstance();
         c.setCommandFactory(this);
         return c;
      } catch (InstantiationException var5) {
         ex = var5;
      } catch (IllegalAccessException var6) {
         ex = var6;
      }

      throw new InstantiationError(
         "Could not create a new instance of action class '" + actionClass + "' \nException: " + ex.getClass() + "\nMessage:" + ex.getMessage()
      );
   }

   public Command getCommandInstance(String name) {
      return this.getCommandInstance(this.getCommandClass(name));
   }

   public Command getCommandInstance(String name, String... args) {
      Command cmd = this.getCommandInstance(this.getCommandClass(name));
      cmd.setCommandTokens(args);
      return cmd;
   }

   public Command getCommandInstance(String... args) {
      Command cmd = this.getCommandInstance(this.getCommandClass(args[0]));
      cmd.setCommandTokens(args);
      return cmd;
   }

   public List<Command> cmdLineArgsToSortedCommandArray(String[] args) throws CommandPreconditionException {
      int arraypos = 0;
      ArrayList<Command> parsedCommands = new ArrayList<>();

      while (arraypos < args.length) {
         ArrayList<String> currentCommandArguments = new ArrayList<>();
         String cmdName = args[arraypos];
         if (!cmdName.startsWith(String.valueOf('-'))) {
            throw new CommandPreconditionException(
               "Command '" + cmdName + "' at pos " + arraypos + " does not start with the right prefix: " + '-' + "\n Args:\n" + this.printArgs(args)
            );
         }

         cmdName = cmdName.substring(1);
         currentCommandArguments.add(cmdName);
         arraypos++;

         while (arraypos < args.length && !args[arraypos].startsWith(String.valueOf('-'))) {
            currentCommandArguments.add(args[arraypos]);
            arraypos++;
         }

         parsedCommands.add(this.getCommandInstance(cmdName, currentCommandArguments.toArray(new String[currentCommandArguments.size()])));
      }

      Collections.sort(parsedCommands);
      return parsedCommands;
   }

   private String printArgs(String[] args) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < args.length; i++) {
         sb.append(i).append("\t: ").append(args[i]);
         if (i == args.length - 1) {
            return sb.toString();
         }

         sb.append("\n");
      }

      return sb.toString();
   }

   public HelpCommand getHelpCommand() {
      return this.help;
   }

   public void exec(String[] args, PARRENT markovChainBuilder) throws Exception {
      for (Command command : this.cmdLineArgsToSortedCommandArray(args)) {
         command.execute(markovChainBuilder);
      }
   }
}
