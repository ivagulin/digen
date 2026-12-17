package pdgf.actions;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.StringTokenizer;
import pdgf.common.io.resources.ResourceManager;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.util.Constants;

public class LoadPluginsAction extends Action {
   public LoadPluginsAction() {
      super(
         "libjars",
         "lj",
         "<path to dir/file>(optional)",
         "searches in plugin and lib dir for new plugins. If path parameter is specified: search recursively in given path or load specified file. Multiple paths can be linked together with ';': e.g.: libs/;plugins/",
         0,
         1,
         2
      );
   }

   @Override
   public void execute(String[] tokens) throws FileNotFoundException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      String newPluginPath = null;
      if (tokens != null && tokens.length > 1 && !tokens[1].isEmpty()) {
         newPluginPath = tokens[1];
      }

      StringBuilder buf = new StringBuilder("(re)loaded plug-ins in locations: \n");

      for (String path : Constants.CLASSLOADING_DEFAULT_RESOURCE_LOCATIONS) {
         buf.append(path);
         buf.append(File.separatorChar);
         buf.append("; ");
      }

      List<File> foundPlugins = this.reloadPlugins();
      StringBuilder foundString = new StringBuilder();
      if (foundPlugins != null) {
         for (File file : foundPlugins) {
            foundString.append(file.getPath());
            foundString.append("\n");
         }
      }

      if (tokens != null) {
         this.log.info(buf.toString());
         this.log.debug(foundString.toString());
      } else {
         this.log.debug(buf.toString() + foundString.toString());
      }

      if (newPluginPath != null) {
         buf.setLength(0);
         buf.append("Added the following classes and jars to the class path:\n ");
         StringTokenizer st = new StringTokenizer(newPluginPath, ";");

         while (st.hasMoreTokens()) {
            foundPlugins = this.addPluginPath(st.nextToken());
            if (foundPlugins != null) {
               for (File file : foundPlugins) {
                  if (file != null) {
                     buf.append(file.getPath());
                     buf.append("\n");
                  }
               }
            }
         }

         this.log.info(buf.toString());
      }
   }

   public synchronized List<File> addPluginPath(String newPluginPath) throws FileNotFoundException {
      List<File> cpLocations = ResourceManager.findFiles(
         new File(newPluginPath), Constants.CLASSLOADING_FILETYPES, Constants.CLASSLOADING_EXCLUDE_FROM_PLUGINLOADER_REGEX
      );
      Collections.sort(cpLocations);
      ResourceManager.instance().addClasspathLocations(cpLocations);
      return cpLocations;
   }

   public List<File> reloadPlugins() throws FileNotFoundException {
      List<File> foundPlugins = new ArrayList<>();

      for (String path : Constants.CLASSLOADING_DEFAULT_RESOURCE_LOCATIONS) {
         foundPlugins.addAll(this.addPluginPath(path));
      }

      return foundPlugins;
   }
}
