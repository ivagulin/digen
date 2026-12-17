package pdgf;

import java.net.URL;
import org.apache.log4j.Appender;
import org.apache.log4j.BasicConfigurator;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.apache.log4j.varia.LevelRangeFilter;
import org.apache.log4j.xml.DOMConfigurator;
import pdgf.util.Constants;

public class Log4jManager {
   public static void initialize(URL cfg) {
      String logFolder = System.getProperty("pdgf.log.folder");
      if (logFolder == null || logFolder.isEmpty()) {
         System.setProperty("pdgf.log.folder", Constants.PDGF_LOG_FOLDER.toString());
      }

      String logFile = System.getProperty("pdgf.log.file");
      if (logFile == null || logFile.isEmpty()) {
         System.setProperty("pdgf.log.file", Constants.PDGF_LOG_FILE_NAME);
      }

      if (cfg == null) {
         initBasicConfigurator();
      } else {
         try {
            DOMConfigurator.configure(cfg);
         } catch (Exception var4) {
            var4.printStackTrace();
            initBasicConfigurator();
         }
      }
   }

   private static void initBasicConfigurator() {
      System.out.println("LOG4J cfg file missing. Fall back to BasicConfigurator. Do only console logging.");
      BasicConfigurator.configure();
      Logger.getRootLogger().setLevel(Level.INFO);
   }

   public static void activateDebugConsoleLogger(Level min, Level max, boolean acceptOnMatch) {
      Logger logger = Logger.getRootLogger();
      setLevelOnAppender(logger.getAppender("STDOUT_DEBUG"), min, max, acceptOnMatch);
   }

   public static void setLevelOnAppender(Appender appender, Level min, Level max, boolean acceptOnMatch) {
      Object f = appender.getFilter();
      if (f == null) {
         f = new LevelRangeFilter();
         appender.addFilter((LevelRangeFilter)f);
      }

      LevelRangeFilter range = (LevelRangeFilter)f;
      range.setAcceptOnMatch(acceptOnMatch);
      range.setLevelMin(min);
      range.setLevelMax(max);
   }
}
