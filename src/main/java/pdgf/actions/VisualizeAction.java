package pdgf.actions;

import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.GeneratorDependencyGraphVisualizer;

public class VisualizeAction extends Action {
   public VisualizeAction() {
      super(
         "visualize",
         "vis",
         "{<TableName>:<FieldName>)} OR <TableName>  OR {ALL}",
         "graphical visualize selected Table/Field(s) as a dependency graph",
         1,
         2,
         110
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException {
      Project project = Controller.getInstance().getProject();
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (dataGen.isStarted()) {
         throw new ActionRunPreconditionException("Cannot benchmark while data generation proccess is running");
      } else {
         this.checkParamQuantity(tokens);
         this.checkStartPreconditions();
         this.ensureInitialized();
         if (tokens[1].equals("ALL")) {
            Table[] tables = project.getTables();

            for (Table table : tables) {
               try {
                  this.visualizeTable(table);
               } catch (Exception var10) {
                  this.log.warn("Error benchmarkint tabel:" + table);
               }
            }
         } else if (tokens[1].contains(":")) {
            String[] tableAndField = tokens[1].split(":");
            this.visualizeField(tableAndField[0], tableAndField[1]);
         } else {
            this.visualizeTable(tokens[1]);
         }
      }
   }

   private void ensureInitialized() throws ConfigurationException, XmlException {
      Project project = Controller.getInstance().getProject();
      if (!project.isInitialized()) {
         Controller.getInstance().getDataGenerator().initialize();
      }
   }

   public void visualizeTable(String table) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      Project project = Controller.getInstance().getProject();
      Table t = project.getTable(table);
      if (t == null) {
         throw new ActionRunPreconditionException("ERROR! Command: \"" + this.command + "\" cannot be executed because: table " + table + " does not exist");
      } else {
         this.visualizeTable(t);
      }
   }

   public boolean visualizeField(String table, String field) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      Project project = Controller.getInstance().getProject();
      Table t = project.getTable(table);
      if (t == null) {
         this.log.error("ERROR! Command: \"" + this.command + "\" cannot be executed because: table " + table + " does not exist");
         return false;
      } else {
         Field f = t.getField(field);
         if (f == null) {
            this.log.error("ERROR! Command: \"" + this.command + "\" cannot be executed because: field " + field + " does not exist");
            return false;
         } else {
            try {
               new GeneratorDependencyGraphVisualizer().visualizeField(t, f);
               return true;
            } catch (Throwable var7) {
               var7.printStackTrace();
               throw new ConfigurationException("This action requires the missing library 'jgraphx.jar'.");
            }
         }
      }
   }

   private void visualizeTable(Table table) throws ActionRunPreconditionException, ConfigurationException {
      try {
         new GeneratorDependencyGraphVisualizer().visualizeTable(table);
      } catch (Throwable var3) {
         var3.printStackTrace();
         throw new ConfigurationException("This action requires the missing library 'jgraphx.jar'.");
      }
   }
}
