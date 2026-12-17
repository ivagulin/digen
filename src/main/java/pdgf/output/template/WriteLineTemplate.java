package pdgf.output.template;

import java.util.Map;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Project;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.Constants;
import pdgf.util.caching.AppendableCache;

public abstract class WriteLineTemplate {
   public String DEFAULT_LINESEPARATOR;
   public String LINESEPARATOR;
   public FileOutputSkeleton OUTPUT;
   public char DELIMITER;
   public Project PROJECT;
   public Map<String, Double> propertie;

   public WriteLineTemplate() {
      this.DEFAULT_LINESEPARATOR = Constants.DEFAULT_LINESEPARATOR;
      this.LINESEPARATOR = Constants.DEFAULT_LINESEPARATOR;
   }

   public abstract void writeLine(RowDataDTO var1, FieldValueDTO[] var2, AppendableCache var3);

   public void configure(String lineseparator, char delimiter, FileOutputSkeleton parrent) {
      if (lineseparator == null) {
         lineseparator = this.DEFAULT_LINESEPARATOR;
      }

      this.LINESEPARATOR = lineseparator;
      this.DELIMITER = delimiter;
      this.OUTPUT = parrent;
      this.PROJECT = parrent.getProject();
      this.propertie = parrent.getProject().getXMLProperties();
   }
}
