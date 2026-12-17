package pdgf.actions;

import java.io.IOException;
import org.xml.sax.SAXException;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;

public class SetScaleFactorAction extends Action {
   public SetScaleFactorAction() {
      super("sf", "", "<sf>", "scale factor for the project.", 1, 1);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, SAXException {
      Project project = Controller.getInstance().getProject();
      if (tokens.length < 2) {
         this.log.warn("project main scale factor: " + (project != null ? project.getMainScaleFactor() : "-null-"));
      }

      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (dataGen.isStarted()) {
         throw new ActionRunPreconditionException("Cannot get sample while data generation proccess is running");
      } else {
         if (!project.isSchemaConfigLoaded()) {
            this.setScaleFactor(tokens, project);
         } else {
            this.log.warn("All config files must be reloaded to apply changes!\nPress <enter> to continue or any other key to abort...");

            try {
               String input = Controller.getInstance().getConsoleInputStream().readLine();
               if (input == null || input.isEmpty()) {
                  this.setScaleFactor(tokens, project);
                  ReLoadConfigAction.reloadConfigFiles();
               }
            } catch (IOException var5) {
               this.log.fatal(var5);
            }
         }
      }
   }

   protected void setScaleFactor(String[] tokens, Project project) throws ActionRunPreconditionException {
      double number = -2.1474836E9F;
      number = Double.parseDouble(tokens[1]);
      if (number < 0.0) {
         throw new ActionRunPreconditionException("scale factor \"" + tokens[1] + "\" must be between [0, " + Integer.MAX_VALUE + "] ");
      } else {
         Double oldSF = project.getMainScaleFactor();
         this.log.warn("Set project main scale factor from " + (oldSF == null ? "-notSet-" : oldSF) + " to " + number);
         project.setMainScaleFactor(number);
      }
   }
}
