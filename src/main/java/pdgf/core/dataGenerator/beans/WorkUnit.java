package pdgf.core.dataGenerator.beans;

import pdgf.util.StaticHelper;

public class WorkUnit {
   public long id;
   public long sortingID;
   public int tableID;
   public int updateID;
   public long rowStart;
   public long rowStop;
   public Update[] updates;
   public boolean pause;
   public WorkUnit[] subWus;

   public WorkUnit() {
      this.tableID = Integer.MIN_VALUE;
      this.updateID = Integer.MIN_VALUE;
      this.rowStart = -2147483648L;
      this.rowStop = -2147483648L;
      this.pause = false;
   }

   public WorkUnit(int tableID, int updateID, long rowStart, long rowStop) {
      this.tableID = tableID;
      this.updateID = updateID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.pause = false;
   }

   public WorkUnit(long id, long sortingID, int tableID, int updateID, long rowStart, long rowStop) {
      this.id = id;
      this.sortingID = sortingID;
      this.tableID = tableID;
      this.updateID = updateID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.pause = false;
   }

   public WorkUnit(long sortingID, int tableID, int updateID, long rowStart, long rowStop) {
      this.sortingID = sortingID;
      this.tableID = tableID;
      this.updateID = updateID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.pause = false;
   }

   public WorkUnit(int tableID, int updateID, long rowStart, long rowStop, Update[] updates) {
      this.tableID = tableID;
      this.updateID = updateID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.updates = updates;
      this.pause = false;
   }

   public WorkUnit(long sortingID, WorkUnit[] subWus) {
      this.sortingID = sortingID;
      this.subWus = subWus;
      this.tableID = Integer.MIN_VALUE;
      this.pause = false;
   }

   public WorkUnit(long sortingID, Update[] updates) {
      this.sortingID = sortingID;
      this.updates = updates;
      this.tableID = Integer.MIN_VALUE;
      this.pause = false;
   }

   public void set(WorkUnit wu) {
      if (wu != null) {
         this.tableID = wu.tableID;
         this.rowStart = wu.rowStart;
         this.rowStop = wu.rowStop;
         this.updateID = wu.updateID;
         this.pause = wu.pause;
         this.updates = wu.updates;
      }
   }

   public void set(int tableID, int updateID, long rowStart, long rowStop, long sortingID) {
      this.tableID = tableID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.updateID = updateID;
      this.sortingID = sortingID;
   }

   public void set(int tableID, int updateID, long rowStart, long rowStop) {
      this.tableID = tableID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.updateID = updateID;
   }

   public void set(int tableID, int updateID, long rowStart, long rowStop, Update[] updates) {
      this.tableID = tableID;
      this.rowStart = rowStart;
      this.rowStop = rowStop;
      this.updateID = updateID;
      this.updates = updates;
   }

   @Override
   public String toString() {
      StringBuilder s = new StringBuilder();
      s.append(this.getClass().getSimpleName());
      s.append("" + StaticHelper.d("w8qmFWCuOVphfeK67wi/D7Q=") + "").append(this.tableID);
      s.append("" + StaticHelper.d("sjIY5Dod/HgUWpcU+6ptzRTAW93kOcYOWgbT/Xk=") + "").append(this.updateID);
      s.append("" + StaticHelper.d("B+8gKRUEFUsgSShmAxYa6hQWl2s=") + "").append(this.rowStart);
      s.append("" + StaticHelper.d("W2DRXCIfuGFmk4o3UXyxjHIq") + "").append(this.rowStop);
      s.append("" + StaticHelper.d("/Yu+Ip1nG119iocwPetKDGAshQ==") + "").append(this.sortingID);
      s.append("" + StaticHelper.d("oAmevn/fbJNX3J2fxBQDxxuRbw==") + "").append(this.pause);
      if (this.updates != null) {
         s.append("" + StaticHelper.d("1lXvAKGKijgpz1E+nZYOMGo=") + "").append(this.updates.length).append("" + StaticHelper.d("exYAC2PocrLvpIc=") + "");

         for (int i = 0; i < this.updates.length; i++) {
            s.append(i).append("" + StaticHelper.d("1QgxdvymvH9L") + "").append(this.updates[i]).append("" + StaticHelper.d("rE70eFT62GM3ng==") + "");
         }

         s.append("" + StaticHelper.d("R9DkML6GjiOT") + "");
      }

      s.append('}');
      return s.toString();
   }

   public boolean isExcluded() {
      return false;
   }
}
