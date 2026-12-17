package pdgf;

import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.lang.management.ManagementFactory;
import javax.management.InstanceNotFoundException;
import javax.management.JMX;
import javax.management.MBeanServer;
import javax.management.MalformedObjectNameException;
import javax.management.ObjectName;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import pdgf.common.NumberUtils;
import pdgf.common.events.MetaSchedulerProgress;
import pdgf.common.events.TableProgress;
import pdgf.common.events.UpdateProgress;
import pdgf.common.jmx.PDGFManagementMBean;

public class SimpleProgressGui {
   private JFrame frame;
   private PDGFManagementMBean pdgfManagement;
   private SimpleProgressGui.ProgressUpdater progressUpdater;

   public static void main(String[] args) throws InstanceNotFoundException, MalformedObjectNameException {
      instance();
   }

   private SimpleProgressGui() throws InstanceNotFoundException, MalformedObjectNameException {
      this.initialize();
   }

   public void updateProgress(MetaSchedulerProgress p) {
      this.progressUpdater.updateProgress(p);
   }

   private void initialize() throws InstanceNotFoundException, MalformedObjectNameException {
      this.frame = new JFrame();
      this.frame.setBounds(100, 100, 450, 300);
      this.frame.setDefaultCloseOperation(3);
      GridBagLayout gridBagLayout = new GridBagLayout();
      gridBagLayout.columnWidths = new int[]{0, 0};
      gridBagLayout.rowHeights = new int[]{0, 0, 0, 0};
      gridBagLayout.columnWeights = new double[]{1.0, Double.MIN_VALUE};
      gridBagLayout.rowWeights = new double[]{1.0, 1.0, 1.0, Double.MIN_VALUE};
      this.frame.getContentPane().setLayout(gridBagLayout);
      JPanel panel_2 = new JPanel();
      GridBagConstraints gbc_panel_2 = new GridBagConstraints();
      gbc_panel_2.insets = new Insets(0, 0, 5, 0);
      gbc_panel_2.fill = 1;
      gbc_panel_2.gridx = 0;
      gbc_panel_2.gridy = 0;
      this.frame.getContentPane().add(panel_2, gbc_panel_2);
      GridBagLayout gbl_panel_2 = new GridBagLayout();
      gbl_panel_2.columnWidths = new int[]{0, 0, 0, 0};
      gbl_panel_2.rowHeights = new int[]{0, 0, 0};
      gbl_panel_2.columnWeights = new double[]{0.0, 0.0, 0.0, Double.MIN_VALUE};
      gbl_panel_2.rowWeights = new double[]{0.0, 0.0, Double.MIN_VALUE};
      panel_2.setLayout(gbl_panel_2);
      JLabel overallProgress_lbl = new JLabel("Overall Progress");
      GridBagConstraints gbc_lblNewLabel = new GridBagConstraints();
      gbc_lblNewLabel.insets = new Insets(0, 0, 5, 5);
      gbc_lblNewLabel.gridx = 0;
      gbc_lblNewLabel.gridy = 0;
      panel_2.add(overallProgress_lbl, gbc_lblNewLabel);
      JLabel currentTable_lbl = new JLabel("-no table-");
      GridBagConstraints gbc_lblNewLabel_1 = new GridBagConstraints();
      gbc_lblNewLabel_1.insets = new Insets(0, 0, 5, 5);
      gbc_lblNewLabel_1.gridx = 1;
      gbc_lblNewLabel_1.gridy = 0;
      panel_2.add(currentTable_lbl, gbc_lblNewLabel_1);
      JLabel tablesProgressInfo_lbl = new JLabel("-/-");
      GridBagConstraints gbc_lblNewLabel_2 = new GridBagConstraints();
      gbc_lblNewLabel_2.insets = new Insets(0, 0, 5, 0);
      gbc_lblNewLabel_2.gridx = 2;
      gbc_lblNewLabel_2.gridy = 0;
      panel_2.add(tablesProgressInfo_lbl, gbc_lblNewLabel_2);
      JProgressBar overallPrprogressBar = new JProgressBar();
      overallPrprogressBar.setStringPainted(true);
      Dimension d3 = overallPrprogressBar.getPreferredSize();
      d3.width = 400;
      overallPrprogressBar.setMinimumSize(d3);
      GridBagConstraints gbc_progressBar = new GridBagConstraints();
      gbc_progressBar.gridwidth = 3;
      gbc_progressBar.insets = new Insets(0, 0, 0, 5);
      gbc_progressBar.gridx = 0;
      gbc_progressBar.gridy = 1;
      panel_2.add(overallPrprogressBar, gbc_progressBar);
      JPanel panel_1 = new JPanel();
      GridBagConstraints gbc_panel_1 = new GridBagConstraints();
      gbc_panel_1.insets = new Insets(0, 0, 5, 0);
      gbc_panel_1.fill = 1;
      gbc_panel_1.gridx = 0;
      gbc_panel_1.gridy = 1;
      this.frame.getContentPane().add(panel_1, gbc_panel_1);
      GridBagLayout gbl_panel_1 = new GridBagLayout();
      gbl_panel_1.columnWidths = new int[]{0, 0, 0, 0};
      gbl_panel_1.rowHeights = new int[]{0, 0, 0};
      gbl_panel_1.columnWeights = new double[]{0.0, 0.0, 0.0, Double.MIN_VALUE};
      gbl_panel_1.rowWeights = new double[]{0.0, 0.0, Double.MIN_VALUE};
      panel_1.setLayout(gbl_panel_1);
      JLabel tableProgress_lbl = new JLabel("Table Progress");
      GridBagConstraints gbc_label = new GridBagConstraints();
      gbc_label.insets = new Insets(0, 0, 5, 5);
      gbc_label.gridx = 0;
      gbc_label.gridy = 0;
      panel_1.add(tableProgress_lbl, gbc_label);
      JLabel tableProgressUpdateID_lbl = new JLabel("-updateID-");
      GridBagConstraints gbc_label_1 = new GridBagConstraints();
      gbc_label_1.insets = new Insets(0, 0, 5, 5);
      gbc_label_1.gridx = 1;
      gbc_label_1.gridy = 0;
      panel_1.add(tableProgressUpdateID_lbl, gbc_label_1);
      JLabel tableProgressInfo_lbl = new JLabel("-/-");
      GridBagConstraints gbc_label_2 = new GridBagConstraints();
      gbc_label_2.insets = new Insets(0, 0, 5, 5);
      gbc_label_2.gridx = 2;
      gbc_label_2.gridy = 0;
      panel_1.add(tableProgressInfo_lbl, gbc_label_2);
      gbc_progressBar.insets = new Insets(0, 0, 0, 5);
      gbc_progressBar.gridwidth = 3;
      gbc_progressBar.gridx = 0;
      gbc_progressBar.gridy = 1;
      JProgressBar tableProgressBar = new JProgressBar();
      tableProgressBar.setStringPainted(true);
      Dimension d2 = tableProgressBar.getPreferredSize();
      d2.width = 400;
      tableProgressBar.setMinimumSize(d2);
      GridBagConstraints gbc_progressBar2 = new GridBagConstraints();
      gbc_progressBar2.gridwidth = 3;
      gbc_progressBar2.insets = new Insets(0, 0, 0, 5);
      gbc_progressBar2.gridx = 0;
      gbc_progressBar2.gridy = 1;
      panel_1.add(tableProgressBar, gbc_progressBar2);
      JPanel panel = new JPanel();
      GridBagConstraints gbc_panel = new GridBagConstraints();
      gbc_panel.fill = 1;
      gbc_panel.gridx = 0;
      gbc_panel.gridy = 2;
      this.frame.getContentPane().add(panel, gbc_panel);
      GridBagLayout gbl_panel = new GridBagLayout();
      gbl_panel.columnWidths = new int[]{0, 0, 0, 0};
      gbl_panel.rowHeights = new int[]{0, 0, 0};
      gbl_panel.columnWeights = new double[]{0.0, 0.0, 0.0, Double.MIN_VALUE};
      gbl_panel.rowWeights = new double[]{0.0, 0.0, Double.MIN_VALUE};
      panel.setLayout(gbl_panel);
      JLabel updateProgress_lbl = new JLabel("Update Progress");
      GridBagConstraints gbc_label_3 = new GridBagConstraints();
      gbc_label_3.insets = new Insets(0, 0, 5, 5);
      gbc_label_3.gridx = 0;
      gbc_label_3.gridy = 0;
      panel.add(updateProgress_lbl, gbc_label_3);
      JLabel updateProgressUpID_lbl = new JLabel("-none-");
      GridBagConstraints gbc_label_4 = new GridBagConstraints();
      gbc_label_4.insets = new Insets(0, 0, 5, 5);
      gbc_label_4.gridx = 1;
      gbc_label_4.gridy = 0;
      panel.add(updateProgressUpID_lbl, gbc_label_4);
      JLabel updateProgressInfo_lbl = new JLabel("-/-");
      GridBagConstraints gbc_label_5 = new GridBagConstraints();
      gbc_label_5.insets = new Insets(0, 0, 5, 0);
      gbc_label_5.gridx = 2;
      gbc_label_5.gridy = 0;
      panel.add(updateProgressInfo_lbl, gbc_label_5);
      JProgressBar updateProgressBar = new JProgressBar();
      updateProgressBar.setStringPainted(true);
      Dimension d = updateProgressBar.getPreferredSize();
      d.width = 400;
      updateProgressBar.setMinimumSize(d);
      GridBagConstraints gbc_progressBar_1 = new GridBagConstraints();
      gbc_progressBar_1.insets = new Insets(0, 0, 0, 5);
      gbc_progressBar_1.gridwidth = 3;
      gbc_progressBar_1.gridx = 0;
      gbc_progressBar_1.gridy = 1;
      panel.add(updateProgressBar, gbc_progressBar_1);
      ObjectName mbeanName = new ObjectName("pdgf.common.jmx:type=PDGFManagement");
      MBeanServer mbsc = ManagementFactory.getPlatformMBeanServer();
      this.pdgfManagement = JMX.newMBeanProxy(mbsc, mbeanName, PDGFManagementMBean.class, true);
      this.pdgfManagement.setGenerationProgressUpdateInterval(1000L);
      this.progressUpdater = new SimpleProgressGui.ProgressUpdater(
         tableProgressBar,
         tablesProgressInfo_lbl,
         tableProgressInfo_lbl,
         updateProgressInfo_lbl,
         currentTable_lbl,
         overallPrprogressBar,
         updateProgressUpID_lbl,
         updateProgressBar,
         tableProgressUpdateID_lbl
      );
   }

