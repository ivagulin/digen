package pdgf.core.dataGenerator.beans;

import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class GenerationContext implements Cloneable {
   private static boolean VALIDATE = false;
   private long currentRow = -2147483648L;
   private int updateID = 0;
   private long id = -2147483648L;
   private Update update = null;

   public GenerationContext() {
   }

   public GenerationContext(GenerationContext context) {
      this.set(context);
   }

   public final void set(GenerationContext context) {
      this.currentRow = context.currentRow;
      this.updateID = context.updateID;
      this.id = context.id;
   }

   public void setRowIDinfo(long currentRow, long id) {
      this.currentRow = currentRow;
      this.id = id;
   }

   public void setRowIDinfo(long currentRow, long id, int updateID) {
      this.currentRow = currentRow;
      this.id = id;
      this.updateID = updateID;
   }

   public void setByReference(long currentRow, long id, int updateID) {
      this.currentRow = currentRow;
      this.updateID = updateID;
      this.id = id;
   }

   public long getID() {
      if (VALIDATE && this.id < 0L) {
         throw new IllegalArgumentException("" + StaticHelper.d("m9wWwSQECiLNvEDVleUXdrzNQijaQx8=") + "" + this.id);
      } else {
         return this.id;
      }
   }

   public void setID(long id) {
      this.id = id;
   }

   public void setUpdateID(int updateID) {
      this.updateID = updateID;
   }

   public int getUpdateID() {
      if (VALIDATE && this.updateID < 0) {
         throw new IllegalArgumentException("" + StaticHelper.d("Cg5xhW7LIxJ4kZ026+9qmERnLmOID/2TJrBwO2A=") + "" + this.updateID);
      } else {
         return this.updateID;
      }
   }

   public void setCurRow(long currentRow) {
      this.currentRow = currentRow;
   }

   public long getCurRow() {
      if (this.currentRow < 0L) {
         if (this.update != null) {
            return this.update.getInUpdateRowID();
         }

         this.throwFailedRowCheckException(this.currentRow);
      } else if (Constants.VALIDATE_MODE) {
         this.validateUpdateRow();
      }

      return this.currentRow;
   }

   public void validateUpdateRow() {
      if (this.update != null) {
         long tmp = this.update.getInUpdateRowID();
         if (tmp != this.currentRow) {
            System.out.println("" + StaticHelper.d("4j1JXPG4mlTbO1riAMPC1C87cdWOuA==") + "" + this);
         }
      }
   }

   private void throwFailedRowCheckException(long row) {
      throw new RuntimeException(
         ""
            + StaticHelper.d("L4iu0ndZ9KL6R6iwHSS+HJ33mU/06GFgo/nwlAM+5dW85GIYIyS3aw==")
            + ""
            + row
            + ""
            + StaticHelper.d(
               "trHBYb/TDNcVme0x8KyzAD2kR38Fthtz+CXy9gPJI7GQGCF07ZMGUc3OqdIvAo5MzrXp5SRZD+IOj7KOw+r8exV+4Ckll4GuWT26s7YZZz/TmfUwqC4FM33hJYzYvVn9mAPlTXhlB7r79h0KR8PIPB+mlTXC8EQXbqh2YVLchvzLpVyKVjcI8hN7N8y74NJA37txuRUULBQhJjSwJGIhX3pYKcTZOFqOzwwGF75vDa3AolFB/L1FVEUJtMs6VjZUXVOUhkU/VevY2G96Aaq2tX7ogcINOJ9eiPGlJ4Q8OTE="
            )
            + ""
      );
   }

   public Update getUpdate() {
      return this.update;
   }

   public void setUpdate(Update currentUpdate) {
      this.update = currentUpdate;
      this.updateID = currentUpdate.getUpdateID();
      this.id = currentUpdate.getId();
      this.currentRow = -2147483648L;
   }

   public void setCurRowAndUpdate(long currentRowID, Update currentUpdate) {
      this.update = currentUpdate;
      this.updateID = currentUpdate.getUpdateID();
      this.id = currentUpdate.getId();
      this.currentRow = currentRowID;
   }

   @Override
   public String toString() {
      return this.getClass().getSimpleName()
         + ""
         + StaticHelper.d("rn4pViN6ftW9k7kX")
         + ""
         + this.id
         + ""
         + StaticHelper.d("mUz95z4SGYap7AY8LX6lVcEO")
         + ""
         + this.updateID
         + ""
         + StaticHelper.d("T+Lj1rEmED6B7tRxuclfnoZJkKo=")
         + ""
         + this.currentRow
         + ""
         + StaticHelper.d("G6v6Y8YFW5gF3RpA1FIELB0Oi9MG8Si63JJP")
         + ""
         + (this.update != null)
         + ""
         + StaticHelper.d("sBF0r5f5ms5DUZA=")
         + ""
         + (this.update != null ? "" + StaticHelper.d("Fo8YZ5axvK+uyw==") + "" + this.update.toString() : "" + StaticHelper.d("4TmBqhK9myo=") + "");
   }
}
