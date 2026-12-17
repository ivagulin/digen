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
import pdgf.core.exceptions.InvalidElementException;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public class PrintReferencesAction extends Action {
   public PrintReferencesAction() {
      super(
         "printReferences",
         "pr",
         "<tableName (optional)>  <fieldName(optional)>",
         "Prints reference tree for the whole project or if specified: the selected table/field",
         0,
         20,
         109
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, InvalidElementException, ConfigurationException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      DataGenerator dg = Controller.getInstance().getDataGenerator();
      dg.initRootProject();
      Project project = dg.getProject();
      if (!project.isInitialized()) {
         throw new ActionRunPreconditionException("Project not initialized");
      } else {
         if (tokens.length == 1) {
            this.log.warn("Generator References\n" + StaticHelper.printGenStatisticsProject(project, false));
         } else if (tokens.length == 2) {
            Table t = this.getTable(tokens[1], project);
            this.log.warn("Generator References\n" + StaticHelper.printGenStatisticsTable(t, false));
         } else if (tokens.length == 3) {
            Generator g = this.getField(tokens[1], tokens[2], project).getGenerator();
            this.log.warn("Generator References\n" + StaticHelper.printGeneratorStatsAndReferences(g, false));
         }
      }
   }

   private Field getField(String table, String field, Project project) throws InvalidElementException {
      Table t = this.getTable(table, project);
      Field f = t.getField(field);
      if (f == null) {
         throw new InvalidElementException(
            "ERROR! Command: \"" + new PrintReferencesAction().getCommandName() + "\" cannot be executed because: field " + field + " does not exist"
         );
      } else {
         return f;
      }
   }

   private Table getTable(String table, Project project) throws InvalidElementException {
      Table t = project.getTable(table);
      if (t == null) {
         throw new InvalidElementException(
            "ERROR! Command: \"" + new PrintReferencesAction().getCommandName() + "\" cannot be executed because: table " + table + " does not exist"
         );
      } else {
         return t;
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
