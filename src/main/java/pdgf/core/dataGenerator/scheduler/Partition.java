package pdgf.core.dataGenerator.scheduler;

import pdgf.util.StaticHelper;

public class Partition {
   public int tableID;
   public int updateID;
   public long rowStart;
   public long rowStop;
   public boolean isExcluded;

   public Partition(int tableID, int updateID, long rowStart, long rowStop, boolean isExcluded) {
      this.tableID = tableID;
      this.updateID = updateID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.isExcluded = isExcluded;
   }

   public Partition(int tableID, int updateID, long rowStart, long rowStop) {
      this(tableID, updateID, rowStart, rowStop, false);
   }

   public Partition(Partition source) {
      this.tableID = source.tableID;
      this.updateID = source.updateID;
      this.rowStart = source.rowStart;
      this.rowStop = source.rowStop;
      this.isExcluded = source.isExcluded;
   }

   public int getTableID() {
      return this.tableID;
   }

   public void setTableID(int tableID) {
      this.tableID = tableID;
   }

   public int getUpdateID() {
      return this.updateID;
   }

   public void setUpdateID(int updateID) {
      this.updateID = updateID;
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

   public void setExcluded(boolean isExcluded) {
      this.isExcluded = isExcluded;
   }

   public boolean isExcluded() {
      return this.isExcluded;
   }

   @Override
   public String toString() {
      return ""
         + StaticHelper.d("oQbgyZJE5bpMRd5n9M7KAV8=")
         + ""
         + this.tableID
         + ""
         + StaticHelper.d("JZYFmXCmZ337l2daHukov+iwHQ==")
         + ""
         + this.updateID
         + ""
         + StaticHelper.d("Un923pcHvh9xZ+DCMomh+P9mlw==")
         + ""
         + this.isExcluded
         + ""
         + StaticHelper.d("lMNwCLACLspyAFVsdVqn2xubCw==")
         + ""
         + this.rowStart
         + ""
         + StaticHelper.d("sB7JpcJROVXrqDYDrRRiXHg=")
         + ""
         + this.rowStop
         + ""
         + StaticHelper.d("qepR4GsXEyMTPXX0fFWJrQ==")
         + ""
         + super.toString();
   }
}
