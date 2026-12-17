package pdgf.actions;

import java.io.IOException;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;

public class PauseAction extends Action {
   public PauseAction() {
      super("pause", "b", "", "pauses (breaks) the data generation on this node, if supported by scheduler", 0, 210);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, IOException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      this.checkStartPreconditions();
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (!dataGen.isStarted()) {
         this.log.warn("Data generation not started. Nothing to pause.");
      } else if (!dataGen.pause()) {
         this.log.warn("Pause command failed");
      }
   }
}
