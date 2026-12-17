package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public class TestGeneratorAction extends Action {
   public TestGeneratorAction() {
      super(
         "testGen",
         "tg",
         "<TableName> <FieldName> <iterations>(optional)",
         "Tests the generator (configured via xml) for the specified  field in specified table <iteration> times and ouputs his generated value",
         2,
         3,
         109
      );
   }

   @Override
   public void execute(String[] tokens) throws Exception {
      this.checkParamQuantity(tokens);
      String table = tokens[1];
      String field = tokens[2];
      int iterations = 10;
      if (tokens.length >= 4 && tokens[3] != null && !tokens[3].isEmpty()) {
         iterations = Integer.parseInt(tokens[3]);
      }

      Generator toTest = this.getField(table, field).getGenerator();
      StringBuilder sb = new StringBuilder();
      sb.append("Generator trace of ").append(toTest).append("\n");
      this.ensureDGInitialized();
      this.log.warn(sb.toString());
      String[] result = this.testGenerator(table, field, iterations);
      StaticHelper.printGeneratorStatsAndReferences(toTest, "", sb, false, 1);

      for (int j = 0; j < result.length; j++) {
         this.log.warn(j + 1 + ": " + result[j]);
      }
   }

   public String[] testGenerator(String table, String field, int iterations) throws Exception {
      Field f = this.getField(table, field);
      return this.testGenerator(iterations, f);
   }

   public Field getField(String table, String field) throws ActionRunPreconditionException {
      Project project = Controller.getInstance().getProject();
      Table t = project.getTable(table);
      if (t == null) {
         throw new ActionRunPreconditionException(
            "ERROR! Command: \"" + new TestGeneratorAction().getCommandName() + "\" cannot be executed because: table " + table + " does not exist"
         );
      } else {
         Field f = t.getField(field);
         if (f == null) {
            throw new ActionRunPreconditionException(
               "ERROR! Command: \"" + new TestGeneratorAction().getCommandName() + "\" cannot be executed because: field " + field + " does not exist"
            );
         } else {
            return f;
         }
      }
   }

   public String[] testGenerator(int iterations, Field f) throws Exception {
      this.ensureDGInitialized();
      GenerationContext gc = new GenerationContext();
      gc.setUpdateID(0);
      FieldValueDTO fv = f.getNewFieldValueDTO();
      String[] result = new String[iterations];
      long bytes = 0L;
      int updateID = 0;
      long[] sampleIDS = new long[iterations];
      UpdateBlackBox upBB = f.getParent().getUpdateBlackBox();
      long rows;
      if (upBB != null) {
         updateID = f.getParent().getUpdateFirstID();
         if (updateID < 1 && f.getParent().getUpdateLastID() > 0) {
            updateID++;
         }

         long maxID = upBB.getMaxID(updateID);
         rows = upBB.getRowsInUpdate(updateID);
         long newCount = upBB.getNewIDsCountInUpdate(updateID);
         long changeCount = upBB.getChangedIDsCountInUpdate(updateID);
         long delCount = upBB.getDeletedIDsCountInUpdate(updateID);
         long rowsInUpdate = upBB.getRowsInUpdate(updateID);
         double divisor = rowsInUpdate / sampleIDS.length;
         newCount = (long)(newCount / divisor);
         changeCount = (long)(changeCount / divisor);
         delCount = (long)(delCount / divisor);
         int pos = 0;

         while (pos < sampleIDS.length) {
            for (int j = 0; j < newCount && pos < sampleIDS.length; j++) {
               sampleIDS[pos++] = upBB.getNewID(updateID, j);
            }

            for (int j = 0; j < changeCount && pos < sampleIDS.length; j++) {
               sampleIDS[pos++] = upBB.getChangedID(updateID, j);
            }

            for (int j = 0; j < delCount && pos < sampleIDS.length; j++) {
               sampleIDS[pos++] = upBB.getDeletedID(updateID, j);
            }
         }
      } else {
         rows = f.getParent().getSize();
         long maxID = rows - 1L;
      }

      gc.setUpdateID(updateID);

      for (int i = 0; i < iterations; i++) {
         long curRow = i % rows;
         gc.setRowIDinfo(curRow, curRow);
         if (upBB != null) {
            long curID = sampleIDS[i % sampleIDS.length];
         }

         f.getGenerator().testGenerator(i, 0, curRow, fv, gc);
         result[i] = fv.toString();
      }

      return result;
   }

   public void ensureDGInitialized() throws ConfigurationException, XmlException, ActionRunPreconditionException {
      this.checkStartPreconditions();
      DataGenerator dg = Controller.getInstance().getDataGenerator();
      if (!dg.isInitialized()) {
         Controller.getInstance().getDataGenerator().initialize();
      }
   }
}
