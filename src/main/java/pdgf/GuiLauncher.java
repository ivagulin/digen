package pdgf;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import pdgf.common.PDGFProperties;
import pdgf.common.io.StreamIOUtil;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class GuiLauncher {
   public static void main(final String[] args) {
      SwingUtilities.invokeLater(new Runnable() {
         @Override
         public void run() {
            GuiLauncher.createAndShowGUI(args);
         }
      });
   }

   protected static void createAndShowGUI(String[] args2) {
      final JFrame main = new JFrame();
      final GuiLauncher.ConstantsModel model = new GuiLauncher.ConstantsModel();
      final JTable constantsTable = new JTable();
      constantsTable.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
      constantsTable.setPreferredScrollableViewportSize(new Dimension(500, 500));
      constantsTable.setFillsViewportHeight(true);
      constantsTable.getModel().addTableModelListener(new TableModelListener() {
         @Override
         public void tableChanged(TableModelEvent e) {
            GuiLauncher.ColumnsAutoSizer.sizeColumnsToFit(constantsTable);
         }
      });
      constantsTable.setModel(model);
      JLabel argsExtLABEL = new JLabel("PDGF extended args");
      JScrollPane scrollPane = new JScrollPane(constantsTable);
      JPanel panel = new JPanel(new FlowLayout());
      JLabel vmargsLABEL = new JLabel("JVM args");
      JTextField vmargs = new JTextField(50);
      vmargs.setVisible(true);
      JLabel argsLABEL = new JLabel("PDGF args");
      final JTextField args = new JTextField(argsToString(args2), 50);
      args.setVisible(true);
      JButton STARTbUTTON = new JButton("Launch");
      STARTbUTTON.addActionListener(new ActionListener() {
         @Override
         public void actionPerformed(ActionEvent e) {
            String[] result = GuiLauncher.buildCommandLine(model, args);
            JOptionPane.showMessageDialog(main, Arrays.toString((Object[])result));

            try {
               GuiLauncher.startSecondJVM(result);
            } catch (Exception var4) {
               JOptionPane.showMessageDialog(main, var4);
            }

            System.exit(0);
         }
      });
      panel.add(vmargsLABEL);
      panel.add(vmargs);
      panel.add(argsLABEL);
      panel.add(args);
      panel.add(argsExtLABEL);
      panel.add(scrollPane);
      panel.add(STARTbUTTON);
      main.add(panel);
      main.setSize(600, 750);
      main.setDefaultCloseOperation(3);
      main.setVisible(true);
   }

   private static String argsToString(String[] args2) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < args2.length; i++) {
         sb.append(args2[i]).append(' ');
      }

      return sb.toString();
   }

   private static String[] buildCommandLine(GuiLauncher.ConstantsModel model, JTextField args) {
      List<String> argsList = new ArrayList<>();
      List<PDGFProperties.Param> params = model.getInternalModel();
      argsList.add("java");

      for (PDGFProperties.Param param : params) {
         System.out.println(param);
         if (!param.getDefaultVal().equals(param.getValue())) {
            argsList.add("-D" + param.getName() + "=" + param.getValue());
         }
      }

      if (Constants.JARPACKAGED) {
         argsList.add("-cp");
         argsList.add(StaticHelper.getJarFolder(GuiLauncher.class).getAbsolutePath());
         argsList.add("org.tpc.di.digen.PdGfLaunch");
      } else {
         argsList.add("pdgf.Controller");
      }

      for (String split : args.getText().split(" ")) {
         argsList.add(split);
      }

      return argsList.toArray(new String[argsList.size()]);
   }

   public static void startSecondJVM(String[] args) throws Exception {
      ProcessBuilder processBuilder = new ProcessBuilder(args);
      Process process = processBuilder.start();
      StreamIOUtil.pipeInputToSystem(process);
      StreamIOUtil.pipeInToOut(System.in, process.getOutputStream(), null);
      process.waitFor();
   }

   public static class ColumnsAutoSizer {
      public static void sizeColumnsToFit(JTable table) {
         sizeColumnsToFit(table, 5);
      }

      public static void sizeColumnsToFit(JTable table, int columnMargin) {
         JTableHeader tableHeader = table.getTableHeader();
         if (tableHeader != null) {
            FontMetrics headerFontMetrics = tableHeader.getFontMetrics(tableHeader.getFont());
            int[] minWidths = new int[table.getColumnCount()];
            int[] maxWidths = new int[table.getColumnCount()];

            for (int columnIndex = 0; columnIndex < table.getColumnCount(); columnIndex++) {
               int headerWidth = headerFontMetrics.stringWidth(table.getColumnName(columnIndex));
               minWidths[columnIndex] = headerWidth + columnMargin;
               int maxWidth = getMaximalRequiredColumnWidth(table, columnIndex, headerWidth);
               maxWidths[columnIndex] = Math.max(maxWidth, minWidths[columnIndex]) + columnMargin;
            }

            adjustMaximumWidths(table, minWidths, maxWidths);

            for (int i = 0; i < minWidths.length; i++) {
               if (minWidths[i] > 0) {
                  table.getColumnModel().getColumn(i).setMinWidth(minWidths[i]);
               }

               if (maxWidths[i] > 0) {
                  table.getColumnModel().getColumn(i).setMaxWidth(maxWidths[i]);
                  table.getColumnModel().getColumn(i).setWidth(maxWidths[i]);
               }
            }
         }
      }

      private static void adjustMaximumWidths(JTable table, int[] minWidths, int[] maxWidths) {
         if (table.getWidth() > 0) {
            for (int breaker = 0; sum(maxWidths) > table.getWidth() && breaker < 10000; breaker++) {
               int highestWidthIndex = findLargestIndex(maxWidths);
               maxWidths[highestWidthIndex]--;
               maxWidths[highestWidthIndex] = Math.max(maxWidths[highestWidthIndex], minWidths[highestWidthIndex]);
            }
         }
      }

      private static int getMaximalRequiredColumnWidth(JTable table, int columnIndex, int headerWidth) {
         int maxWidth = headerWidth;
         TableColumn column = table.getColumnModel().getColumn(columnIndex);
         TableCellRenderer cellRenderer = column.getCellRenderer();
         if (cellRenderer == null) {
            cellRenderer = new DefaultTableCellRenderer();
         }

         for (int row = 0; row < table.getModel().getRowCount(); row++) {
            Component rendererComponent = cellRenderer.getTableCellRendererComponent(
               table, table.getModel().getValueAt(row, columnIndex), false, false, row, columnIndex
            );
            double valueWidth = rendererComponent.getPreferredSize().getWidth();
            maxWidth = (int)Math.max((double)maxWidth, valueWidth);
         }

         return maxWidth;
      }

      private static int findLargestIndex(int[] widths) {
         int largestIndex = 0;
         int largestValue = 0;

         for (int i = 0; i < widths.length; i++) {
            if (widths[i] > largestValue) {
               largestIndex = i;
               largestValue = widths[i];
            }
         }

         return largestIndex;
      }

      private static int sum(int[] widths) {
         int sum = 0;

         for (int width : widths) {
            sum += width;
         }

         return sum;
      }
   }

   public static class ConstantsModel extends AbstractTableModel {
      private List<PDGFProperties.Param> params = PDGFProperties.getChangeableParams();
      private String[] columnNames = new String[]{"Name", "type", "value"};

      public List<PDGFProperties.Param> getInternalModel() {
         return this.params;
      }

      @Override
      public int getColumnCount() {
         return 3;
      }

      @Override
      public int getRowCount() {
         return this.params.size();
      }

      @Override
      public String getColumnName(int col) {
         return this.columnNames[col];
      }

      @Override
      public Object getValueAt(int row, int col) {
         PDGFProperties.Param p = this.params.get(row);
         switch (col) {
            case 0:
               return p.getName();
            case 1:
               return p.getType().getSimpleName();
            case 2:
               return p.getValue();
            default:
               throw new IllegalArgumentException("invalid column: " + col);
         }
      }

      @Override
      public boolean isCellEditable(int row, int col) {
         return col == 2;
      }

      @Override
      public void setValueAt(Object value, int row, int col) {
         if (row >= 0 && row <= this.params.size() && col == 2) {
            PDGFProperties.Param p = this.params.get(row);
            switch (col) {
               case 0:
                  p.setName((String)value);
                  break;
               case 1:
                  p.setType((Class)value);
                  break;
               case 2:
                  System.out.println("set '" + p.getName() + " from " + p.getValue() + " to " + value);
                  p.setValue(value);
                  System.out.println("equals? def: " + p.getDefaultVal() + " new: " + p.getValue() + " ?: " + p.getDefaultVal().equals(p.getValue()));
                  break;
               default:
                  throw new IllegalArgumentException("invalid column: " + col);
            }

            this.fireTableCellUpdated(row, col);
         } else {
            throw new IllegalArgumentException("invalid column: " + col);
         }
      }
   }
}
