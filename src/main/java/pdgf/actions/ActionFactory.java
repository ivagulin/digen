package pdgf.actions;

import java.util.HashMap;
import pdgf.common.io.resources.ResourceManager;
import pdgf.util.ElementFactory;

public final class ActionFactory {
   private static HashMap<String, Class<Action>> commands = buildActionClassMap(staticMap());
   public static final char CMD_PREFIX = '-';
   public static final String CMD_PREFIX_AsString = "-";

   public void INITIALIZE(ResourceManager resouceManager) {
   }

   private static Class<Action>[] staticMap() {
      return new Class[]{
         ExitAction.class,
         ListPropertiesAction.class,
         LoadPluginsAction.class,
         NoShellAction.class,
         SetCloseWhenDoneAction.class,
         SetNodeCountAction.class,
         SetNodeNumberAction.class,
         SetOutputPathAction.class,
         SetPropertyAction.class,
         SetScaleFactorAction.class,
         SetWorkersAction.class,
         ShowHelpAction.class,
         AutoProgressAction.class,
         ShowProgressAction.class,
         StartAction.class,
         StopAction.class,
         VerboseAction.class,
         LicenseAction.class
      };
   }

   private static HashMap<String, Class<Action>> buildActionClassMap(Class<Action>[] actionClasses) {
      HashMap<String, Class<Action>> temp = new HashMap<>();

      for (Class<Action> currentClass : actionClasses) {
         try {
            Action actionClass = ElementFactory.instance().getElementInstance(currentClass, Action.class);
            Class<Action> overwrite = temp.put(actionClass.getCommandName().toLowerCase(), currentClass);
            if (overwrite != null) {
               throw new InstantiationError(
                  "Duplicate command name '"
                     + actionClass.getCommandName().toLowerCase()
                     + "' . Command: "
                     + overwrite
                     + " and "
                     + currentClass
                     + " use the same command name!"
               );
            }

            if (actionClass.getMnemonic() != null && !actionClass.getMnemonic().isEmpty()) {
               overwrite = temp.put(actionClass.getMnemonic().toLowerCase(), currentClass);
               if (overwrite != null) {
                  throw new InstantiationError(
                     "Duplicate command Mnemonic key '"
                        + actionClass.getMnemonic().toLowerCase()
                        + "' . Command: "
                        + overwrite
                        + " and "
                        + currentClass
                        + " use the same mnemonic!"
                  );
               }
            }
         } catch (ClassNotFoundException var8) {
            throw new InstantiationError(var8.getMessage());
         }
      }

      return temp;
   }

   public static Action get(String lowerCase) {
      Class<Action> c = commands.get(lowerCase.toLowerCase());
      if (c != null) {
         try {
            return c.newInstance();
         } catch (InstantiationException var3) {
            var3.printStackTrace();
         } catch (IllegalAccessException var4) {
            var4.printStackTrace();
         }
      }

      return null;
   }

   public static String[] getCommandNames() {
      return commands.keySet().toArray(new String[0]);
   }

   public static char getCmdPrefix() {
      return '-';
   }
}
