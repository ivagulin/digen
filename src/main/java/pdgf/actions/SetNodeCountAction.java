package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;

public class SetNodeCountAction extends Action {
   private static final String shortCmd = "nc";
   private static final String longCmd = "nodeCount";

   public SetNodeCountAction() {
      super("nodeCount", "nc", "<number>", "number of participating Data Generation Nodes", 1, 1, 11);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      Project project = Controller.getInstance().getProject();
      if (!dataGen.isStarted()) {
         int number = Integer.MIN_VALUE;
         number = this.getNodeCount(tokens);
         this.log.warn("Set nodeCount from " + project.getNodeCount() + " to " + number + "...");
         project.setNodeCount(number);
         dataGen.configChanged(project.isSchemaConfigLoaded(), project.isGenerationConfigLoaded());
         this.log.warn("OK");
      } else {
         throw new ActionRunPreconditionException("Cannot change node count while data generation process is running");
      }
   }

   public int getNodeCount(String[] tokens) throws ActionRunPreconditionException {
      int number = Integer.parseInt(tokens[1]);
      if (number < 1) {
         throw new ActionRunPreconditionException("ERROR! NodeCount \"" + tokens[1] + "\" must be between [1, " + Integer.MAX_VALUE + "] ");
      } else {
         return number;
      }
   }
}
