package pdgf.core.dataGenerator.beans;

import java.util.Arrays;
import org.apache.log4j.Logger;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class Update {
   private static final Logger log = Logger.getLogger(Update.class);
   private long id;
   private int updateID;
   private UpdateBlackBox.ACTION action;
   private long inUpdateRowID;
   private long rowsTillLastUpdate;
   private long rowsThisUpdate;
   private int tableID;
   private int[] cachedFieldUpdateIDs;
   private UpdateBlackBox updateBB;
   private boolean isLastUpdate = false;
   private long idx = -2147483648L;
   protected Update.UpdateInitializer initializer;

   public Update(boolean isLastUpdate) {
      this.isLastUpdate = isLastUpdate;
   }

   public Update(Update u) {
      this.id = u.id;
      this.action = u.action;
      this.updateID = u.updateID;
      this.inUpdateRowID = u.inUpdateRowID;
      this.cachedFieldUpdateIDs = u.cachedFieldUpdateIDs;
      this.updateBB = u.updateBB;
      this.isLastUpdate = u.isLastUpdate;
      this.rowsThisUpdate = u.rowsThisUpdate;
      this.tableID = u.tableID;
      this.rowsTillLastUpdate = u.rowsTillLastUpdate;
   }

   public Update(
      UpdateBlackBox.ACTION action,
      int updateID,
      long inUpdateRowID,
      long rowsThisUpdate,
      long rowsTillLastUpdate,
      int tableID,
      UpdateBlackBox updateBlackBox,
      long idx
   ) {
      this.idx = idx;
      this.id = -2147483648L;
      this.action = action;
      this.updateID = updateID;
      this.inUpdateRowID = inUpdateRowID;
      this.updateBB = updateBlackBox;
      this.tableID = tableID;
      this.rowsTillLastUpdate = rowsTillLastUpdate;
      this.rowsThisUpdate = rowsThisUpdate;
      if (Constants.VALIDATE_MODE) {
         this.initializeIDFromIndex(updateBlackBox);
      }
   }

   public Update(
      long id,
      UpdateBlackBox.ACTION action,
      int updateID,
      long inUpdateRowID,
      long rowsThisUpdate,
      long rowsTillLastUpdate,
      int tableID,
      UpdateBlackBox updateBlackBox
   ) {
      this.id = id;
      this.action = action;
      this.updateID = updateID;
      this.inUpdateRowID = inUpdateRowID;
      this.updateBB = updateBlackBox;
      this.tableID = tableID;
      this.rowsTillLastUpdate = rowsTillLastUpdate;
      this.rowsThisUpdate = rowsThisUpdate;
   }

   public void initialize(UpdateBlackBox ubb) {
      if (this.initializer == null) {
         this.runDefaultInitializer(ubb);
      } else {
         this.initializer.initialize(this, ubb);
      }

      if (Constants.VALIDATE_MODE) {
         this.validate(ubb);
      }
   }

   private void validate(UpdateBlackBox ubb) {
      UpdateBlackBox.ACTION verify = ubb.isAction(this.getId(), this.getUpdateID());
      if (this.getAction() != verify) {
         log.warn(
            ""
               + StaticHelper.d("gnWpy6Yxzi5+MvGnHRIh/bRHXpMoBlkkDIQ0dBFA7JEvDqFADY3sk+mYAMD9OgY2FAAgzcCna5eql+kzKA==")
               + ""
               + verify
               + ""
               + StaticHelper.d("MNC94a3K7uws")
               + ""
               + this
         );
      }

      switch (this.getAction()) {
         case ACTION_NEW:
            if (!ubb.isNew(this.getId(), this.getUpdateID())) {
               throw new IllegalArgumentException(
                  ""
                     + StaticHelper.d("e1FSbaPSozoT7SP3W3SKuL8FnK9P5C3nTmK9qSJrpaXb2VwWUJXdJmNUVQuinygv6AiUvMMt0v9r")
                     + ""
                     + this.getId()
                     + ""
                     + StaticHelper.d("OMqkVXNQoK/xpj3IlBu1jif+TwEUqGtva4ONzQ==")
                     + ""
                     + verify
                     + ""
                     + StaticHelper.d("BQFYdPwZNXros0Huro6lMyMqB96zz6c=")
                     + ""
                     + ubb.getNewInWhichUpdateID(this.getId())
                     + ""
                     + StaticHelper.d("E3LPd0G3tv6y")
                     + ""
                     + this
               );
            }
            break;
         case ACTION_CHANGE:
            if (!ubb.isChanged(this.getId(), this.getUpdateID())) {
               throw new IllegalArgumentException(
                  ""
                     + StaticHelper.d("O0ERxOv858v8Bh/8zrJtf746v8LsPPjlOFt1Wx/DzncJjatENhVsywgsKSMTl/Lwd4qB6vAm09mc")
                     + ""
                     + this.getId()
                     + ""
                     + StaticHelper.d("hCJXEKcLdz6GeRZdj+f7vZUmdqyph9kIQDYtNOfgoG8=")
                     + ""
                     + verify
                     + ""
                     + StaticHelper.d("tBXOHEfvBY+o")
                     + ""
                     + this
               );
            }
            break;
         case ACTION_DELETE:
            if (!ubb.isDeleted(this.getId(), this.getUpdateID())) {
               throw new IllegalArgumentException(
                  ""
                     + StaticHelper.d("2NZdSfwFjEVCabkQWyUH5CDqZFJ15NUqszxKu5rxND9EfFHn2FMd+cuDtBLxQxpee8G/XAmPOS3L")
                     + ""
                     + this.getId()
                     + ""
                     + StaticHelper.d("k6WmHGuzrVxiMjLj6PUFOBqppkNvNwgKNAqj8Tyw5yU=")
                     + ""
                     + verify
                     + ""
                     + StaticHelper.d("APlE/qoM/jb6Ql9CjE8AWA8s3PeJ")
                     + ""
                     + ubb.getLastAction(this.getId(), ubb.getLastUpdateID())
                     + ""
                     + StaticHelper.d("0ZqZtjmjjMh8")
                     + ""
                     + this
               );
            }
            break;
         default:
            throw new IllegalArgumentException(
               "" + StaticHelper.d("utj3napt+1dC0lmz0DCJveV945C60ise9rCcnf1GBoEpHv4M9GKcNyWzq051vTQSahnD9w==") + "" + this.getAction()
            );
      }
   }

   public boolean isLastUpdate() {
      return this.isLastUpdate;
   }

   public UpdateBlackBox.ACTION getAction() {
      return this.action;
   }

   public long getId() {
      return this.id;
   }

   public void setID(long id) {
      this.id = id;
   }

   public UpdateBlackBox getUpdateBlackBox() {
      return this.updateBB;
   }

   public int getFieldUpdateID(int fieldID) {
      return this.cachedFieldUpdateIDs == null
         ? this.updateBB.getUpdateIDofLastFieldChange(this.action, this.id, this.updateID, fieldID)
         : this.cachedFieldUpdateIDs[fieldID];
   }

   public int[] getFieldUpdateIDs() {
      return this.cachedFieldUpdateIDs;
   }

   public long getHighestRowIDLastUpdate() {
      if (Constants.VALIDATE_MODE && this.rowsTillLastUpdate < 0L) {
         throw new IllegalAccessError(
            "" + StaticHelper.d("Vq6dF3aYhDrotPqjFB9hKIg+bKPW1U82QvKx16l1+SH/IlZvdbtEjsgEIbyEJZZt180q0Jwm5O9Nbqg=") + "" + this.rowsTillLastUpdate
         );
      } else {
         return this.rowsTillLastUpdate;
      }
   }

   public long getGlobalRowID() {
      return this.rowsTillLastUpdate < 0L ? this.inUpdateRowID : this.inUpdateRowID + this.rowsTillLastUpdate + 1L;
   }

   public void setInUpdateRowID(long rowID) {
      this.inUpdateRowID = rowID;
   }

   public long getInUpdateRowID() {
      if (this.inUpdateRowID == -2147483648L) {
         this.inUpdateRowID = this.updateBB.getRowID(this.id, this.updateID, this.action);
      }

      return this.inUpdateRowID;
   }

   public void setRowsThisUpdate(long rowsThisUpdate) {
      this.rowsThisUpdate = rowsThisUpdate;
   }

   public long getRowsThisUpdate() {
      return this.rowsThisUpdate;
   }

   public void setUpdateID(int updateID) {
      this.updateID = updateID;
   }

   public int getUpdateID() {
      return this.updateID;
   }

   public int getTableID() {
      return this.tableID;
   }

   public void setUpdateInitializer(Update.UpdateInitializer ui) {
      this.initializer = ui;
   }

   public long getIDX() {
      if (this.idx < 0L) {
         throw new IllegalAccessError("" + StaticHelper.d("pAkDgk0PjXE7uyQeGh17DtMxlyAHVpS7ceVRZknAaw==") + "");
      } else {
         return this.idx;
      }
   }

   @Override
   public String toString() {
      StringBuilder buf = new StringBuilder(this.getClass().getSimpleName());
      buf.append("" + StaticHelper.d("VQVZmOvcuD0P") + "");
      if (this.isLastUpdate()) {
         buf.append("" + StaticHelper.d("sPFU38tbOojXsAWS83Om9Jq8cPnKXsYee74=") + "");
      }

      buf.append("" + StaticHelper.d("/CWq1x55bMLkGgRG") + "");
      buf.append(this.id);
      buf.append("" + StaticHelper.d("XkdA3trD1jFSGIJAh9TY/zHJ") + "");
      buf.append(this.updateID);
      buf.append("" + StaticHelper.d("2OJaCNFup9BvlhIeqsu26a0=") + "");
      buf.append(this.action);
      buf.append("" + StaticHelper.d("b2vSw3OjInl0MXwFATtDGJUbEeoJXDs=") + "");
      buf.append(this.inUpdateRowID);
      buf.append("" + StaticHelper.d("i+lmuTm8je5a6Zn6bHsE5mxY++tj") + "");
      buf.append(this.getGlobalRowID());
      buf.append("" + StaticHelper.d("guIhtBjaYfonW5HL1F8eiRgeOGsl5XMe8mn8") + "");
      buf.append(this.rowsTillLastUpdate);
      buf.append("" + StaticHelper.d("R9BH3e9Yj497fSbcYVaVI1CNkO7QW7Gf") + "");
      buf.append(this.getRowsThisUpdate());
      buf.append("" + StaticHelper.d("UQrDIH6eYCUzmU65VMM59w==") + "");
      buf.append(this.updateBB == null ? "" + StaticHelper.d("Xh9K0kC29Dw=") + "" : this.updateBB.getTable().getName());
      buf.append("" + StaticHelper.d("Ju0U8u1zBZ17LRVrmZzu4tk4YJQfdh6I5Go=") + "");
      buf.append(
         this.updateBB == null
            ? "" + StaticHelper.d("gpISJlMnXGqaOje85fJcQb0QLag=") + ""
            : (this.updateID > 0 ? this.updateBB.getMaxID(this.updateID - 1) : "" + StaticHelper.d("oBbGRtMrzAJWIiKC2g==") + "")
      );
      buf.append("" + StaticHelper.d("6e8MfCbSd7Pj6A+jGZhCntRC4UmmGtgZpQ==") + "");
      if (this.cachedFieldUpdateIDs != null) {
         buf.append(Arrays.toString(this.cachedFieldUpdateIDs));
      } else {
         buf.append("" + StaticHelper.d("paK1S/CQnJJmtuhO") + "");
      }

      return buf.append("" + StaticHelper.d("mi5SD3+AKFtt2g==") + "").toString();
   }

   public boolean isInitialized() {
      return this.cachedFieldUpdateIDs != null;
   }

   public void runDefaultInitializer(UpdateBlackBox ubb) {
      if (this.isInitialized()) {
         throw new IllegalAccessError(
            "" + StaticHelper.d("KnPhCDbEwOQm7kBY5fpcEPYSm3Ffmc0AdRFKTESaeTGEMkIMREdfJ+A1yQv0cofJ61iQRuv302elH+kaesFsVjIB7XhNxjNTCzPoS0Ng1bpe3vyi+w==") + ""
         );
      } else {
         this.updateBB = ubb;
         this.initializeIDFromIndex(ubb);
         this.cachedFieldUpdateIDs = ubb.getFieldUpdateIDs(this.action, this.id, this.updateID);
      }
   }

   private void initializeIDFromIndex(UpdateBlackBox updateBB) {
      if (this.id == -2147483648L) {
         switch (this.action) {
            case ACTION_NEW:
               this.id = updateBB.getNewID(this.updateID, this.idx);
               break;
            case ACTION_CHANGE:
               this.id = updateBB.getChangedID(this.updateID, this.idx);
               break;
            case ACTION_DELETE:
               this.id = updateBB.getDeletedID(this.updateID, this.idx);
               break;
            default:
               throw new IllegalArgumentException("" + StaticHelper.d("4gK50A/C6y8vbwgefG+88f5V+Yt5fGjl") + "" + this.action);
         }
      }
   }

   @Override
   public int hashCode() {
      int hash = 217 + (int)(this.id ^ this.id >>> 32);
      hash = 31 * hash + this.updateID;
      return hash ^ this.action.hashCode();
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (!(obj instanceof Update)) {
         return false;
      } else {
         Update otherUpdate = (Update)obj;
         return this.id == otherUpdate.id && this.updateID == otherUpdate.updateID && this.action == otherUpdate.action;
      }
   }

   public boolean equals(Update otherUpdate) {
      return otherUpdate == null ? false : this.id == otherUpdate.id && this.updateID == otherUpdate.updateID && this.action == otherUpdate.action;
   }

   public boolean equals(long id2, int updateID2, int refTableID) {
      return this.id == id2 && this.updateID == updateID2 && this.tableID == refTableID;
   }

   public boolean isNew() {
      return this.action == UpdateBlackBox.ACTION.ACTION_NEW;
   }

   public boolean isChange() {
      return this.action == UpdateBlackBox.ACTION.ACTION_CHANGE;
   }

   public boolean isDelete() {
      return this.action == UpdateBlackBox.ACTION.ACTION_DELETE;
   }

   public interface UpdateInitializer {
      void initialize(Update var1, UpdateBlackBox var2);
   }
}
