package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;

public class GetSampleAction extends Action {
   private static final String DELIMITER = ";";

   public GetSampleAction() {
      super(
         "sample",
         "sa",
         "<TableName> <updateID> <row/ID>,<row/ID>,....",
         "Generates (configured via xml) for the specified  field in specified table <iteration> times and ouputs his generated value",
         3,
         Integer.MAX_VALUE,
         109
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, InvalidElementException, ConfigurationException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (dataGen.isStarted()) {
         throw new ActionRunPreconditionException("Cannot get sample while data generation proccess is running");
      } else {
         String table = tokens[1];
         int updateID = 0;

         try {
            updateID = Integer.parseInt(tokens[2]);
         } catch (NumberFormatException var9) {
            throw new ActionRunPreconditionException(" parameter 2, updateID, is not a number. Value was: " + tokens[2]);
         }

         long[] rows = new long[tokens.length - 3];

         for (int i = 0; i < rows.length; i++) {
            try {
               rows[i] = Long.parseLong(tokens[i + 3]);
            } catch (NumberFormatException var8) {
               throw new ActionRunPreconditionException(" parameter " + (i + 3) + " row/ID is not a number. Value was: " + tokens[i + 3]);
            }
         }

         RowDataDTO[] sampels = this.generateSamples(table, updateID, rows);
         this.printResult(sampels);
      }
   }

   public void printResult(RowDataDTO[] sampels) {
      StringBuilder sb = new StringBuilder();

      for (RowDataDTO rowDataDTO : sampels) {
         FieldValueDTO[] fvs = rowDataDTO.fieldValues;
         int i = 0;

         while (true) {
            sb.append(fvs[i].toString());
            if (i == sampels.length) {
               this.log.warn(sb.toString());
               sb.setLength(0);
               break;
            }

            sb.append(";");
            i++;
         }
      }
   }

   public RowDataDTO[] generateSamples(String table, int updateID, long[] rows) throws ActionRunPreconditionException, ActionRunPreconditionException, ConfigurationException, XmlException {
      Project project = Controller.getInstance().getProject();
      Table t = project.getTable(table);
      if (t == null) {
         throw new ActionRunPreconditionException(
            "ERROR! Command: \"" + new GetSampleAction().getCommandName() + "\" cannot be executed because: table " + table + " does not exist"
         );
      } else {
         this.checkStartPreconditions();
         DataGenerator dg = Controller.getInstance().getDataGenerator();
         dg.initialize();
         return new RowDataDTO[0];
      }
   }
}
