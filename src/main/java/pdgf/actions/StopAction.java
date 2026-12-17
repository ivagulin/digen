package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.exceptions.ActionRunPreconditionException;

public class StopAction extends Action {
   public StopAction() {
      super("abort", "a", "", "stops data generation on this node", 0, 0, 220);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (dataGen != null && dataGen.isStarted()) {
         this.log.warn("Stopping data generation proccess");
         dataGen.stop();
      }
   }
}
