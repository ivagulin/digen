package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;

public class SetNodeNumberAction extends Action {
   public SetNodeNumberAction() {
      super("nodeNumber", "nn", "<number>", "number of this Data Generation Node", 1, 1, 12);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      Project project = Controller.getInstance().getProject();
      if (dataGen.isStarted()) {
         throw new ActionRunPreconditionException("Cannot change node number while data generation proccess is running");
      } else {
         int number = Integer.MIN_VALUE;
         number = Integer.parseInt(tokens[1]);
         if (number >= 1 && (project.getNodeCount() == Integer.MIN_VALUE || number <= project.getNodeCount())) {
            this.log.warn("Set nodeNumber from " + project.getNodeNumber() + " to " + number + "...");
            project.setNodeNumber(number);
            dataGen.configChanged(project.isSchemaConfigLoaded(), project.isGenerationConfigLoaded());
            this.log.warn("OK");
         } else {
            throw new ActionRunPreconditionException("ERROR! NodeNumber \"" + tokens[1] + "\" must be between [1, nodeCount] ");
         }
      }
   }
}
