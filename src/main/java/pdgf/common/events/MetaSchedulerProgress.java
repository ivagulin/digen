package pdgf.common.events;

public class MetaSchedulerProgress implements Progress {
   private static final long serialVersionUID = -5185001641925654374L;
   private String[] tablesToGenerate;
   private int currentTableID;
   private long startTime;
   private long elapsedTime;
   private long writtenBytes;
   private TableProgress tableProgress;

   public MetaSchedulerProgress(String[] tablesToGenerate, int currentTableID, long startTime, long elapsedTime, long writtenBytes, TableProgress tableProgress) {
      this.tablesToGenerate = tablesToGenerate;
      this.currentTableID = currentTableID;
      this.startTime = startTime;
      this.elapsedTime = elapsedTime;
      this.writtenBytes = writtenBytes;
      this.tableProgress = tableProgress;
   }

   @Override
   public String getName() {
      return "Table" + (this.currentTableID + 1) + "/" + this.tablesToGenerate.length;
   }

   @Override
   public long getTimeRemaining() {
      if (this.tablesToGenerate != null && this.currentTableID >= 0 && this.elapsedTime >= 0L && this.elapsedTime >= 0L) {
         long proccessed = this.currentTableID;
         long remaining = this.tablesToGenerate.length - this.currentTableID;
         long elapsed = this.getElapsedTime();
         elapsed = this.elapsedTime > 0L ? this.elapsedTime : 1L;
         double millisPerItem = proccessed == 0L ? elapsed : (double)elapsed / proccessed;
         long timeRemaining = (long)(remaining * millisPerItem);
         return Math.max(timeRemaining, this.getTableProgress() != null ? this.getTableProgress().getTimeRemaining() : 0L);
      } else {
         return -1L;
      }
   }

   @Override
   public double getPercentageDone() {
      if (this.currentTableID >= 0 && this.tablesToGenerate != null) {
         long tables = Math.max(1, this.tablesToGenerate.length);
         double percentageDone = 100.0 * this.currentTableID / tables;
         double oneTable = 100.0 / tables;
         return percentageDone + (this.getTableProgress() != null ? oneTable * (this.getTableProgress().getPercentageDone() / 100.0) : 0.0);
      } else {
         return 0.0;
      }
   }

   @Override
   public long getElapsedTime() {
      return this.elapsedTime;
   }

   public String[] getTablesToGenerate() {
      return this.tablesToGenerate;
   }

   public void setTablesToGenerate(String[] tablesToGenerate) {
      this.tablesToGenerate = tablesToGenerate;
   }

   public int getCurrentTableID() {
      return this.currentTableID;
   }

   public void setCurrentTableID(int currentTableID) {
      this.currentTableID = currentTableID;
   }

   @Override
   public long getStartTime() {
      return this.startTime;
   }

   public void setStartTime(long startTime) {
      this.startTime = startTime;
   }

   public long getWrittenBytes() {
      return this.writtenBytes;
   }

   public void setWrittenBytes(long writtenBytes) {
      this.writtenBytes = writtenBytes;
   }

   public TableProgress getTableProgress() {
      return this.tableProgress;
   }

   public void setTableProgress(TableProgress tableProgress) {
      this.tableProgress = tableProgress;
   }

   public void setElapsedTime(long elapsedTime) {
      this.elapsedTime = elapsedTime;
   }
}
