package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;

public class SetWorkersAction extends Action {
   public SetWorkersAction() {
      super("workers", "w", "<number>", "number of threads/workers to be used (optional). Overrides automatic worker determination by cpu count", 1, 1);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ConfigurationException, ActionRunPreconditionException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      Project project = Controller.getInstance().getProject();
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (!dataGen.isStarted()) {
         int number = Integer.MIN_VALUE;

         try {
            number = Integer.parseInt(tokens[1]);
         } catch (NumberFormatException var6) {
         }

         if (number < 1) {
            throw new ActionRunPreconditionException("ERROR! Workers \"" + tokens[1] + "\" must be >=1 ");
         } else {
            if (project.getWorkers() < 0) {
               this.log.warn("Set Workers to: " + number);
            } else {
               this.log.warn("Set Workers from " + project.getWorkers() + " to: " + number);
            }

            project.setWorkers(number);
            dataGen.configChanged(project.isSchemaConfigLoaded(), project.isGenerationConfigLoaded());
         }
      } else {
         throw new ActionRunPreconditionException("Cannot change worker count while data generation proccess is running");
      }
   }
}
