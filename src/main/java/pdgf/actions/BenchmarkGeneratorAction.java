package pdgf.actions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.ArrayBlockingQueue;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.Timer;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Project;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;
import pdgf.util.text.suggest.MySpellChecker;

public class BenchmarkGeneratorAction extends Action {
   private boolean initialized = false;

   public BenchmarkGeneratorAction() {
      super(
         "benchmarkGenerator",
         "bm",
         "{<TableName>:<FieldName> <time>(optional)} OR <TableName> <time>(optional) OR {ALL <time>}",
         "Benchmarks a generator for a specified field in a table (must be configured via xml) or if the first parameter equals \"ALL\", generators of all fields and tables are benchmarkt. For both uses you can specified the  <time> in ms a benchmark should run",
         2,
         3,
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
         long benchTime = 3000L;
         if (tokens.length >= 3 && tokens[2] != null && !tokens[2].isEmpty()) {
            try {
               benchTime = Long.parseLong(tokens[2]);
            } catch (NumberFormatException var14) {
               throw new ActionRunPreconditionException(" second parameter <time> is not a number. Value was: '" + tokens[2] + "'");
            }
         } else if (tokens[1].equals("ALL") && tokens[2] != null && !tokens[2].isEmpty()) {
            try {
               benchTime = Long.parseLong(tokens[2]);
            } catch (NumberFormatException var13) {
               throw new ActionRunPreconditionException(" second parameter <time> is not a number. Value was: '" + tokens[2] + "'");
            }
         }

         if (tokens[1].equals("ALL")) {
            Table[] tables = project.getTables();

            for (Table table : tables) {
               try {
                  BenchmarkGeneratorAction.BenchResult result = this.benchmarkTable(benchTime, table);
                  this.log.info(this.formatBenchmarkResult(table.getName() + ";ALL;ALL;", result));
               } catch (Exception var12) {
                  this.log.warn("Error benchmarking table:" + table + " Cause: " + var12.getMessage(), var12);
               }
            }
         } else if (tokens[1].contains(":")) {
            String[] tableAndField = tokens[1].split(":");
            this.benchmarkAGenerator(tableAndField[0], tableAndField[1], benchTime);
         } else {
            BenchmarkGeneratorAction.BenchResult result = this.benchmarkTable(benchTime, tokens[1]);
            StringBuilder line = new StringBuilder();
            line.append("Average over all fields:\n");
            line.append(result.iterations * 1000L / (result.duration + 1L));
            line.append(";vals/s;");
            line.append(NumberUtils.formatBytesPerMillisecond(result.duration, result.bytesGenerated));
            this.log.info(line.toString());
         }
      }
   }