   public static SimpleProgressGui instance() throws InstanceNotFoundException, MalformedObjectNameException {
      final SimpleProgressGui window = new SimpleProgressGui();
      EventQueue.invokeLater(new Runnable() {
         @Override
         public void run() {
            try {
               window.frame.setVisible(true);
            } catch (Exception var2) {
               var2.printStackTrace();
            }
         }
      });
      return window;
   }

   private final class ProgressUpdater {
      private final JProgressBar tableProgressBar;
      private final JLabel tablesProgressInfo_lbl;
      private final JLabel tableProgressInfo_lbl;
      private final JLabel updateProgressInfo_lbl;
      private final JLabel currentTable_lbl;
      private final JProgressBar overallPrprogressBar;
      private final JLabel updateProgressUpID_lbl;
      private final JProgressBar updateProgressBar;
      private final JLabel tableProgressUpdateID_lbl;

      private ProgressUpdater(
         JProgressBar tableProgressBar,
         JLabel tablesProgressInfo_lbl,
         JLabel tableProgressInfo_lbl,
         JLabel updateProgressInfo_lbl,
         JLabel currentTable_lbl,
         JProgressBar overallPrprogressBar,
         JLabel updateProgressUpID_lbl,
         JProgressBar updateProgressBar,
         JLabel tableProgressUpdateID_lbl
      ) {
         this.tableProgressBar = tableProgressBar;
         this.tablesProgressInfo_lbl = tablesProgressInfo_lbl;
         this.tableProgressInfo_lbl = tableProgressInfo_lbl;
         this.updateProgressInfo_lbl = updateProgressInfo_lbl;
         this.currentTable_lbl = currentTable_lbl;
         this.overallPrprogressBar = overallPrprogressBar;
         this.updateProgressUpID_lbl = updateProgressUpID_lbl;
         this.updateProgressBar = updateProgressBar;
         this.tableProgressUpdateID_lbl = tableProgressUpdateID_lbl;
      }

