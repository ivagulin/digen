package pdgf.actions;

import org.apache.log4j.Appender;
import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import pdgf.Log4jManager;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ActionRunPreconditionException;

public class VerboseAction extends Action {
   public VerboseAction() {
      super(
         "v",
         "verbosity",
         "<none>; <LogLevel>(optional);  <appenderName> <LogLevel>(optional)",
         "Without parameters: enables verbose mode. Optionally you can specifiy the desired verbosity level for the STDUOUT appender: ALL, OFF, FATAL, ERROR, WARN, INFO(default), DEBUG, TRACE.",
         0,
         2,
         0
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException {
      Logger root = Logger.getRootLogger();
      if (tokens.length == 1) {
         Logger.getRootLogger().setLevel(Level.DEBUG);
         Log4jManager.activateDebugConsoleLogger(Level.DEBUG, Level.DEBUG, true);
         this.log.warn("set verbosity to: " + Logger.getRootLogger().getLevel());
      } else if (tokens.length == 2) {
         String level = tokens[1];
         Appender appender = root.getAppender("STDOUT");
         this.setLevelOnAppender(appender, level);
      } else if (tokens.length == 2) {
         Appender appender = root.getAppender(tokens[1]);
         if (appender == null) {
            throw new ActionRunPreconditionException("Appender '" + appender + "' not found");
         }

         String level = tokens[2];
         this.setLevelOnAppender(appender, level);
      }
   }

   private void setLevelOnAppender(Appender appender, String level) throws ActionRunPreconditionException {
      if (level.equalsIgnoreCase("ALL")) {
         Log4jManager.setLevelOnAppender(appender, Level.ALL, Level.ALL, true);
         Log4jManager.activateDebugConsoleLogger(Level.DEBUG, Level.FATAL, true);
      } else if (level.equalsIgnoreCase("DEBUG")) {
         Log4jManager.setLevelOnAppender(appender, Level.DEBUG, Level.FATAL, true);
         Log4jManager.activateDebugConsoleLogger(Level.DEBUG, Level.DEBUG, true);
      } else if (level.equalsIgnoreCase("ERROR")) {
         Log4jManager.setLevelOnAppender(appender, Level.ERROR, Level.FATAL, true);
         Log4jManager.activateDebugConsoleLogger(Level.ALL, Level.ALL, false);
      } else if (level.equalsIgnoreCase("FATAL")) {
         Log4jManager.setLevelOnAppender(appender, Level.FATAL, Level.FATAL, true);
         Log4jManager.activateDebugConsoleLogger(Level.ALL, Level.ALL, false);
      } else if (level.equalsIgnoreCase("INFO")) {
         Log4jManager.setLevelOnAppender(appender, Level.FATAL, Level.FATAL, true);
         Log4jManager.activateDebugConsoleLogger(Level.ALL, Level.ALL, false);
      } else if (level.equalsIgnoreCase("OFF")) {
         Log4jManager.setLevelOnAppender(appender, Level.OFF, Level.OFF, true);
      } else if (level.equalsIgnoreCase("TRACE")) {
         Log4jManager.setLevelOnAppender(appender, Level.TRACE, Level.FATAL, true);
         Log4jManager.activateDebugConsoleLogger(Level.TRACE, Level.DEBUG, true);
      } else {
         if (!level.equalsIgnoreCase("WARN")) {
            throw new ActionRunPreconditionException("Level '" + level + "' not found");
         }

         Log4jManager.setLevelOnAppender(appender, Level.WARN, Level.FATAL, true);
         Log4jManager.activateDebugConsoleLogger(Level.ALL, Level.ALL, false);
      }

      this.log.warn("set verbosity of " + appender.getName() + " to: " + level);
   }
}
