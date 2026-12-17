package pdgf.actions;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.NumberUtils;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.ProgressEventListener;
import pdgf.common.events.TableProgress;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;

public class AutoProgressAction extends Action {
   public AutoProgressAction() {
      super("autoProgress", "ap", "<interval>(default 1000, 0 to turn off)", "auto display progress information", 0, 1, 300);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, IOException, ActionRunPreconditionException {
      this.checkParamQuantity(tokens);
      long time = Constants.GENERATION_PROGRESS_UPDATE_INTERVALL;
      if (tokens.length >= 2) {
         try {
            time = Long.parseLong(tokens[1]);
         } catch (NumberFormatException var5) {
            throw new ActionRunPreconditionException("'" + tokens[1] + "' is not a number");
         }
      }

      this.log.warn("Set auto progress update interval to " + time + "ms");
      Controller.getInstance().getDataGenerator().setGenerationProgressUpdateInterval(time);
      Controller.getInstance().getDataGenerator().removeProgressEventListener(AutoProgressAction.AutoProgress.INSTANCE);
      if (time >= 0L) {
         Controller.getInstance().getDataGenerator().registerProgressEventListener(AutoProgressAction.AutoProgress.INSTANCE);
      }
   }

   private static class AutoProgress implements ProgressEventListener {
      private static final Logger log = Logger.getLogger(AutoProgressAction.AutoProgress.class);
      public static final AutoProgressAction.AutoProgress INSTANCE = new AutoProgressAction.AutoProgress();

      @Override
      public void newGenerationProgress(MetaSchedulerProgress p) {
         if (p != null) {
            int tableID = 0;
            int tablesCount = 0;
            String tableName = "";
            if (p.getTablesToGenerate() != null && p.getCurrentTableID() >= 0) {
               tableID = p.getCurrentTableID();
               tablesCount = p.getTablesToGenerate().length;
               tableName = p.getTablesToGenerate()[p.getCurrentTableID()];
            }

            String overallProgessFormat = "\r%6.2f%c|'%s' %d/%d|ETA:%s|Elapsed:%s|Table:%4.2f%c %s %s|Total:%s %s";
            String speedTable = "na.";
            String sizeTable = "na.";
            double percentTable = 0.0;
            TableProgress t = p.getTableProgress();
            if (t != null) {
               speedTable = NumberUtils.formatBytesPerMillisecond(t.getElapsedTime(), t.getWrittenBytes());
               sizeTable = NumberUtils.formatBytes(t.getWrittenBytes());
               percentTable = t.getPercentageDone();
            }

            System.out
               .print(
                  String.format(
                     overallProgessFormat,
                     p.getPercentageDone(),
                     '%',
                     tableName,
                     tableID,
                     tablesCount,
                     NumberUtils.formatTime(p.getTimeRemaining(), TimeUnit.SECONDS),
                     NumberUtils.formatTime(p.getElapsedTime(), TimeUnit.SECONDS),
                     percentTable,
                     '%',
                     sizeTable,
                     speedTable,
                     NumberUtils.formatBytes(p.getWrittenBytes()),
                     NumberUtils.formatBytesPerMillisecond(p.getElapsedTime(), p.getWrittenBytes())
                  )
               );
         } else {
            log.warn("-currently no progress information-");
         }
      }
   }
}
