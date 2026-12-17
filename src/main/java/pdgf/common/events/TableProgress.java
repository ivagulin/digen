package pdgf.common.events;

import java.io.Serializable;

public class TableProgress implements Progress, Serializable {
   private static final long serialVersionUID = -4327514256235441172L;
   private String currentTable;
   private boolean updateTable;
   private long startTime;
   private long elapsedTime;
   private int updateIDStart;
   private int updateIDStop;
   private int updateIDCurrent;
   private long writtenBytes;
   private UpdateProgress updateProgress;

   public TableProgress(
      String currentTable,
      boolean updateTable,
      long startTime,
      long elapsedTime,
      int updateIDStart,
      int updateIDStop,
      int updateIDCurrent,
      long writtenBytes,
      UpdateProgress updateProgress
   ) {
      this.currentTable = currentTable;
      this.updateTable = updateTable;
      this.startTime = startTime;
      this.elapsedTime = elapsedTime;
      this.updateIDStart = updateIDStart;
      this.updateIDStop = updateIDStop;
      this.updateIDCurrent = updateIDCurrent;
      this.writtenBytes = writtenBytes;
      this.updateProgress = updateProgress;
   }

   @Override
   public String getName() {
      return this.currentTable;
   }

   @Override
   public long getTimeRemaining() {
      if (this.updateIDCurrent >= 0 && this.updateIDStart >= 0 && this.updateIDStop >= 0 && this.elapsedTime >= 0L) {
         long proccessed = this.updateIDCurrent - this.updateIDStart;
         long remaining = this.updateIDStop - this.updateIDCurrent;
         long elapsed = this.getElapsedTime();
         elapsed = this.elapsedTime > 0L ? this.elapsedTime : 1L;
         double millisPerItem = proccessed == 0L ? elapsed : (double)elapsed / proccessed;
         long timeRemaining = (long)(remaining * millisPerItem);
         return Math.max(timeRemaining, this.getUpdateProgress() != null ? this.getUpdateProgress().getTimeRemaining() : 0L);
      } else {
         return -1L;
      }
   }

   @Override
   public double getPercentageDone() {
      if (this.updateIDCurrent >= 0 && this.updateIDStart >= 0 && this.updateIDStop >= 0) {
         long updates = Math.max(1, this.updateIDStop - this.updateIDStart);
         long updatesDone = this.updateIDCurrent - this.updateIDStart;
         double percentageDone = 100.0 * updatesDone / updates;
         double oneUpdate = 100.0 / updates;
         return percentageDone + (this.getUpdateProgress() != null ? oneUpdate * (this.getUpdateProgress().getPercentageDone() / 100.0) : 0.0);
      } else {
         return 0.0;
      }
   }

   public String getCurrentTable() {
      return this.currentTable;
   }

   public void setCurrentTable(String currentTable) {
      this.currentTable = currentTable;
   }

   public boolean isUpdateTable() {
      return this.updateTable;
   }

   public void setUpdateTable(boolean updateTable) {
      this.updateTable = updateTable;
   }

   @Override
   public long getStartTime() {
      return this.startTime;
   }

   public void setStartTime(long startTime) {
      this.startTime = startTime;
   }

   public long getUpdateIDStart() {
      return this.updateIDStart;
   }

   public void setUpdateIDStart(int updateIDStart) {
      this.updateIDStart = updateIDStart;
   }

   public int getUpdateIDStop() {
      return this.updateIDStop;
   }

   public void setUpdateIDStop(int updateIDStop) {
      this.updateIDStop = updateIDStop;
   }

   public int getUpdateIDCurrent() {
      return this.updateIDCurrent;
   }

   public void setUpdateIDCurrent(int updateIDCurrent) {
      this.updateIDCurrent = updateIDCurrent;
   }

   public long getWrittenBytes() {
      return this.writtenBytes;
   }

   public void setWrittenBytes(long writtenBytes) {
      this.writtenBytes = writtenBytes;
   }

   public UpdateProgress getUpdateProgress() {
      return this.updateProgress;
   }

   public void setUpdateProgress(UpdateProgress updateProgress) {
      this.updateProgress = updateProgress;
   }

   @Override
   public long getElapsedTime() {
      return this.elapsedTime;
   }

   public void setElapsedTime(long elapsedTime) {
      this.elapsedTime = elapsedTime;
   }
}
