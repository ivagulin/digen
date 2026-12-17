package pdgf.core.dataGenerator;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import org.apache.log4j.Logger;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.beans.WorkUnit;
import pdgf.core.dataGenerator.seeding.SeedingScope;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dataGenerator.seeding.SeedingStrategyTable;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;
import pdgf.plugin.PDGFPlugin;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.math.BijectivePermutation;
import pdgf.util.math.GrowingOffsetPermutation;
import pdgf.util.random.PdgfDefaultRandom;

public class UpdateBlackBox extends Element<Table> implements PDGFPlugin {
   public static final Logger log = Logger.getLogger(UpdateBlackBox.class);
   public static final boolean DEBUG = false;
   private static final long UPDATE_RNG_OFFSET = 2L;
   private static final long FIELD_RNG_OFFSET = 4L;
   private SeedingStrategyTable seedingStrat;
   private AbstractPDGFRandom seedingRng;
   private AbstractPDGFRandom updateRNG;
   private AbstractPDGFRandom fieldRNG;
   private Table table;
   private int tableID = Integer.MIN_VALUE;
   private int fieldCount;
   private double[] fieldUpdatePercentagesCache;
   protected int lastUpdateID = Integer.MIN_VALUE;
   private long tableSeed;
   protected long historicalRowCount;
   private long minNewRowsPerUpdate;
   private long newIdsPerUpdate;
   private long deletedIdsPerUpdate;
   private long changedIdsPerUpdate;
   private GrowingOffsetPermutation deletedPerm;
   private long[] deletedPerm_sizes;
   private long[] deletedPerm_offsets;
   private BijectivePermutation[] updateLinesPermutation;
   private long[] changedPerm_offsets;
   private long[][] changedPerm_offsets_2d;
   private UpdateBlackBox.RowIDProvider rowIdProvider = null;
   private boolean allNew;

   public UpdateBlackBox() throws ConfigurationException {
      super("" + StaticHelper.d("WXORvF+ieRxaUZ6QkDkwalUiF5gsDw==") + "", "" + StaticHelper.d("Sy8Rw/mLE7Zzhg9gg9NbJVY2IVAQlUWnph6DYFEVBjNhDDZ/I8c=") + "");
   }