      private void echo(String string) {
         System.out.print(string);
      }

      public void updateProgress(MetaSchedulerProgress mp) {
         System.out.println("gui got progress update");
         if (mp == null) {
            System.out.println("SimpleProgressGui: MetaSchedulerProgress ==null");
         } else {
            this.currentTable_lbl.setText(mp.getTablesToGenerate()[mp.getCurrentTableID()]);
            this.tablesProgressInfo_lbl
               .setText(
                  mp.getCurrentTableID()
                     + 1
                     + "/"
                     + mp.getTablesToGenerate().length
                     + " Remaining: "
                     + NumberUtils.formatTime(mp.getTimeRemaining())
                     + " elapsed: "
                     + NumberUtils.formatTime(mp.getElapsedTime())
                     + " Size: "
                     + NumberUtils.formatBytes(mp.getWrittenBytes())
               );
            this.overallPrprogressBar.setValue((int)mp.getPercentageDone());
            TableProgress tp = mp.getTableProgress();
            if (tp != null) {
               this.tableProgressUpdateID_lbl.setText(tp.getCurrentTable());
               this.tableProgressInfo_lbl
                  .setText(
                     tp.getUpdateIDCurrent()
                        + "/"
                        + tp.getUpdateIDStop()
                        + " Remaining: "
                        + NumberUtils.formatTime(tp.getTimeRemaining())
                        + " elapsed: "
                        + NumberUtils.formatTime(tp.getElapsedTime())
                        + " Size: "
                        + NumberUtils.formatBytes(tp.getWrittenBytes())
                  );
               this.tableProgressBar.setValue((int)tp.getPercentageDone());
            } else {
               System.out.println("SimpleProgressGui: TableProgress ==null");
            }

            UpdateProgress up = tp.getUpdateProgress();
            if (up != null) {
               this.updateProgressUpID_lbl.setText("UpdateID; " + up.getUpdateID());
               this.updateProgressInfo_lbl
                  .setText(
                     "Current Row: "
                        + up.getRowCurrent()
                        + "/"
                        + up.getRowStop()
                        + " Remaining: "
                        + NumberUtils.formatTime(up.getTimeRemaining())
                        + " elapsed: "
                        + NumberUtils.formatTime(up.getElapsedTime())
                  );
               this.updateProgressBar.setValue((int)up.getPercentageDone());
            } else {
               System.out.println("SimpleProgressGui: UpdateProgress ==null");
            }
         }
      }
   }
}
