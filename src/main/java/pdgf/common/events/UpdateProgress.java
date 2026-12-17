package pdgf.common.events;

import java.io.Serializable;

public class UpdateProgress implements Progress, Serializable {
   private static final long serialVersionUID = 236612408793374830L;
   private String table;
   private int updateID;
   private long startTime;
   private long elapsedTime;
   private long rowStart;
   private long rowStop;
   private long rowCurrent;

   public UpdateProgress(String table, int updateID, long startTime, long elapsedTime, long rowStart, long rowStop, long rowCurrent) {
      this.table = table;
      this.updateID = updateID;
      this.startTime = startTime;
      this.elapsedTime = elapsedTime;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.rowCurrent = rowCurrent;
   }

   @Override
   public String getName() {
      return this.table + " Update " + this.updateID;
   }

   @Override
   public long getTimeRemaining() {
      if (this.rowStop >= 0L && this.rowStart >= 0L && this.rowCurrent >= 0L && this.elapsedTime >= 0L) {
         long proccessed = this.rowCurrent - this.rowStart;
         long remaining = this.rowStop - this.rowCurrent;
         long elapsed = this.getElapsedTime();
         elapsed = this.elapsedTime > 0L ? this.elapsedTime : 1L;
         double millisPerItem = proccessed == 0L ? elapsed : (double)elapsed / proccessed;
         return (long)(remaining * millisPerItem);
      } else {
         return -1L;
      }
   }

   @Override
   public double getPercentageDone() {
      if (this.rowStop >= 0L && this.rowStart >= 0L && this.rowCurrent >= 0L) {
         long rows = Math.max(1L, this.rowStop - this.rowStart);
         long rowsDone = this.rowCurrent - this.rowStart;
         return 100.0 * rowsDone / rows;
      } else {
         return 0.0;
      }
   }

   public String getTable() {
      return this.table;
   }

   public void setTable(String table) {
      this.table = table;
   }

   public int getUpdateID() {
      return this.updateID;
   }

   public void setUpdateID(int updateID) {
      this.updateID = updateID;
   }

   @Override
   public long getStartTime() {
      return this.startTime;
   }

   public void setStartTime(long startTime) {
      this.startTime = startTime;
   }

   public long getRowStart() {
      return this.rowStart;
   }

   public void setRowStart(long rowStart) {
      this.rowStart = rowStart;
   }

   public long getRowStop() {
      return this.rowStop;
   }

   public void setRowStop(long rowStop) {
      this.rowStop = rowStop;
   }

   public long getRowCurrent() {
      return this.rowCurrent;
   }

   public void setRowCurrent(long rowCurrent) {
      this.rowCurrent = rowCurrent;
   }

   @Override
   public long getElapsedTime() {
      return this.elapsedTime;
   }

   public void setElapsedTime(long elapsedTime) {
      this.elapsedTime = elapsedTime;
   }
}
