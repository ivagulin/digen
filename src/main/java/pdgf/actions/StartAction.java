package pdgf.actions;

import java.io.IOException;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.DataGenerationException;

public class StartAction extends Action {
   public StartAction() {
      super(
         "start",
         "s",
         "<tableName> <tableName:updateIDToStart>...(optional)",
         "starts data generation on this node. Optionally you can specify  one or more tables to generate. All others will be excluded.",
         0,
         Integer.MAX_VALUE,
         200
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, IOException, ActionRunPreconditionException, DataGenerationException {
      this.checkParamQuantity(tokens);
      this.checkStartPreconditions();
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (dataGen.isStarted()) {
         throw new ActionRunPreconditionException("Cannot start again while data generation process is already running");
      } else {
         if (tokens.length > 1) {
            Project p = Controller.getInstance().getProject();

            for (Table table : p.getTables()) {
               table.setExcluded(true);
            }

            StringBuilder sb = new StringBuilder("Selected generation mode: Generating only tables: ");

            for (int i = 1; i < tokens.length; i++) {
               String tableName = tokens[i];
               int userSetStartingPoint = -1;
               if (tableName.contains(":")) {
                  String[] splits = tableName.split(":");
                  tableName = splits[0];
                  if (splits.length < 2) {
                     throw new ActionRunPreconditionException("Argument 'fieldName' after: '" + tableName + "' is missing");
                  }

                  try {
                     userSetStartingPoint = Integer.parseInt(splits[1]);
                  } catch (NumberFormatException var10) {
                     throw new ActionRunPreconditionException("UpdateID of <Table:updateIDToStart> pair '" + tokens[i] + "' is not a number.");
                  }
               }

               Table t = p.getTable(tableName);
               if (t == null) {
                  throw new ActionRunPreconditionException("Table '" + tableName + "' does not exist.");
               }

               if (userSetStartingPoint >= 0) {
                  if (!t.isIncrementalUpdate()) {
                     throw new ActionRunPreconditionException(
                        "Table '"
                           + tableName
                           + "' is not an incremental update table. You must not specify an updateIDToStart parameter in <Table:updateIDToStart> = '"
                           + tokens[i]
                           + "'"
                     );
                  }

                  if (userSetStartingPoint > t.getUpdateLastID()) {
                     throw new ActionRunPreconditionException(
                        "UpdateID of Table:updateIDToStart pair '" + tokens[i] + "' must be between [0, " + t.getUpdateLastID() + " ]"
                     );
                  }

                  t.setUpdateFirstID(userSetStartingPoint);
               }

               t.setExcluded(false);
               sb.append("'");
               sb.append(tableName);
               sb.append("',");
            }

            sb.setLength(sb.length() - 1);
            this.log.warn(sb.toString());
         }

         dataGen.start();
      }
   }
}
