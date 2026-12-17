package pdgf.actions;

import pdgf.Controller;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.exceptions.ActionRunPreconditionException;

public class SetCloseWhenDoneAction extends Action {
   public SetCloseWhenDoneAction() {
      super(
         "closeWhenDone",
         "c",
         "<true/false>(optional)",
         "activates automatic exit of the program (when data generation is done) if no parameter is specified or sets to value of specified parameter. Default: False. ",
         0,
         1
      );
   }

   @Override
   public void execute(String[] tokens) throws ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      boolean close = true;
      if (tokens != null && tokens.length > 1 && tokens[1] != null && !tokens[1].isEmpty()) {
         close = Boolean.parseBoolean(tokens[1]);
      }

      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      this.log.warn("Set closeWhenDone from: " + dataGen.getCloseAfterFinish() + " to: " + close);
      dataGen.setCloseAfterFinish(close);
   }
}
