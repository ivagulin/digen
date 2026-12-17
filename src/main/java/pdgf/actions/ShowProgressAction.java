package pdgf.actions;

import java.io.IOException;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.TableProgress;
import pdgf.common.events.UpdateProgress;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dataGenerator.scheduler.ProgressStatistics;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;

public class ShowProgressAction extends Action {
   public ShowProgressAction() {
      super("printProgress", "#", " d (optional)", "display generation progress. Add argument d to display more information", 0, 0);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, IOException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      this.checkStartPreconditions();
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (!dataGen.isStarted()) {
         this.log.warn("Data generation not started. Nothing to show.");
      } else {
         MetaSchedulerProgress p = Controller.getInstance().getDataGenerator().getProgress();
         this.showProgress(p);
      }
   }

   private void showProgress(MetaSchedulerProgress p) {
      if (p != null) {
         int tableID = 0;
         int tablesCount = 0;
         String tableName = "";
         if (p.getTablesToGenerate() != null && p.getCurrentTableID() >= 0) {
            tableID = p.getCurrentTableID();
            tablesCount = p.getTablesToGenerate().length;
            tableName = p.getTablesToGenerate()[p.getCurrentTableID()];
         }

         String overallProgessFormat = "Overall %d/%d %s %s\n%s";
         this.log
            .warn(
               String.format(
                  overallProgessFormat,
                  tableID,
                  tablesCount,
                  NumberUtils.formatBytes(p.getWrittenBytes()),
                  NumberUtils.formatBytesPerMillisecond(p.getElapsedTime(), p.getWrittenBytes()),
                  ProgressStatistics.formatProgress(p)
               )
            );
         TableProgress t = p.getTableProgress();
         if (t != null) {
            if (t.isUpdateTable()) {
               String updateTableFormat = "\"%s\" update: %d [%d,%d] %s %s\n%s";
               this.log
                  .warn(
                     String.format(
                        updateTableFormat,
                        t.getCurrentTable(),
                        t.getUpdateIDCurrent(),
                        t.getUpdateIDStart(),
                        t.getUpdateIDStop(),
                        NumberUtils.formatBytes(t.getWrittenBytes()),
                        NumberUtils.formatBytesPerMillisecond(t.getElapsedTime(), t.getWrittenBytes()),
                        ProgressStatistics.formatProgress(t)
                     )
                  );
               UpdateProgress up = t.getUpdateProgress();
               if (up != null) {
                  String rowsFormat = "row: %d [%d,%d] \n%s";
                  this.log.warn(String.format(rowsFormat, up.getRowCurrent(), up.getRowStart(), up.getRowStop(), ProgressStatistics.formatProgress(up)));
               }
            } else {
               String updateTableFormat = "\"%s\"  %s %s\n";
               String progressMsg = String.format(
                  updateTableFormat,
                  t.getCurrentTable(),
                  NumberUtils.formatBytes(t.getWrittenBytes()),
                  NumberUtils.formatBytesPerMillisecond(t.getElapsedTime(), t.getWrittenBytes())
               );
               UpdateProgress up = t.getUpdateProgress();
               if (up != null) {
                  String rowsFormat = "row: %d [%d,%d] \n%s";
                  progressMsg = progressMsg
                     + String.format(rowsFormat, up.getRowCurrent(), up.getRowStart(), up.getRowStop(), ProgressStatistics.formatProgress(up));
               }

               this.log.warn(progressMsg);
            }
         }
      } else {
         this.log.warn("-currently no progress information-");
      }
   }
}