   public BenchmarkGeneratorAction.BenchResult benchmarkTable(long benchTime, String table) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      Project project = Controller.getInstance().getProject();
      Table t = project.getTable(table);
      if (t == null) {
         String suggestions = "";

         try {
            String[] suggest = MySpellChecker.suggest(table, 3, project.getTables());

            for (int i = 0; i < suggest.length; i++) {
               suggestions = suggestions + "\n\t" + suggest[i];
            }
         } catch (IOException var9) {
            var9.printStackTrace();
         }

         throw new ActionRunPreconditionException(
            "ERROR! Command: \""
               + this.command
               + "\" cannot be executed because: table '"
               + table
               + "' does not exist. "
               + (suggestions.isEmpty() ? "" : "\nSuggestions:" + suggestions)
         );
      } else {
         return this.benchmarkTable(benchTime, t);
      }
   }

   public BenchmarkGeneratorAction.BenchResult benchmarkTable(long benchTime, Table table) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      Field[] fields = table.getFields();
      int len = fields.length;
      long duration = 0L;
      long bytesGenerated = 0L;
      long iterations = 0L;

      for (Field field : fields) {
         BenchmarkGeneratorAction.BenchResult r = this.benchmarkAGenerator(benchTime, field);
         if (r != null) {
            duration += r.duration;
            bytesGenerated += r.bytesGenerated;
            iterations += r.iterations;
         }
      }

      return new BenchmarkGeneratorAction.BenchResult(duration / len, iterations / len, bytesGenerated / len, Object.class);
   }

   private boolean benchmarkAGenerator(String table, String field, long benchTime) throws ConfigurationException, XmlException, ActionRunPreconditionException {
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
            this.benchmarkAGenerator(benchTime, f);
            return true;
         }
      }
   }

   private BenchmarkGeneratorAction.BenchResult benchmarkAGenerator(long benchTime, Field f) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      if (f != null && !f.getName().equals("FAKEFIELD")) {
         BenchmarkGeneratorAction.BenchResult result = this.benchmarkGenerator(benchTime, f);
         if (result == null) {
            return null;
         } else {
            StringBuilder name = new StringBuilder();
            name.append(f.getParent().getName());
            name.append(";");
            name.append(f.getName());
            name.append(";");
            name.append(f.getGenerator().getName());
            name.append(";");
            String line = this.formatBenchmarkResult(name.toString(), result);
            this.log.info(line);
            return result;
         }
      } else {
         return null;
      }
   }

   protected String formatBenchmarkResult(String name, BenchmarkGeneratorAction.BenchResult result) {
      StringBuilder line = new StringBuilder();
      line.append(name);
      line.append(result.duration == 0L ? "" : result.iterations * 1000L / result.duration);
      line.append(";vals/s;");
      String[] tmp = NumberUtils.formatBytesPerMillisecond(result.duration, result.bytesGenerated).split(" ");
      line.append(tmp[0]).append(";").append(tmp[1]);
      line.append(";");
      line.append(result.getReturnType().getName());
      return line.toString();
   }

   public BenchmarkGeneratorAction.BenchResult benchmarkGenerator(long benchTime, Field f) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      if (!this.initialized) {
         this.checkStartPreconditions();
         Controller.getInstance().getDataGenerator().initialize();
         this.initialized = true;
      }

      GenerationContext gc = new GenerationContext();
      gc.setUpdateID(0);
      FieldValueDTO fv = f.getNewFieldValueDTO();
      long bytes = 0L;
      int updateID = 0;
      long[] sampleIDS = new long[100];
      UpdateBlackBox upBB = f.getParent().getUpdateBlackBox();

      try {
         if (upBB != null) {
            ArrayBlockingQueue<WorkUnit> updatesQueue = new ArrayBlockingQueue<>(sampleIDS.length);
            upBB.getUpdates(updateID, updatesQueue, 1, 1).start();
            ArrayList<Update> arrayList = new ArrayList<>();

            WorkUnit wu;
            try {
               while (!(wu = updatesQueue.take()).updates[0].isLastUpdate() && arrayList.size() <= sampleIDS.length) {
                  arrayList.add(wu.updates[0]);
               }
            } catch (InterruptedException var23) {
               this.log.fatal(var23);
            }

            Update[] updates = arrayList.toArray(new Update[1]);
            int updateCount = updates.length;
            gc.setUpdateID(updateID);
            int i = 1;
            Timer t = new Timer(benchTime, "BenchmarkGenerator");
            t.start();

            Long start;
            for (start = System.currentTimeMillis(); t.isRunning(); i++) {
               int curRow = i % updateCount;
               Update curUpdate = updates[curRow];
               gc.setRowIDinfo(curRow, curRow);
               f.getGenerator().testGenerator(curUpdate.getId(), curUpdate.getUpdateID(), curRow, fv, gc);
               bytes += StaticHelper.countBytes(fv.getValue());
            }

            return new BenchmarkGeneratorAction.BenchResult(
               System.currentTimeMillis() - start, i, bytes, (Class<? extends Object>)(fv.getValue() != null ? fv.getValue().getClass() : Object.class)
            );
         } else {
            long rows = f.getParent().getSize();
            gc.setUpdateID(updateID);
            long i = 1L;
            Timer t = new Timer(benchTime, "BenchmarkGenerator");
            t.start();

            Long start;
            for (start = System.currentTimeMillis(); t.isRunning(); i++) {
               long curRow = i % rows;
               gc.setRowIDinfo(curRow, curRow);
               f.getGenerator().testGenerator(curRow, updateID, curRow, fv, gc);
               bytes += StaticHelper.countBytes(fv.getValue());
            }

            return new BenchmarkGeneratorAction.BenchResult(
               System.currentTimeMillis() - start, i, bytes, (Class<? extends Object>)(fv.getValue() != null ? fv.getValue().getClass() : Object.class)
            );
         }
      } catch (Exception var24) {
         this.log.info(var24.getMessage(), var24);
         return null;
      }
   }

   public class BenchResult {
      long duration;
      long iterations;
      long bytesGenerated;
      private Class<? extends Object> returnType;

      public long getDuration() {
         return this.duration;
      }

      public void setDuration(long duration) {
         this.duration = duration;
      }

      public long getIterations() {
         return this.iterations;
      }

      public void setIterations(long iterations) {
         this.iterations = iterations;
      }

      public long getBytesGenerated() {
         return this.bytesGenerated;
      }

      public void setBytesGenerated(long bytesGenerated) {
         this.bytesGenerated = bytesGenerated;
      }

      public BenchResult(long duration, long iterations, long bytesGenerated, Class<? extends Object> type) {
         this.duration = duration;
         this.iterations = iterations;
         this.bytesGenerated = bytesGenerated;
         this.returnType = type;
      }

      public void setReturnType(Class<? extends Object> returnType) {
         this.returnType = returnType;
      }

      public Class<? extends Object> getReturnType() {
         return this.returnType;
      }
   }
}
