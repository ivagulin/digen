package pdgf.actions;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.scheduler.SchedulerIF;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;
import pdgf.plugin.Generator;
import pdgf.plugin.Output;
import pdgf.plugin.PDGFPlugin;
import pdgf.util.ElementFactory;

public class ListPluginsAction extends Action {
   public ListPluginsAction() {
      super(
         "pluginList",
         "pl",
         "one parameter: 'ALL' or  <plugin-number> or <classname> or <category> || two parameters: <category> <number> ",
         "No parameter: displays list of all available plugins || Parameter: <category> displays list of available plugins belonging to specified category. || If a plugin class-name/number is provided, displays plugin details. Permitted values for <category>: { generator | distribution | output | scheduler | random}",
         0,
         2
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      if (tokens == null) {
         throw new ActionRunPreconditionException("No parameters given.");
      } else if (tokens.length < 2) {
         Class superClass = PDGFPlugin.class;
         List<Class> plugins = getPlugins(superClass);
         this.printPlugins(plugins, superClass, true, true);
         int pos = plugins.size() - 1;
         this.log
            .warn(
               "Tip: for example type: '"
                  + this.getMnemonic()
                  + " "
                  + pos
                  + "' , to display detailed information for the plugin on position "
                  + pos
                  + ": "
                  + getPluginAtListPosition(pos, plugins).getName()
            );
      } else {
         if (tokens.length == 2) {
            String param = tokens[1];
            int pluginNr = this.getPluginNumber(param);
            if (pluginNr >= 0) {
               Class superClass = PDGFPlugin.class;
               List<Class> plugins = getPlugins(superClass);
               this.log.warn(PluginDetailAction.pluginDetailsToString(getPluginAtListPosition(pluginNr, plugins)));
               return;
            }

            if (param.equalsIgnoreCase("all")) {
               Class superClass = PDGFPlugin.class;
               List<Class> plugins = getPlugins(superClass);

               for (int i = 0; i < plugins.size(); i++) {
                  try {
                     this.log
                        .warn("\n\n###########Plugin " + i + "##########\n" + PluginDetailAction.pluginDetailsToString(getPluginAtListPosition(i, plugins)));
                  } catch (Throwable var8) {
                     var8.printStackTrace();
                  }
               }
            } else {
               Class superClass = this.getPluginSuperClass(param);
               List<Class> plugins = getPlugins(superClass);
               if (plugins.size() > 0) {
                  this.printPlugins(plugins, superClass, true, true);
                  int pos = plugins.size() - 1;
                  this.log
                     .warn(
                        "Tip:  type: '"
                           + this.getMnemonic()
                           + " "
                           + param
                           + " "
                           + pos
                           + "' , to display detailed information for the plugin on position "
                           + pos
                           + ": "
                           + getPluginAtListPosition(pos, plugins).getName()
                     );
               } else {
                  try {
                     this.log.warn(PluginDetailAction.pluginDetailsToString(param));
                     return;
                  } catch (ClassNotFoundException var9) {
                     var9.printStackTrace();
                     this.log.warn("No plugins found matching: '" + param + "'");
                  }
               }
            }
         } else if (tokens.length == 3) {
            String paramx = tokens[1];
            Class superClass = this.getPluginSuperClass(paramx);
            List<Class> plugins = getPlugins(superClass);
            int pluginNrx = this.getPluginNumber(tokens[2]);
            if (pluginNrx >= 0) {
               this.log.warn(PluginDetailAction.pluginDetailsToString(getPluginAtListPosition(pluginNrx, plugins)));
            }
         }
      }
   }

   public static Class getPluginAtListPosition(int pluginNr, List<Class> plugins) throws ActionRunPreconditionException {
      if (pluginNr >= plugins.size()) {
         throw new ActionRunPreconditionException("Plugin number '" + pluginNr + "' does not exist. Valid range: [0, " + plugins.size() + "]");
      } else {
         return plugins.get(pluginNr);
      }
   }

   private void printAllPlugins() {
      Class superClass = PDGFPlugin.class;
      List<Class> plugins = getPlugins(superClass);
      this.printPlugins(plugins, superClass, true, true);
   }

   public void printPlugins(List<Class> plugins, Class pluginSuperclass, boolean header, boolean withCoreClasses) {
      if (header) {
         this.log.warn(String.format("%n%3s |%-20s| %s\n", "Nr.", "Plugin type", "Plugin name"));
      }

      HashSet<String> dupplicateDetector = new HashSet<>();
      int pos = 0;

      for (Class<?> currentPluginClass : plugins) {
         String pluginClassName = currentPluginClass.getName();
         if (!dupplicateDetector.contains(pluginClassName)) {
            dupplicateDetector.add(pluginClassName);
            this.log.warn(String.format("%3s: %-20s| %s", pos++, currentPluginClass.getSuperclass().getSimpleName(), pluginClassName));
         }
      }
   }

   private int getPluginNumber(String param) {
      try {
         return Integer.parseInt(param);
      } catch (NumberFormatException var3) {
         return -1;
      }
   }

   public Class getPluginSuperClass(String type) throws ActionRunPreconditionException {
      Class c;
      if (type.equalsIgnoreCase("ALL")) {
         c = PDGFPlugin.class;
      } else if (type.equalsIgnoreCase(Generator.class.getSimpleName())) {
         c = Generator.class;
      } else if (type.equalsIgnoreCase(Distribution.class.getSimpleName())) {
         c = Distribution.class;
      } else if (type.equalsIgnoreCase(SchedulerIF.class.getSimpleName())) {
         c = SchedulerIF.class;
      } else if (type.equalsIgnoreCase(AbstractPDGFRandom.class.getSimpleName()) || type.equalsIgnoreCase("random")) {
         c = AbstractPDGFRandom.class;
      } else if (type.equalsIgnoreCase(Output.class.getSimpleName())) {
         c = Output.class;
      } else {
         try {
            c = ElementFactory.instance().getElementClass(type, Element.class);
         } catch (ClassNotFoundException var5) {
            throw new ActionRunPreconditionException(var5.getMessage());
         }
      }

      return c;
   }

   public static List<Class> getPlugins() {
      return getPlugins(PDGFPlugin.class);
   }

   public static List<Class> getPlugins(Class superclass) {
      List<Class> classes = Controller.getInstance().getResourceManager().findSubclasses(superclass);
      Collections.sort(classes, new Comparator<Class>() {
         public int compare(Class o1, Class o2) {
            String class1 = o1.getSuperclass().getSimpleName();
            String class2 = o2.getSuperclass().getSimpleName();
            int compare = class1.compareTo(class2);
            if (compare == 0) {
               compare = o1.getName().compareTo(o2.getName());
            }

            return compare;
         }
      });
      return classes;
   }
}
