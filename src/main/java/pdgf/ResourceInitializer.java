package pdgf;

import java.io.File;
import java.io.FileFilter;
import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import pdgf.common.io.resources.ResourceManager;
import pdgf.util.Constants;

public class ResourceInitializer {
   public static ResourceManager initResouceSystem() {
      try {
         List<File> baseLocations = getResouceBaseLocations(ResourceManager.getExecutionRootFolder(Controller.class));
         List<File> cpLocations = ResourceManager.findFiles(
            baseLocations, Constants.CLASSLOADING_FILETYPES, Constants.CLASSLOADING_EXCLUDE_FROM_PLUGINLOADER_REGEX
         );
         Collections.sort(cpLocations);
         ResourceManager.instance().addClasspathLocations(cpLocations);
         return ResourceManager.instance();
      } catch (MalformedURLException var2) {
         throw new RuntimeException("Failed to initialize Resource manager", var2);
      }
   }

   public static List<File> getResouceBaseLocations(String root) throws MalformedURLException {
      List<File> baseLocations = new ArrayList<>();
      File rootfolder = new File(root);
      baseLocations.add(rootfolder);
      FileFilter directoryFilter = new FileFilter() {
         @Override
         public boolean accept(File file) {
            return file.isDirectory();
         }
      };
      File[] subDirs = rootfolder.listFiles(directoryFilter);
      if (subDirs != null) {
         for (String location : Constants.CLASSLOADING_DEFAULT_RESOURCE_LOCATIONS) {
            boolean foundLocation = false;

            for (File file : subDirs) {
               if (file.getName().equalsIgnoreCase(location)) {
                  foundLocation = true;
                  baseLocations.add(file);
                  if (Constants.DEBUG) {
                     System.out.println("getResouceBaseLocations() found dir: " + file.getName());
                  }
               }
            }

            if (!foundLocation) {
               System.out.println("getResouceBaseLocations() missing resource location folder: " + location);
               baseLocations.add(new File(location));
            }
         }
      }

      return baseLocations;
   }
}