   public boolean initialize(Table t) throws ConfigurationException, XmlException {
      this.table = t;
      this.tableID = t.getTableID();
      Field[] fields = t.getFields();
      this.fieldCount = fields.length;
      this.lastUpdateID = t.getUpdateLastID();
      if (this.getLastUpdateID() <= 0) {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("Ly3qS3WZWphUIO2W")
               + ""
               + UpdateBlackBox.class.getSimpleName()
               + ""
               + StaticHelper.d("Za8rWbYmxD+vIhmd7PPkXlKS8gm4QhjcvfRss8PlzTrBiBRHg7+aPg==")
               + ""
               + Table.NODE_PARSER_updateLastID
               + ""
               + StaticHelper.d("Sho3d8Z8vrs6EXL/suU=")
               + ""
               + this.lastUpdateID
               + ""
               + StaticHelper.d("cYSgyiBejPc9ScnsGKF/4zLnTt2WZS/IXuhbIHgJtCmunsw=")
               + ""
         );
      } else {
         this.minNewRowsPerUpdate = t.getMinNewRowsPerUpdate();
         this.historicalRowCount = t.getSize();
         this.newIdsPerUpdate = (long)Math.floor(this.minNewRowsPerUpdate * t.getNewPercentage() / 100.0);
         this.deletedIdsPerUpdate = (long)Math.floor(this.minNewRowsPerUpdate * t.getDeletePercentage() / 100.0);
         this.changedIdsPerUpdate = (long)Math.floor(this.minNewRowsPerUpdate * t.getChangedPercentage() / 100.0);
         this.fieldUpdatePercentagesCache = new double[this.fieldCount];

         for (int fieldID = 0; fieldID < this.fieldCount; fieldID++) {
            this.fieldUpdatePercentagesCache[fieldID] = fields[fieldID].getUpdatePercentage();
         }

         if (this.minNewRowsPerUpdate < 3L && t.getNewPercentage() != 100.0) {
            this.error(
               ""
                  + StaticHelper.d("hmoQi3DEyqcq")
                  + ""
                  + Table.NODE_PARSER_minUpdateSize
                  + ""
                  + StaticHelper.d("gi1T1llcBNdNLmuVYKA=")
                  + ""
                  + this.minNewRowsPerUpdate
                  + ""
                  + StaticHelper.d("rw2ER6q+A8nlTRRe9bog5fQPL0k9g/7k8bJ9rCrEwa41lg==")
                  + ""
                  + Integer.MAX_VALUE
                  + ""
                  + StaticHelper.d("557JVRGiTdBrpZ2Seig=")
                  + ""
                  + Table.NODE_PARSER_newPercentage
                  + ""
                  + StaticHelper.d("csBX3F6sSpudT+0Ge+nLlA==")
                  + ""
            );
         }

         if (this.changedIdsPerUpdate == 0L && t.getChangedPercentage() != 0.0 && this.newIdsPerUpdate > 1L) {
            this.changedIdsPerUpdate = 1L;
            this.newIdsPerUpdate--;
         }

         if (this.deletedIdsPerUpdate == 0L && t.getDeletePercentage() != 0.0 && this.newIdsPerUpdate > 1L) {
            this.deletedIdsPerUpdate = 1L;
            this.newIdsPerUpdate--;
         }

         if (this.minNewRowsPerUpdate != this.changedIdsPerUpdate + this.deletedIdsPerUpdate + this.newIdsPerUpdate) {
            this.newIdsPerUpdate = this.minNewRowsPerUpdate - (this.changedIdsPerUpdate + this.deletedIdsPerUpdate);
         }

         SeedingStrategy projectSeedStrat = this.getProject().getSeedingStrategy();
         this.seedingStrat = (SeedingStrategyTable)projectSeedStrat.getSeedingStrategy(SeedingScope.TABLE, this.tableID);
         this.tableSeed = this.seedingStrat.getTableSeed(this.tableID);
         this.checkSizeConstrains();
         this.init();
         if (Constants.VALIDATE_MODE) {
         }

         this.allNew = this.deletedIdsPerUpdate == 0L && this.changedIdsPerUpdate == 0L;
         return true;
      }
   }

   public boolean isOnlyNewActions() {
      return this.allNew;
   }

   private void init() {
      this.seedingRng = this.getNewElementRng(1L);
      this.updateRNG = this.getNewElementRng(1L);
      this.fieldRNG = this.getNewElementRng(1L);
      if (this.table != null && this.table.getProject().isClone()) {
         Table rootsTable = this.table.getProject().getCloneSource().getTable(this.table.getTableID());
         UpdateBlackBox that = rootsTable.getUpdateBlackBox();
         this.updateLinesPermutation = that.updateLinesPermutation;
         this.deletedPerm_sizes = that.deletedPerm_sizes;
         this.deletedPerm_offsets = that.getDeletedPerm_offsets();
         this.changedPerm_offsets = that.changedPerm_offsets;
         this.changedPerm_offsets_2d = that.changedPerm_offsets_2d;
         this.deletedPerm = that.getDeletedPerm();
         this.rowIdProvider = that.rowIdProvider;
      } else {
         this.updateLinesPermutation = new BijectivePermutation[this.getLastUpdateID() + 1];

         for (int updateID = 0; updateID < this.updateLinesPermutation.length; updateID++) {
            BijectivePermutation perm = BijectivePermutation.newInstance(this.getRowsInUpdate(updateID), this.getUpdateRng(updateID));
            this.updateLinesPermutation[updateID] = perm;
         }

         this.deletedPerm_sizes = new long[this.getLastUpdateID() + 1];
         this.deletedPerm_offsets = new long[this.getLastUpdateID() + 1];
         this.changedPerm_offsets = new long[this.getLastUpdateID() + 1];
         this.changedPerm_offsets_2d = new long[][]{this.changedPerm_offsets};

         for (int i = 0; i < this.deletedPerm_sizes.length; i++) {
            this.deletedPerm_sizes[i] = this.getMaxID(i) + 1L;
            if (i == this.getDeletedPerm_offsets().length - 1) {
               this.getDeletedPerm_offsets()[i] = this.getDeletedPerm_offsets()[i - 1];
               this.changedPerm_offsets[i] = this.getDeletedPerm_offsets()[i - 1];
            } else {
               this.getDeletedPerm_offsets()[i] = this.getDeletedIDsCountInUpdate(i + 1);
               this.changedPerm_offsets[i] = this.getChangedIDsCountInUpdate(i + 1);
            }
         }

         this.deletedPerm = new GrowingOffsetPermutation(this.deletedPerm_sizes, this.getDeletedPerm_offsets(), this.getNewElementRng(this.tableSeed));
         this.rowIdProvider = this.newCDCUpdateProducerInstance(0, new ArrayBlockingQueue<>(1), 1, 1).getRowIdMappigProvider();
      }
   }

   private void debugPrint() {
      for (int updateID = 0; updateID < this.getLastUpdateID() + 1; updateID++) {
         long newCount = this.getNewIDsCountInUpdate(updateID);
         long delCount = this.getDeletedIDsCountInUpdate(updateID);
         long chgCount = this.getChangedIDsCountInUpdate(updateID);
         System.out
            .println(
               ""
                  + StaticHelper.d("o356CGBx8+plSiwMxDb5cbY=")
                  + ""
                  + updateID
                  + ""
                  + StaticHelper.d("L4XOAKYgqRag")
                  + ""
                  + this.getLastUpdateID()
                  + ""
                  + StaticHelper.d("SHtxK8HjcROzJokUlg==")
                  + ""
                  + newCount
                  + ""
                  + StaticHelper.d("RNVuAYNNkvS4N7JRYQ==")
                  + ""
                  + chgCount
                  + ""
                  + StaticHelper.d("R/pwD11wxTskdQBSzw==")
                  + ""
                  + delCount
            );

         for (int i = 0; i < newCount; i++) {
            System.out
               .println("" + StaticHelper.d("jVtr8cGGYjcvPD7ZRw==") + "" + i + "" + StaticHelper.d("neh9BtKw2MDOjg==") + "" + this.getNewID(updateID, i));
         }

         for (int i = 0; i < delCount; i++) {
            System.out
               .println("" + StaticHelper.d("VoJWdAdWxFLkm+WqHg==") + "" + i + "" + StaticHelper.d("O2v3y0SyRh4fqg==") + "" + this.getDeletedID(updateID, i));
         }

         for (int i = 0; i < chgCount; i++) {
            System.out
               .println("" + StaticHelper.d("HFC7gueeCORTk1p2CQ==") + "" + i + "" + StaticHelper.d("E2UDL48qZyHDRw==") + "" + this.getChangedID(updateID, i));
         }

         if (updateID == 2) {
            System.out.println("" + StaticHelper.d("vZtayXK5T6z/XaQ=") + "");
            updateID = this.getLastUpdateID() - 1;
         }
      }
   }

   private void validate() {
      for (int updateID = 0; updateID <= this.getLastUpdateID(); updateID++) {
         long firstID = updateID > 0 ? this.getMaxID(updateID - 1) + 1L : 0L;
         long maxID = this.getMaxID(updateID);
         long cur_ID = firstID;

         while (cur_ID <= maxID) {
            cur_ID++;
         }
      }
   }

   private void checkSizeConstrains() throws ConfigurationException {
      boolean errorFound = false;
      int errorID = 1;
      StringBuilder errMsg = new StringBuilder();
      if (this.newIdsPerUpdate + this.deletedIdsPerUpdate + this.changedIdsPerUpdate != this.minNewRowsPerUpdate) {
         errorFound = true;
         errMsg.append(
            ""
               + StaticHelper.d("lT4PM/JPFay3+5zWW8M=")
               + ""
               + errorID++
               + ""
               + StaticHelper.d(
                  "9yEtrm4LLhpWwMCoLslLCepA+L5fXqD0A1cfXRB6mrIyLiIk0TVZ+kOhWHbEJlkdcwIliMKulAxhcWOX6QUGBsgWXgvFXrD2jJhLSjcgXiOdYdpLyx8jwLriDq0ybEX2V4jFeZ4="
               )
               + ""
               + this.newIdsPerUpdate
               + ""
               + StaticHelper.d("RxD+7Tvf4jy3J2E=")
               + ""
               + this.deletedIdsPerUpdate
               + ""
               + StaticHelper.d("aoq+hAPi7yFxExE=")
               + ""
               + this.changedIdsPerUpdate
               + ""
               + StaticHelper.d("p33B3PCfm1/EDXIW")
               + ""
               + this.minNewRowsPerUpdate
               + ""
               + StaticHelper.d("aC0XTKGirDip")
               + ""
         );
      }

      if (this.historicalRowCount <= 0L) {
         errorFound = true;
         errMsg.append(
            ""
               + StaticHelper.d("EUo0GDTobjbbIE/enbw=")
               + ""
               + errorID++
               + ""
               + StaticHelper.d("n/yBgIkDf4tr/oNxII1fXLxnkFyerFJr4FMUojvm56QBokY/rK2l0Q==")
               + ""
               + this.historicalRowCount
               + ""
               + StaticHelper.d("N4L72+UViZ3eIrwAgxNAeqv1Cd4xp2v5UjQ=")
               + ""
         );
      }

      if (this.newIdsPerUpdate < 0L) {
         errorFound = true;
         errMsg.append(
            ""
               + StaticHelper.d("G/UvMtLcHBg3Lisp9HM=")
               + ""
               + errorID++
               + ""
               + StaticHelper.d("DDcZ7sNOxuag6ZbpKqUj/HLRrEfZlxHEzgoR4W/MyG8=")
               + ""
               + this.newIdsPerUpdate
               + ""
               + StaticHelper.d("iwWIEyRYTjv358pk+8NwEm10PLptx1t7cPbFjQ==")
               + ""
               + Table.NODE_PARSER_newPercentage
               + ""
               + StaticHelper.d("vj+1y3WIhG40P/BvNP8=")
               + ""
               + this.table.getNewPercentage()
               + ""
               + StaticHelper.d("H/X1k1fvKGan")
               + ""
         );
      }

      if (this.historicalRowCount < this.deletedIdsPerUpdate) {
         errorFound = true;
         errMsg.append(
            ""
               + StaticHelper.d("9+zREQR4GcXeYPJk/Xc=")
               + ""
               + errorID++
               + ""
               + StaticHelper.d("cNGkPF3hkvacmvSEh5yP3vlAOiA9wWMh9vRla2qvyAiB3VFvugJjGr6yJJwVXhtLIFrrN6inLeDy")
               + ""
               + this.deletedIdsPerUpdate
               + ""
               + StaticHelper.d("+Iq9lgHniNyUfGd2jKvwGbm2pY6ypFO2VuWU9JgtH5yDzxDLVz++a0KibPuMSY/lOaklXsBhAWa3ZMhJfhpAkA==")
               + ""
               + Table.NODE_PARSER_size
               + ""
               + StaticHelper.d("tN3C+2To3kUM/dVCY2GJYrMo4rN+Yu7MjwMs7w==")
               + ""
               + Table.NODE_PARSER_minUpdateSize
               + ""
               + StaticHelper.d("C9UyRJY/d+ao")
               + ""
               + this.minNewRowsPerUpdate
               + ""
               + StaticHelper.d("YNxHe+zF6LsMe6ec")
               + ""
               + Table.NODE_PARSER_deletePercentage
               + ""
               + StaticHelper.d("l/yNi2LoHJ9o")
               + ""
               + this.table.getDeletePercentage()
               + ""
               + StaticHelper.d("lQDryyjcgLg6RfJB")
               + ""
               + this.deletedIdsPerUpdate
               + ""
               + StaticHelper.d("GTP4RxDG5FNA6w==")
               + ""
         );
      }

      if (this.newIdsPerUpdate < this.deletedIdsPerUpdate) {
         long lastValidUpdateID = (this.historicalRowCount - this.newIdsPerUpdate) / (this.deletedIdsPerUpdate - this.newIdsPerUpdate);
         if (lastValidUpdateID < this.getLastUpdateID()) {
            errorFound = true;
            errMsg.append(
               ""
                  + StaticHelper.d("jqgMpP8HjdC3Y9NlH8M=")
                  + ""
                  + errorID++
                  + ""
                  + StaticHelper.d("sS1L1yt0duWnd1CPYUXPT7IIKdFjxLdtPzRt+FbiSmb/K4ONKfAkjFn++lo3DA8BXvJXsw==")
                  + ""
                  + Table.NODE_PARSER_updateLastID
                  + ""
                  + StaticHelper.d("/JoUyt1hj64kZYY1OA==")
                  + ""
                  + lastValidUpdateID
                  + ""
                  + StaticHelper.d("vJGHP1g1QDc9pCntE5JWNq/zzhZFT2t3FVjSAodlXahBDCDHshSv4lbY6zQ4d84JGdYj06TiykOQmw==")
                  + ""
                  + lastValidUpdateID
                  + ""
                  + StaticHelper.d(
                     "BZlthB2UuzJrz1u2f24jTA7ntUg2GLw4bhwS6gpxIR4sVUqrDZY9HSWVEcG8iNYAtV3pkKYRxPpzY9I3qRL7ysI00EyzgOYjc27XTWlAg3/e6ji9kbzKiIRXUlcWFUDQkbkJOmTc186SGfhVVNUFSIhDBOuPwxIET+8="
                  )
                  + ""
                  + Table.NODE_PARSER_newPercentage
                  + ""
                  + StaticHelper.d("fTX+2M/V4x+7gWQ=")
                  + ""
                  + this.table.getNewPercentage()
                  + ""
                  + StaticHelper.d("YN+SfhnmJnd5yJRfAsbIdXnJrjrosTMW5pWj")
                  + ""
                  + Table.NODE_PARSER_deletePercentage
                  + ""
                  + StaticHelper.d("+8bXtLzT1J9KOG8=")
                  + ""
                  + this.table.getDeletePercentage()
                  + ""
                  + StaticHelper.d("kIbBBq/M+GZvrg==")
                  + ""
            );
         }
      }

      if (errorFound) {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("lSKDYtsffnReB0G62vteLqIXY/Xa9ikT/9q/Au2TDEmAfzGuYikLARVMpk54")
               + ""
               + XMLUtil.getXmlNodePath(this.table.getXmlNode())
               + ""
               + StaticHelper.d("Iz4zOCuVLGsY")
               + ""
               + errMsg
               + ""
               + StaticHelper.d("R2AvAWvZIQ/3l5v1sX7FboPr54B+stIXVINY6A==")
               + ""
               + this.toString()
         );
      }
   }

   public GrowingOffsetPermutation getInternalPermutation() {
      return this.getDeletedPerm();
   }

   public long getRowsInUpdate(int updateID) {
      this.validateUpdateID(updateID);
      return updateID == 0 ? this.historicalRowCount : this.minNewRowsPerUpdate;
   }

   public long getRowID(long id, int updateID, UpdateBlackBox.ACTION action) {
      if (this.rowIdProvider == null) {
         this.throwMissingRowProviderException();
      }

      return this.rowIdProvider.getRowID(id, updateID, action, this);
   }

   private void throwMissingRowProviderException() {
      throw new NullPointerException(
         ""
            + StaticHelper.d(
               "0nBx2FnrFNOezaMtQnTt0Ulk1JMuSzl2oBZxj1A3yxcRxbqhXKRc8ltJbXwFAGBP1Gb6v8uiir+NbTyfr5o7c8LNI/1N5jRCfem2u+ZLlOCGOEpqbjG4K4ZQbTcnuE7CcSX9Rq6PbxZNmsE5p57bO2Pcjj7YL9z+9lu01y4c2FIK"
            )
            + ""
            + Integer.toHexString(System.identityHashCode(this))
            + ""
            + StaticHelper.d("uy1DmKZd0kOo")
            + ""
            + this
      );
   }

   public int getLastUpdateID() {
      return this.lastUpdateID;
   }

   public long getMaxRowID(int updateID) {
      this.validateUpdateID(updateID);
      return this.getRowsInUpdate(0) - 1L + this.minNewRowsPerUpdate * updateID;
   }

   public long getMaxID(int updateID) {
      this.validateUpdateID(updateID);
      return this.getRowsInUpdate(0) - 1L + this.newIdsPerUpdate * updateID;
   }

   public long getNewIDsCountInUpdate(int updateID) {
      this.validateUpdateID(updateID);
      return updateID == 0 ? this.getRowsInUpdate(0) : this.newIdsPerUpdate;
   }

   public long getChangedIDsCountInUpdate(int updateID) {
      this.validateUpdateID(updateID);
      return updateID == 0 ? 0L : this.changedIdsPerUpdate;
   }

   public long getDeletedIDsCountInUpdate(int updateID) {
      this.validateUpdateID(updateID);
      return updateID == 0 ? 0L : this.deletedIdsPerUpdate;
   }

   public void validateUpdateID(int updateID) {
      if (updateID < 0) {
         this.throwIllegalUpdateIDException(updateID);
      }
   }

   private void throwIllegalUpdateIDException(int updateID) {
      throw new IllegalArgumentException(
         ""
            + StaticHelper.d("H+6IdkfRfIvv3Uo2amx78Mpn")
            + ""
            + updateID
            + ""
            + StaticHelper.d("DBpasnia6NUHbqDdSFJPmcZ+ALx/zJOxR8ZnWGnZGmxR67Ilvw==")
            + ""
            + this.lastUpdateID
            + ""
            + StaticHelper.d("4l8WaN2LnDLC")
            + ""
      );
   }

   private void validateUpdateID_strict(int updateID) {
      if (updateID < 0 || updateID > this.lastUpdateID) {
         this.throwIllegalUpdateIDException(updateID);
      }
   }

   protected long[] getNewIDs(int updateID) {
      this.validateUpdateID(updateID);
      long count = this.getNewIDsCountInUpdate(updateID);
      if (count <= 0L) {
         this.throwGetNewIDSCountInUpdateError(updateID, false);
      } else if (count > 2147483647L) {
         this.throwGetNewIDSCountInUpdateError(updateID, true);
      }

      long[] newIDs = new long[(int)count];
      long offset = 0L;
      if (updateID > 0) {
         offset = this.getMaxID(updateID - 1) + 1L;
      }

      for (int i = 0; i < newIDs.length; i++) {
         newIDs[i] = offset + i;
      }

      return newIDs;
   }

   private void throwGetNewIDSCountInUpdateError(int updateID, boolean exception) {
      String msg = this.getNodeInfo()
         + ""
         + StaticHelper.d("SU0AtYzl4iHUywn0UA85hH4ZdfbBsDShHfOJOxcZ/N+oSZlPqeCAHjzj5pC3b1vNAGwpxpdC")
         + ""
         + updateID
         + ""
         + StaticHelper.d("gMvN1dcJFrnAgpC2hjLdtlLifFzRZh25XHQl+pPcRrNsuUqPGnI7")
         + ""
         + Integer.MAX_VALUE
         + ""
         + StaticHelper.d("H/pMT2bkzRGf")
         + "";
      if (exception) {
         throw new IllegalArgumentException(msg);
      } else {
         log.fatal(msg);
      }
   }

   public long getNewID(int updateID, long index) {
      assert index >= 0L : "" + StaticHelper.d("zZSqfRX6Dif8lEZfK9n6Q7KaRbm+fV8=") + "" + index;

      this.validateUpdateID(updateID);
      if (index >= this.getNewIDsCountInUpdate(updateID)) {
         this.throwGetNewIDException(updateID, index);
      }

      long id;
      if (updateID > 0) {
         id = index + this.getMaxID(updateID - 1) + 1L;
      } else {
         id = index;
      }

      if (Constants.VALIDATE_MODE) {
         this.validateGetNewID(updateID, id);
      }

      return id;
   }

   private void validateGetNewID(int updateID, long id) {
      this.validateUpdateID(updateID);
      UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID);
      if (at.action != UpdateBlackBox.ACTION.ACTION_NEW || updateID != at.updateID) {
         throw new IllegalArgumentException(
            ""
               + StaticHelper.d(
                  "VELO+x1bCgwSTbNlo0ZIRbn8fy060PdImW6o0JePzFDxfTMrPbKNTQo7qIq4WEcIgKlL/eTUGXK+T9ODAukUlrzZTteRYJVLcfhp7wj7NY9JH87fZHnC9r67GoCMb3N/4jKoDuLwktAkHCN6dGL9kfhRclE0XmbrhPqG0sDf"
               )
               + ""
               + id
               + ""
               + StaticHelper.d("cCTcQaifzqBB")
               + ""
               + UpdateBlackBox.ACTION.ACTION_NEW
               + ""
               + StaticHelper.d("x0at0y4whMzz4afmNmkRFF6Io0qpqXPO5tIO1Zh1")
               + ""
               + at
         );
      }
   }

   private void throwGetNewIDException(int updateID, long index) {
      throw new IllegalArgumentException(
         ""
            + StaticHelper.d("7EHBCIXGZfiLrG7Nwsdt1YiXvGXPTe9htRaK6xgzx1s=")
            + ""
            + this.getNodeInfo()
            + ""
            + StaticHelper.d("/mWR9mUxeGy80S07kZaBt1t0396AA0/i5U4lqlzN72O6O8gHdDU6yM935FYRcClOufnqGa0=")
            + ""
            + index
            + ""
            + StaticHelper.d("Izy5f9IaLecTJajP8AWocw5qv7iYjr122j5tmOE2KePf5HJqy2Pqc5LCHeI=")
            + ""
            + updateID
            + ""
            + StaticHelper.d("+yThRkFSWcx8UbPde12qm0Cr99VdBiolt/BcYYJk")
            + ""
            + (this.getNewIDsCountInUpdate(updateID) - 1L)
            + ""
            + StaticHelper.d("E3yEm5pF0Oi8Zg==")
            + ""
            + this
      );
   }

   protected long[] getChangedIDs(int updateID) {
      assert updateID >= 0 : "" + StaticHelper.d("sVQ9PDnu2BaY9dg/QMjsxViWCkjyBQ23Zf8=") + "" + updateID;

      this.validateUpdateID(updateID);
      if (updateID == 1) {
         return new long[0];
      } else {
         long count = this.getChangedIDsCountInUpdate(updateID);
         if (count > 2147483647L) {
            this.throwGetChangedIDsException();
         }

         long[] changedIDs = new long[(int)count];
         long offset = this.getDeletedPerm_offsets()[updateID - 1];

         for (int i = 0; i < changedIDs.length; i++) {
            changedIDs[i] = this.getDeletedPerm().getPermutation(i + offset, updateID - 1);
         }

         return changedIDs;
      }
   }

   private void throwGetChangedIDsException() {
      throw new IllegalArgumentException(
         ""
            + StaticHelper.d("LfF//AM3qad9hh05gqofYEI8eKcM2Ej9Wtxs")
            + ""
            + this.getNodeInfo()
            + ""
            + StaticHelper.d(
               "rn9T1n9NuK2sby/shxazck/nwed2rv2AbxZy7QrexxNsO7FwOrPG0rzYRo1AQCInGI27TEvZsYAMUCeS6HmgUaQdsmdzvhe/jXHq14JMg0YQVdxFE5LGicvh0IPyEqbJCBKStfyo7bwF7psBTLjj+yVcLIwIeO2g5cGxYhufWzFM+Bxn6SlQZOQ7GeGYZeG7aWWyRw=="
            )
            + ""
      );
   }

   public long getChangedID(int updateID, long index) {
      this.validateUpdateID(updateID);
      if (index >= this.getChangedIDsCountInUpdate(updateID)) {
         this.throwGetChangedIDIndexException(updateID, index);
      }

      if (updateID < 1) {
         return -1L;
      } else {
         long id = this.getDeletedPerm().getPermutation(index + this.getDeletedPerm_offsets()[updateID - 1], updateID - 1);
         if (Constants.VALIDATE_MODE) {
            this.validateGetChangedID(updateID, id);
         }

         return id;
      }
   }

   private void validateGetChangedID(int updateID, long id) {
      this.validateUpdateID(updateID);
      UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID);
      if (at.action != UpdateBlackBox.ACTION.ACTION_CHANGE || updateID != at.updateID) {
         throw new IllegalArgumentException(
            ""
               + StaticHelper.d(
                  "/mosXvgTkulieoCc4oHGb8zraNY8wVyLfC9yo8OsEtXZyeyYoTyfJVREHs68soJyvZT6rDFN1EMXtDn2UfKaVcCgjDxmiZ0yxa19Rss1X+1RafJiLHn1Rlcr5b0Bx+eZK6jua7PyLRLRlaux9nhS+OkGf/haFS/cAq3TgKzT"
               )
               + ""
               + id
               + ""
               + StaticHelper.d("Mqoj7DEJVOum")
               + ""
               + UpdateBlackBox.ACTION.ACTION_CHANGE
               + ""
               + StaticHelper.d("CUka2UGVNcAY4CLea/rVBqFhpWXA2j5YgsiRoaRK")
               + ""
               + at
         );
      }
   }

   private void throwGetChangedIDIndexException(int updateID, long index) {
      throw new IllegalArgumentException(
         ""
            + StaticHelper.d("ZzJr+l04IRabXs4vopEfOjxeNVGcR6SRZH1ipTT+sr4=")
            + ""
            + this.getNodeInfo()
            + ""
            + StaticHelper.d("q242cX8yIWfQZbNl0ymBGaiAuQ06ndz/dwXURcXpXv0uh5s7wy2xLdLTL1+cdee4isSz5nHrAgAn")
            + ""
            + index
            + ""
            + StaticHelper.d("CMyixxf1WY9ArzV8O0LG1NJAARbleJ3KV7lP+3GddCNpSzZF8gZH69jmp3Y=")
            + ""
            + updateID
            + ""
            + StaticHelper.d("+KScwmFu28xJG/Xa5HojY7l6N9YVWGpjsSw2VlL4")
            + ""
            + (this.getChangedIDsCountInUpdate(updateID) - 1L)
            + ""
            + StaticHelper.d("jtbNphruppniyQ==")
            + ""
            + this
      );
   }

   protected long[] getDeletedIDs(int updateID) {
      assert updateID >= 0 : "" + StaticHelper.d("68pvmWTP2kt2J1M94m0g47Cue7MFPWljKBA=") + "" + updateID;

      this.validateUpdateID(updateID);
      if (updateID == 1) {
         return new long[0];
      } else {
         long count = this.getDeletedPerm_offsets()[updateID - 1];
         if (count > 2147483647L) {
            this.throwGetDeletedIDsException();
         }

         long[] deletedIDs = new long[(int)count];

         for (int i = 0; i < deletedIDs.length; i++) {
            deletedIDs[i] = this.getDeletedPerm().getPermutation(i, updateID - 1);
         }

         return deletedIDs;
      }
   }

   private void throwGetDeletedIDsException() {
      throw new IllegalArgumentException(
         this.getNodeInfo()
            + ""
            + StaticHelper.d(
               "7Tjx1g0SFpGBkqPFRsXqPVXQ9SSj+Lx4SqU78jhmbkxN8DvtqyLUpDr/v1jOfqAJu4SwTXvGH3PU2cs331XKf1HvkjTGeq5IdGSrQPPkO8lMQN5eHS8gI3JEv4orSLnSQLC7epO4PwQvZxB5WrP9H0F/eUMX26Fv2w66z6A4KKXkIAHNsZSp38Ls7SrWI5cKlv/JKg=="
            )
            + ""
      );
   }

   public long getDeletedID(int updateID, long index) {
      this.validateUpdateID(updateID);
      if (index >= this.getDeletedIDsCountInUpdate(updateID)) {
         this.invalidDeletedIndex(updateID, index);
      }

      if (updateID < 1) {
         return -1L;
      } else {
         long id = this.getDeletedPerm().getPermutation(index, updateID - 1);
         if (Constants.VALIDATE_MODE) {
            this.validateGetDeletedID(updateID, id);
         }

         return id;
      }
   }

   public void validateGetDeletedID(int updateID, long id) {
      this.validateUpdateID(updateID);
      UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID);
      if (at.action != UpdateBlackBox.ACTION.ACTION_DELETE || updateID != at.updateID) {
         throw new IllegalArgumentException(
            ""
               + StaticHelper.d(
                  "nkx0U5FJOXFeDM3LC3GXaxTSwIqDlhkvGSBwbyRqGnsZbgIxpq9z5lzCG0Eehs4uJc4a49qvJeDkvbxuv0zw9szZT8Cxl0E80stoI30xKTDMy0vSyS4YBIR1KrZRzTFrxs0W5IG7TcCf0MRhXlHktlcokMz8HhAeGCn6gN/I"
               )
               + ""
               + id
               + ""
               + StaticHelper.d("YmDatNEE0rG/")
               + ""
               + UpdateBlackBox.ACTION.ACTION_DELETE
               + ""
               + StaticHelper.d("BxFltEUnsZV0ub4oi3qyV7A8i8gMJOq77duzi25i")
               + ""
               + at
         );
      }
   }

   public void invalidDeletedIndex(int updateID, long index) {
      throw new IllegalArgumentException(
         ""
            + StaticHelper.d("KHKk6SdIxkogpnVyHyujsIGp/ZfD+iJVXJZ/zdrp2aA=")
            + ""
            + this.getNodeInfo()
            + ""
            + StaticHelper.d("cu83f+jDlTJjY4CywuF4uwZBoTxeNbEKI81SbEUmHWxqBk6qObCuxVeEISbjmIj+Yx+vsy3+Assm")
            + ""
            + index
            + ""
            + StaticHelper.d("u4IpEV6vx1KCX/trFfnzgLHC1mQb3qmjW0AQcheHIA/c6GOrf7g0f727aQ==")
            + ""
            + updateID
            + ""
            + StaticHelper.d("MImy8aOMNQ1gWjZPG+VGn+3btnu3s4N40Y+M00BB")
            + ""
            + (this.getDeletedIDsCountInUpdate(updateID) - 1L)
            + ""
            + StaticHelper.d("HwC/rJs9y2IRRQ==")
            + ""
            + this
      );
   }

   private UpdateBlackBox.ACTION getChangedOrDeletedinUpdateID(long id, int updateID) {
      assert id >= 0L : "" + StaticHelper.d("mSLQAr/zFWQM10Spa8bjgjME+M0=") + "" + id;

      this.validateUpdateID(updateID);
      long toCheck = this.getDeletedPerm().getInversePermutationInGeneration(id, updateID - 1);
      long offset = this.getDeletedPerm_offsets()[updateID - 1];
      long last = this.getChangedIDsCountInUpdate(updateID) + offset;
      if (toCheck < offset) {
         return UpdateBlackBox.ACTION.ACTION_DELETE;
      } else {
         return toCheck >= offset && toCheck < last ? UpdateBlackBox.ACTION.ACTION_CHANGE : UpdateBlackBox.ACTION.NOT_AFFECTED;
      }
   }

   public UpdateBlackBox.ACTION isAction(long id, int updateID) {
      this.validateUpdateID(updateID);
      if (updateID > 0 && this.getNewIDsCountInUpdate(updateID) != this.getRowsInUpdate(updateID)) {
         int newUpdateID = this.getNewInWhichUpdateID(id);
         if (newUpdateID == updateID) {
            return UpdateBlackBox.ACTION.ACTION_NEW;
         } else {
            return newUpdateID > updateID ? UpdateBlackBox.ACTION.IN_FUTURE : this.getChangedOrDeletedinUpdateID(id, updateID);
         }
      } else {
         return UpdateBlackBox.ACTION.ACTION_NEW;
      }
   }

   public int getNewInWhichUpdateID(long id) {
      if (id < 0L) {
         this.throwIllegalIDException(id);
      }

      long histPart = this.getRowsInUpdate(0);
      if (id < histPart) {
         return 0;
      } else {
         int gen = 1 + (int)((id - histPart) / this.newIdsPerUpdate);
         if (gen > this.getLastUpdateID()) {
            this.throwIllegalIDException(id);
         }

         return gen;
      }
   }

   private void throwIllegalIDException(long id) {
      throw new IllegalArgumentException(
         this.getNodeInfo()
            + ""
            + StaticHelper.d("1bum4Cz7108AR+nQftZ5l8VUJQ==")
            + ""
            + id
            + ""
            + StaticHelper.d("QXszsI3QuSUGzlKCbqPqtQ45sc1X2CB4WNsTAA==")
            + ""
            + this.getMaxID(this.getLastUpdateID())
            + ""
            + StaticHelper.d("mmMCwZPzdDfjQg==")
            + ""
      );
   }

   public UpdateBlackBox.ActionTupel getLastAction(long id, int updateIDtoStart) {
      assert updateIDtoStart >= 0 : "" + StaticHelper.d("hVWmLGjzfnK5/hfNKtUbxMKMHUKvjpWv72OaDXD06u2x") + "" + updateIDtoStart;

      assert id >= 0L : "" + StaticHelper.d("2Mw9gFqPAS6Lz5Vl8qsIk+mjdKA=") + "" + id;

      this.validateUpdateID(updateIDtoStart);
      int newUpdateID = this.getNewInWhichUpdateID(id);
      if (Constants.VALIDATE_MODE) {
         this.validateGetLastAction(id, updateIDtoStart, newUpdateID);
      }

      if (this.isOnlyNewActions()) {
         return new UpdateBlackBox.ActionTupel(UpdateBlackBox.ACTION.ACTION_NEW, newUpdateID);
      } else if (updateIDtoStart == newUpdateID) {
         return new UpdateBlackBox.ActionTupel(UpdateBlackBox.ACTION.ACTION_NEW, newUpdateID);
      } else {
         GrowingOffsetPermutation.InverseElement element = this.getDeletedPerm()
            .getInversePermutationOffsets(id, updateIDtoStart - 1, this.changedPerm_offsets_2d);
         switch (element.offsetArrayID) {
            case -1:
               if (Constants.VALIDATE_MODE) {
                  this.validateGetLastActionOffset(newUpdateID, element);
               }

               return new UpdateBlackBox.ActionTupel(UpdateBlackBox.ACTION.ACTION_NEW, element.generation);
            case 0:
               return new UpdateBlackBox.ActionTupel(UpdateBlackBox.ACTION.ACTION_DELETE, element.generation + 1);
            case 1:
               return new UpdateBlackBox.ActionTupel(UpdateBlackBox.ACTION.ACTION_CHANGE, element.generation + 1);
            default:
               throw this.throwDeveloperException_getLastAction(element);
         }
      }
   }

   private void validateGetLastActionOffset(int newUpdateID, GrowingOffsetPermutation.InverseElement element) {
      if (newUpdateID != element.generation) {
         throw new IllegalArgumentException(
            ""
               + StaticHelper.d("5/CMuHWR9hhszw2zVzIFAIpEIrzr2fZpIVtxzY4g8CnmKhRFH9rJIQ==")
               + ""
               + newUpdateID
               + ""
               + StaticHelper.d("NxOTkaQfnIG0ohjss6tPQTmlK7En68i1uGrJwQ==")
               + ""
               + element.generation
         );
      }
   }

   private RuntimeException throwDeveloperException_getLastAction(GrowingOffsetPermutation.InverseElement element) {
      return new RuntimeException(
         this.getNodeInfo()
            + ""
            + StaticHelper.d("aradIHKUWd9tn0KE6rtwXWkAvyPcY4GmszwdxI15NoC/3MjMkNXHWb3sznfA9lWhR9T+PRA=")
            + ""
            + element.offsetArrayID
            + ""
            + StaticHelper.d("3gJ0kMQ1r0Pkq5fRhA==")
            + ""
            + this.getClass().getSimpleName()
            + ""
            + StaticHelper.d(
               "rQu/IyNlwyLiUEuH7MokwtF9zkj5iDFxNof3jyOlZkg3UZT9s9p4pI+0UT6DkKOOr4Xx82zrEWsGJ3Wvt02bA+YdO5PTVKJ00c2Y/YHIY6DQr9FoTJebDpDM4ZpXZo4tTiomaMoMJJqPY1dsl0lkLXdhFSSRV92SHIpPA5qpNXO4+4HnknSk8a6m30ubbGi9sZge+sQArb1wr/gw9G+5+ciesnhMdYjWSxyiEj2izDlemWG2pAlae2V/AWc0wrdGQwlvxOrWG8eC2WcPP0krnQ9xSn9+5NC82Vb2SGTa+GDSoBqFprbGs552WmCnGC5ZlZaKzpyQZQA1S6xAB6fSPxlD46r4JwtwNgxAEMhxZJIlb7a/1agmzwPepvBQaSBTnQ80"
            )
            + ""
            + this.changedPerm_offsets_2d.length
      );
   }

   private void validateGetLastAction(long id, int updateIDtoStart, int newUpdateID) {
      if (updateIDtoStart > this.lastUpdateID) {
         throw new IllegalArgumentException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("amuDQkbxaXnlqvvWu8A61nsUpLlcgVouA1/KEL837tc=")
               + ""
               + updateIDtoStart
               + ""
               + StaticHelper.d("oB8Rwzcrlv2FyKcIaNSGvn4Ap0SBun8Uzyw7g1eQUpcxm7j7MmmF+Gpyk1WWEBqwgdO3wZ/YVkL8a87zzAeSMq/iLWDI2JWMdb+E")
               + ""
               + this.lastUpdateID
         );
      } else if (newUpdateID > this.lastUpdateID) {
         throw new IllegalArgumentException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("Qckmq3flRDnA5MqRCzq1uAz5k7l4zH8wfA==")
               + ""
               + id
               + ""
               + StaticHelper.d("9K1VmHFq0YgVWZY+Pjd6UqHX0hFTTyen1TIXyjCd8zTNaOvu2Nhfm5BlwYuK3aIJL/KCNKKZKqlPdrH9qxAZO597TtM=")
               + ""
               + this.getMaxID(this.lastUpdateID)
         );
      } else if (newUpdateID > updateIDtoStart) {
         throw new IllegalArgumentException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("EDXFwT5BWeAAxYe6TBbBlGm+4BXRJMd8sg==")
               + ""
               + id
               + ""
               + StaticHelper.d("xYOHuujbCY/lAA/y4VzkG1mH0+xqkt7wLmjV2S1vnpWeBAJhlBFDiAyddmtTpBEbvw==")
               + ""
               + updateIDtoStart
               + ""
               + StaticHelper.d("YWDe1GHgnPEhnO6vAF1OTKWrCBPZED2dRP4DN0ZHSYdv7xrvUiPFvHHlzrCsNhuV+MXKSwM4ViYKiWi8fLYdoEg=")
               + ""
               + id
               + ""
               + StaticHelper.d("D9TPgszjsOVXpaI=")
               + ""
               + newUpdateID
         );
      }
   }

   public boolean isNew(long id, int updateID) {
      return this.isAction(id, updateID) == UpdateBlackBox.ACTION.ACTION_NEW;
   }

   public boolean isChanged(long id, int updateID) {
      return this.isAction(id, updateID) == UpdateBlackBox.ACTION.ACTION_CHANGE;
   }

   public boolean isDeleted(long id, int updateID) {
      return this.isAction(id, updateID) == UpdateBlackBox.ACTION.ACTION_DELETE;
   }

   public boolean isAlreadyDeleted(long id, int updateID) {
      assert id >= 0L : "" + StaticHelper.d("U9osxOcslJocPE7jyH1icu0VWNw=") + "" + id;

      this.validateUpdateID(updateID);
      return this.getDeletedPerm().isInAnyGenerationOffset(id, updateID);
   }

   @Deprecated
   private boolean isDeletedInUpdateID(long id, int updateID) {
      this.validateUpdateID(updateID);
      return this.getNewIDsCountInUpdate(updateID) == this.getRowsInUpdate(updateID) ? false : this.getDeletedPerm().isInGenerationOffset(id, updateID - 1);
   }

   @Deprecated
   private boolean isChangedInUpdateID(long id, int updateID) {
      this.validateUpdateID(updateID);
      if (updateID != 0 && this.getNewIDsCountInUpdate(updateID) != this.getRowsInUpdate(updateID)) {
         long toCheck = this.getDeletedPerm().getInversePermutationInGeneration(id, updateID - 1);
         long offset = this.getDeletedPerm_offsets()[updateID - 1];
         long last = this.getChangedIDsCountInUpdate(updateID) + offset;
         return toCheck >= offset && toCheck < last;
      } else {
         return false;
      }
   }

   public long getUpdateIDofLastFieldChange(long id, int updateID, int fieldID) {
      UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID);
      return this.getUpdateIDofLastFieldChange(at.action, id, at.updateID, this.table.getField(fieldID));
   }

   public int getUpdateIDofLastFieldChange(long id, int updateID, Field f) {
      UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID);
      return this.getUpdateIDofLastFieldChange(at.action, id, at.updateID, f);
   }

   public int getUpdateIDofLastFieldChange(UpdateBlackBox.ACTION action, long id, int updateID, int fieldID) {
      return this.getUpdateIDofLastFieldChange(action, id, updateID, this.table.getField(fieldID));
   }

   public int getUpdateIDofLastFieldChange(UpdateBlackBox.ACTION action, long id, int updateID, Field f) {
      assert id >= 0L : "" + StaticHelper.d("kT0jJYNHhN3WWDzCdwye8qg9Lu0=") + "" + id;

      this.validateUpdateID(updateID);
      if (updateID == 0) {
         return 0;
      } else {
         switch (action) {
            case ACTION_NEW:
               return updateID;
            case ACTION_DELETE:
               UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID - 1);
               return this.getUpdateIDofLastFieldChange(at.action, id, at.updateID, f);
            case ACTION_CHANGE:
               double updatePercentage = f.getUpdatePercentage();
               if (updatePercentage == 100.0) {
                  return updateID;
               } else if (updatePercentage == 0.0) {
                  return this.getNewInWhichUpdateID(id);
               } else {
                  if (updatePercentage <= this.getFieldRng(id, updateID, f.getFieldID()).nextDouble() * 100.0) {
                     return updateID;
                  }

                  UpdateBlackBox.ActionTupel at2 = this.getLastAction(id, updateID - 1);
                  return this.getUpdateIDofLastFieldChange(at2.action, id, at2.updateID, f);
               }
            default:
               this.throw_getFieldUpdateID_UnexcpectedActionException(action, id, updateID, action, updateID);
               return -1;
         }
      }
   }

   public int[] getFieldUpdateIDs(UpdateBlackBox.ACTION action, long id, int updateID) {
      this.validateUpdateID(updateID);
      int fieldCount = this.fieldCount;
      int[] fieldUpdateIDs = new int[fieldCount];
      UpdateBlackBox.ACTION currentAction;
      int currentUpdateID;
      if (action == UpdateBlackBox.ACTION.ACTION_DELETE) {
         UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID - 1);
         currentAction = at.action;
         currentUpdateID = at.updateID;
      } else {
         currentAction = action;
         currentUpdateID = updateID;
      }

      switch (currentAction) {
         case ACTION_NEW:
            for (int i = 0; i < fieldCount; i++) {
               fieldUpdateIDs[i] = currentUpdateID;
            }

            return fieldUpdateIDs;
         default:
            this.throw_getFieldUpdateID_UnexcpectedActionException(action, id, updateID, currentAction, currentUpdateID);
         case ACTION_CHANGE:
            double[] fieldUpdatePercentagesCache = this.fieldUpdatePercentagesCache;
            boolean[] finishedFields = new boolean[fieldCount];
            int remainingFieldsOffset = 0;
            int fieldID = 0;

            for (; fieldID < fieldCount; fieldID++) {
               double fieldUpdatePercentage = fieldUpdatePercentagesCache[fieldID];
               if (fieldUpdatePercentage == 100.0) {
                  fieldUpdateIDs[fieldID] = currentUpdateID;
                  finishedFields[fieldID] = true;
                  remainingFieldsOffset++;
               } else if (fieldUpdatePercentage == 0.0) {
                  fieldUpdateIDs[fieldID] = this.getNewInWhichUpdateID(id);
                  finishedFields[fieldID] = true;
                  remainingFieldsOffset++;
               } else if (fieldUpdatePercentage <= this.getFieldRng(id, currentUpdateID, fieldID).nextDouble() * 100.0) {
                  fieldUpdateIDs[fieldID] = currentUpdateID;
                  finishedFields[fieldID] = true;
                  remainingFieldsOffset++;
               }
            }

            while (remainingFieldsOffset < fieldCount) {
               UpdateBlackBox.ActionTupel at = this.getLastAction(id, currentUpdateID - 1);
               currentAction = at.action;
               currentUpdateID = at.updateID;
               switch (currentAction) {
                  case ACTION_NEW:
                     fieldID = 0;

                     for (; fieldID < fieldCount; fieldID++) {
                        if (!finishedFields[fieldID]) {
                           fieldUpdateIDs[fieldID] = currentUpdateID;
                        }
                     }

                     remainingFieldsOffset = fieldCount;
                  case ACTION_DELETE:
                     break;
                  case ACTION_CHANGE:
                     for (int fieldIDx = 0; fieldIDx < fieldCount; fieldIDx++) {
                        if (!finishedFields[fieldIDx]
                           && fieldUpdatePercentagesCache[fieldIDx] <= this.getFieldRng(id, currentUpdateID, fieldIDx).nextDouble() * 100.0) {
                           fieldUpdateIDs[fieldIDx] = currentUpdateID;
                           finishedFields[fieldIDx] = true;
                           remainingFieldsOffset++;
                        }
                     }
                     break;
                  default:
                     this.throwDeveloperException_getFieldUpdateIDs(id, updateID, currentAction, currentUpdateID, remainingFieldsOffset);
               }
            }

            return fieldUpdateIDs;
      }
   }

   private void throwDeveloperException_getFieldUpdateIDs(
      long id, int updateID, UpdateBlackBox.ACTION currentAction, int currentUpdateID, int remainingFieldsOffset
   ) {
      throw new RuntimeException(
         this.getNodeInfo()
            + ""
            + StaticHelper.d("W5JPC6EgXxzSVh1Tqw0VAmcUNTI1bmdpkmvL+dBwMzkOe2BjWuHWtNP9")
            + ""
            + currentAction.name()
            + ""
            + StaticHelper.d("AKoOOdEG/tApBrbYA6SrPAJs/dBqVGwdxLe914yhhaVAiw==")
            + ""
            + id
            + ""
            + StaticHelper.d("oWEdAq5wY8VxDZMCcEhGXcrg6K6xQLzv7Ppg")
            + ""
            + updateID
            + ""
            + StaticHelper.d("Q4tZW4IKopTzZgm7o/b/3Nr8wO/m2LByebo=")
            + ""
            + currentUpdateID
            + ""
            + StaticHelper.d("T5RsUU6feAy8F6gbLQ0p+e7qkbcmkWd0neQXw7lXag==")
            + ""
            + remainingFieldsOffset
      );
   }

   public void throw_getFieldUpdateID_UnexcpectedActionException(
      UpdateBlackBox.ACTION action, long id, int updateID, UpdateBlackBox.ACTION currentAction, int currentUpdateID
   ) {
      UpdateBlackBox.ActionTupel debugAT = this.getLastAction(id, this.getLastUpdateID());
      throw new RuntimeException(
         this.getNodeInfo()
            + ""
            + StaticHelper.d("vcVRVrYS14FjCCV39qqPyo8krTXGHIyUOn2772Q=")
            + ""
            + id
            + ""
            + StaticHelper.d("Y5V8lTi5PYUoMQHc0Nm9VNClSIXQAHc=")
            + ""
            + UpdateBlackBox.ACTION.ACTION_NEW.name()
            + ""
            + StaticHelper.d("cMrsd7lEzUo9qce4HiRi")
            + ""
            + UpdateBlackBox.ACTION.ACTION_CHANGE.name()
            + ""
            + StaticHelper.d("NevqpjUcVNj5aySNv3lU+SmROlvRPyym8Xb0FUMAaE1MRAt9iaXiyHpJzGxuaSt9Yru4LJTSjNMR9IclGe8sj4LODHDP7pD0aCIIl/IkQNdIIOYEIZlVNHj6GA==")
            + ""
            + currentAction
            + ""
            + StaticHelper.d("S+F3En4AQ2YWpud3d1Kc36c6WPbZNCIN8Q==")
            + ""
            + currentUpdateID
            + ""
            + StaticHelper.d("nMLqm+dcC4KYT9udufk35ONlWwORQ21C9AXxQOXAhaqaVg==")
            + ""
            + action
            + ""
            + StaticHelper.d("zJu1swJ6ioqQcgfLHH4cG5c9")
            + ""
            + updateID
            + ""
            + StaticHelper.d("t+c+Vda2KgzgJl//KM2QBeQExdPQEfuQqv5wXyDqI4WrFShFMNwxElofmnYNHUI=")
            + ""
            + this.getNewInWhichUpdateID(id)
            + ""
            + StaticHelper.d("QDt3hkzhINxf")
            + ""
            + ""
            + StaticHelper.d("YFwNPjfdQW1yY0VRbCi9z7tOY5GRznxCGUq8h8KYS93NmQ==")
            + ""
            + debugAT
            + ""
            + StaticHelper.d("PAVo9GTb0JtI")
            + ""
            + this.toString()
      );
   }

   public Update getUpdate(long id, int updateID) {
      this.validateUpdateID(updateID);
      UpdateBlackBox.ActionTupel at = this.getLastAction(id, updateID);
      switch (at.action) {
         case IN_FUTURE:
         case NOT_AFFECTED:
            this.throwDeveloperException_getUpdate(id, updateID, at);
         default:
            return this.getUpdate(at.action, id, at.updateID);
      }
   }

   private void throwDeveloperException_getUpdate(long id, int updateID, UpdateBlackBox.ActionTupel at) {
      throw new RuntimeException(
         this.getNodeInfo()
            + ""
            + StaticHelper.d("MaOWyPScq/kM4A/MtvcrfMN1fIozHJUrmu1LmA0Ywww=")
            + ""
            + at.action
            + ""
            + StaticHelper.d("44A/EPO0KXbxlTs7wAS8y+DkKqP4tw==")
            + ""
            + updateID
            + ""
            + StaticHelper.d("uL+JZ5Nem4rjLVF4lsD19Cg=")
            + ""
            + id
            + ""
            + StaticHelper.d("m49EbnIj8FWghwF75VYvg9YfhA==")
            + ""
            + updateID
      );
   }

   private Update getUpdate(UpdateBlackBox.ACTION action, long id, int updateID) {
      return this.getNewUpdateObject(
         id, action, updateID, -2147483648L, this.getRowsInUpdate(updateID), updateID > 0 ? this.getMaxRowID(updateID - 1) : -1L, this.tableID
      );
   }

   public final CDCUpdateProducer getUpdates(int updateID, BlockingQueue<WorkUnit> updatesQueue, int workUnitSize, int workerCount) {
      this.validateUpdateID(updateID);
      return this.newCDCUpdateProducerInstance(updateID, updatesQueue, workUnitSize, workerCount);
   }

   public CDCUpdateProducer newCDCUpdateProducerInstance(int updateID, BlockingQueue<WorkUnit> updatesQueue, int workUnitSize, int workerCount) {
      return new CDCUpdateProducer(this, updateID, updatesQueue, workUnitSize, workerCount);
   }

   public long getRandomExistingID(AbstractPDGFRandom rng, Distribution dist, int updateID) {
      this.validateUpdateID(updateID);
      if (updateID == 0) {
         long rand;
         if (dist != null) {
            rand = dist.getLongSample(0L, this.getRowsInUpdate(0), rng);
         } else {
            rand = (long)(rng.nextDouble() * this.getRowsInUpdate(0));
         }

         return rand;
      } else {
         long existingCount = this.getExistingIDsCount(updateID);
         long rand;
         if (dist != null) {
            rand = dist.getLongSample(0L, existingCount, rng);
         } else {
            rand = (long)(rng.nextDouble() * existingCount);
         }

         return this.getExistingID_unchecked(rand, updateID);
      }
   }

   public long getExistingID(long index, int updateID) {
      if (index > this.getExistingIDsCount(updateID)) {
         this.throwGetExistingIdExcpetion(index, updateID);
      }

      return this.getExistingID_unchecked(index, updateID);
   }

   private void throwGetExistingIdExcpetion(long index, int updateID) {
      throw new IllegalArgumentException(
         ""
            + StaticHelper.d("PUhV43w6Kgnab1RO4Pl5Sm5yASX3h7k=")
            + ""
            + index
            + ""
            + StaticHelper.d("p0teGQRHdVc7APaKL9Nk1G2wI6EJ0ZwU+xvm6+/Kaqr62rR158tAYOxKRdZBsM2aZbD00/Phpw==")
            + ""
            + this.getExistingIDsCount(updateID)
            + ""
            + StaticHelper.d("0NTglWaEJMKR")
            + ""
      );
   }

   private long getExistingID_unchecked(long index, int updateID) {
      return this.getDeletedPerm().getPermutation(index, updateID);
   }

   public long getExistingIDsCount(int updateID) {
      this.validateUpdateID_strict(updateID);
      return this.getDeletedPerm().getPermutationSize(updateID);
   }

   public long[] getIDsPerRow(int updateID) {
      this.validateUpdateID(updateID);
      long rowsInUpdate = this.getRowsInUpdate(updateID);
      long[] result = new long[(int)rowsInUpdate];
      long newIDsThisUpdate = this.getNewIDsCountInUpdate(updateID);
      long changeIDsThisUpdate = this.getChangedIDsCountInUpdate(updateID);
      BijectivePermutation perm = this.getUpdateLinesPermutation(updateID);
      long newOffset = newIDsThisUpdate;
      long changedOffset = newIDsThisUpdate + changeIDsThisUpdate;
      long newPos = 0L;

      for (long currentRow = 0L; currentRow < rowsInUpdate; currentRow++) {
         long permVal = perm.getPermutation(currentRow);
         if (permVal < newOffset) {
            result[(int)currentRow] = this.getNewID(updateID, newPos++);
         } else if (permVal >= newOffset && permVal < changedOffset) {
            result[(int)currentRow] = this.getChangedID(updateID, permVal - newOffset);
         } else {
            result[(int)currentRow] = this.getDeletedID(updateID, permVal - changedOffset);
         }
      }

      return result;
   }

   public Table getTable() {
      return this.table;
   }

   public int getTableID() {
      return this.tableID;
   }

   public BijectivePermutation getUpdateLinesPermutation(int updateID) {
      this.validateUpdateID(updateID);
      return this.updateLinesPermutation[updateID];
   }

   public Update getNewUpdateObject(
      UpdateBlackBox.ACTION action, int updateID, long inUpdateRowID, long rowsInUpdate, long rowsTillLastUpdate, int tableID, long idx
   ) {
      return new Update(action, updateID, inUpdateRowID, rowsInUpdate, rowsTillLastUpdate, tableID, this, idx);
   }

   public Update getNewUpdateObject(
      long id, UpdateBlackBox.ACTION action, int updateID, long inUpdateRowID, long rowsInUpdate, long rowsTillLastUpdate, int tableID
   ) {
      if (Constants.VALIDATE_MODE) {
         this.validateNewUpdateObject(id, action, updateID);
      }

      return new Update(id, action, updateID, inUpdateRowID, rowsInUpdate, rowsTillLastUpdate, tableID, this);
   }

   private void validateNewUpdateObject(long id, UpdateBlackBox.ACTION action, int updateID) {
      if (action == UpdateBlackBox.ACTION.ACTION_NEW && updateID != this.getNewInWhichUpdateID(id)) {
         throw new IllegalArgumentException(
            ""
               + StaticHelper.d("7ckX5yz7Lp5SUSFVJ+y04GkRa3g3Idec/LI+CsT7DhZ9gplhGxXJ/qQ0CbZas88VTGz2AEH6pveCv1L/PHPnpKIdqisqdw==")
               + ""
               + ""
               + StaticHelper.d("WrgZCFmg0PttdY2nfN2qEowm6GU=")
               + ""
               + id
               + ""
               + StaticHelper.d("iAfZtjHjlmzBDBytjy+gmp/qnkCE2LKoiIwvCwQkc76oX9Uhdkkr")
               + ""
               + updateID
               + ""
               + StaticHelper.d("mVq67hzpCjQ2clsPwY6ghgmbRvRa4XBGIu2HmxckeF1tc810sw1uMSRS4b4WVQ==")
               + ""
               + id
               + ""
               + StaticHelper.d("iYViB9gNLq+3dhfLy2AQCOIBOA==")
               + ""
               + this.getNewInWhichUpdateID(id)
               + ""
               + StaticHelper.d("Qi+DWRPgTJg7VvsMU9bCIzfJruCGKW/e1Db2JRnMrmmh")
               + ""
               + updateID
               + ""
               + StaticHelper.d("4Q8UIqKqhjAXDvE/")
               + ""
               + this.getNewInWhichUpdateID(id)
               + ""
               + StaticHelper.d("A7H3HKIXdLN8SU5tZ3oGT+fkhKCKPcV/lG5Mndvd2LXHssW2hrlwx8Rjnozx6oOJ/ZsZSG6zCeNn")
               + ""
               + this.getNewIDsCountInUpdate(updateID)
               + ""
               + StaticHelper.d("Slc4+u2pB8RtaZnEiIBypeXN")
               + ""
               + (updateID - 1)
               + ""
               + StaticHelper.d("Lq3KQi6Wx6gx")
               + ""
               + this.getMaxID(updateID - 1)
               + ""
               + StaticHelper.d("RvErnKLssbiXMePw6LbyXbcN")
               + ""
               + updateID
               + ""
               + StaticHelper.d("cLTm3QBQb7DS")
               + ""
               + this.getMaxID(updateID)
               + ""
               + StaticHelper.d("IlsG/D0t0T2DaUXmlNyGCoIq")
               + ""
               + (updateID + 1)
               + ""
               + StaticHelper.d("jQYP4+vod+PX")
               + ""
               + this.getMaxID(updateID + 1)
               + ""
               + StaticHelper.d("Y3odTkwvgXe5")
               + ""
               + this.toString()
         );
      } else {
         UpdateBlackBox.ACTION verify = this.isAction(id, updateID);
         if (action != verify) {
            log.warn(
               ""
                  + StaticHelper.d("hyOZAiic/4U3g7aKNXNkbgpd2W5TkdDL/sIgZ4hWELQzc/3bl2cK/hdSW1htu5/kpUHQdAim/PRCeKQTTBQ=")
                  + ""
                  + verify
                  + ""
                  + StaticHelper.d("x1sVCoCMHWKK")
                  + ""
                  + this
            );
         }

         switch (action) {
            case ACTION_NEW:
               if (!this.isNew(id, updateID)) {
                  throw new IllegalArgumentException(
                     ""
                        + StaticHelper.d("/dbCDBkjAfoXhweJATA9oVrN6hcY/K3LHQw5j3Xkl/sa7m2O0yhUfGgj319Y64QRwFh2zJ0fMcWl2g==")
                        + ""
                        + id
                        + ""
                        + StaticHelper.d("UVJgzAbugsPqimAbDq1MbUKuCeLIXWE6NzKMJQ==")
                        + ""
                        + verify
                        + ""
                        + StaticHelper.d("Z7x0r90HYQE00FMaY55lBGfYbeR9mmA=")
                        + ""
                        + this.getNewInWhichUpdateID(id)
                        + ""
                        + StaticHelper.d("EE22xYyDqIIb")
                        + ""
                        + this
                  );
               }
               break;
            case ACTION_DELETE:
               if (!this.isDeleted(id, updateID)) {
                  throw new IllegalArgumentException(
                     ""
                        + StaticHelper.d("6YGh46drReiGDH544jSc3Ea1BW3bhTDckw/cCCQEAeShBa+kxQjufHj7KOArknL4/BbzG2GWg+7LLw==")
                        + ""
                        + id
                        + ""
                        + StaticHelper.d("ktT+MPfLer8/Ig2sxerjI8VcZ2A8vO9IlS6AI1r/dCk=")
                        + ""
                        + verify
                        + ""
                        + StaticHelper.d("/g9wQqNeYpYXq+P6Uo5/KOEdeV5v")
                        + ""
                        + this.getLastAction(id, this.getLastUpdateID())
                        + ""
                        + StaticHelper.d("opttqZWNvGBU")
                        + ""
                        + this
                  );
               }
               break;
            case ACTION_CHANGE:
               if (!this.isChanged(id, updateID)) {
                  throw new IllegalArgumentException(
                     ""
                        + StaticHelper.d("fT04bvFZ+XWu294OsytGrz3URrSLU/ThI3SasmAqlV/97rTUl+nbJZHY9ATZ5ri4cxXN0PBRQeNDEg==")
                        + ""
                        + id
                        + ""
                        + StaticHelper.d("Ejtd8ftVR+J0YLDePX0ZzY/1pVy3VpSRMZ/asnW6oHo=")
                        + ""
                        + verify
                        + ""
                        + StaticHelper.d("tdIoxue2Yj8Y")
                        + ""
                        + this
                  );
               }
               break;
            default:
               throw new IllegalArgumentException("" + StaticHelper.d("b3PoTw3a+wzTHJnPYODcvYtAElnjtIGIkItE/i/wL6lG2k5UiqmURRnJ6pUfMU/h8qQRuA==") + "" + action);
         }
      }
   }

   private AbstractPDGFRandom getFieldRng(long id, int updateID, int fieldID) {
      long seed;
      if (this.seedingStrat == null) {
         seed = SeedingStrategy.getGenericSeed(this.tableID, updateID, id, fieldID);
      } else {
         seed = 4L + this.seedingStrat.getRowSeed(updateID, id, fieldID);
      }

      this.fieldRNG.setSeed(seed);
      return this.fieldRNG;
   }

   private AbstractPDGFRandom getUpdateRng(int updateID) {
      this.updateRNG.setSeed(2L + PdgfDefaultRandom.hash(updateID + this.tableSeed));
      return this.updateRNG;
   }

   private static final void swap(int x, int y, int[] array) {
      int tmp = array[x];
      array[x] = array[y];
      array[y] = tmp;
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (!this.isInitialized()) {
         this.initialize(this.getParent());
         this.setInitialized();
      }
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
      if (!this.isInitialized() && this.initialize(this.getParent())) {
         this.setInitialized();
      }
   }

   @Override
   protected void initStage0_configParsers_() throws ConfigurationException {
   }

   @Override
   public String toString() {
      return this.getClass().getName()
         + ""
         + StaticHelper.d("gq4t1B1QkHWWKqLNL6WhdhM=")
         + ""
         + (
            this.table == null
               ? "" + StaticHelper.d("h9LJaAduF0cT8GjiwhI=") + ""
               : this.table.getName()
                  + ""
                  + StaticHelper.d("kOQ2cMfgwuB5YcK91kHyDs7ZXG++xCcnuHA=")
                  + ""
                  + this.getRowsInUpdate(0)
                  + ""
                  + StaticHelper.d("zGCiFpuCtf6gOZ9cMfeh5Uw2js9Os838aQ==")
                  + ""
                  + this.table.getUpdateFirstID()
                  + ""
                  + StaticHelper.d("+E3AmwygYEIzHA==")
                  + ""
                  + this.getLastUpdateID()
                  + ""
                  + StaticHelper.d("Z0vCGNrFUi8VDs9oL6jSmQoL6RFreSHwuMtxHDp3iuHfCIHONw==")
                  + ""
                  + this.minNewRowsPerUpdate
                  + ""
                  + StaticHelper.d("sUlxgiBE8P4ojyw7rzK5")
                  + ""
                  + this.table.getNewPercentage()
                  + ""
                  + StaticHelper.d("jK5mJPogD7K+ol6R7DjJFQ==")
                  + ""
                  + this.newIdsPerUpdate
                  + ""
                  + StaticHelper.d("f5yGOTiQnU22N4iagSp3xGWbwQ==")
                  + ""
                  + this.table.getChangedPercentage()
                  + ""
                  + StaticHelper.d("lUwj/YVIyGrxW/B8mgXaiQ==")
                  + ""
                  + this.changedIdsPerUpdate
                  + ""
                  + StaticHelper.d("igkz4CLIiTgZhnf4PqCvtWH2SA==")
                  + ""
                  + this.table.getDeletePercentage()
                  + ""
                  + StaticHelper.d("XY+CxFmhNtR38F3WPhDB2g==")
                  + ""
                  + this.deletedIdsPerUpdate
         )
         + ""
         + StaticHelper.d("hTsz/VGRxckTsQ==")
         + "";
   }

   public GrowingOffsetPermutation getDeletedPerm() {
      return this.deletedPerm;
   }

   public long[] getDeletedPerm_offsets() {
      return this.deletedPerm_offsets;
   }

   public void setRowIDProvider(UpdateBlackBox.RowIDProvider instance) {
      log.info(
         ""
            + StaticHelper.d("n8sDhYcmRq5nO9aivJ47PHbtKV+45cbwM1++bQhfQuDlmg==")
            + ""
            + instance.getClass().getName()
            + ""
            + StaticHelper.d("TfG4cGr+Ti67lRYZNlk=")
            + ""
            + Integer.toHexString(System.identityHashCode(this))
            + ""
            + StaticHelper.d("0Tn7ZHscxWm6")
            + ""
            + this
      );
      this.rowIdProvider = instance;
   }

   public static enum ACTION {
      ACTION_NEW,
      ACTION_CHANGE,
      ACTION_DELETE,
      NOT_AFFECTED,
      IN_FUTURE;
   }

   public class ActionTupel {
      private UpdateBlackBox.ACTION action;
      private int updateID;

      public ActionTupel(UpdateBlackBox.ACTION action, int updateID) {
         this.action = action;
         this.updateID = updateID;
      }

      public void setUpdateID(int updateID) {
         this.updateID = updateID;
      }

      public int getUpdateID() {
         return this.updateID;
      }

      public void setAction(UpdateBlackBox.ACTION action) {
         this.action = action;
      }

      public UpdateBlackBox.ACTION getAction() {
         return this.action;
      }

      @Override
      public String toString() {
         return ""
            + StaticHelper.d("W3ztOe5Qvw1Licl1aVoS4VEuHg4=")
            + ""
            + this.updateID
            + ""
            + StaticHelper.d("n7q2AKOld5dEtw==")
            + ""
            + this.action
            + ""
            + StaticHelper.d("weS/UrB79SoG")
            + "";
      }
   }

   public interface RowIDProvider {
      long getRowID(long var1, int var3, UpdateBlackBox.ACTION var4, UpdateBlackBox var5);
   }
}
