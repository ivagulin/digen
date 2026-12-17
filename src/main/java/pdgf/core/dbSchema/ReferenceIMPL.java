package pdgf.core.dbSchema;

import java.text.ParseException;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.core.dataGenerator.scheduler.Partition;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class ReferenceIMPL extends Element<Generator> implements Reference {
   private static final Logger log = Logger.getLogger(ReferenceIMPL.class);
   public static final String NODE_PARSER_referencedField = "" + StaticHelper.d("UZKebyjTooP1SpDWlw==") + "";
   public static final String NODE_PARSER_referencedTable = "" + StaticHelper.d("454bhG1LozB+YEQFzQ==") + "";
   public static final String NODE_PARSER_reference = "" + StaticHelper.d("eojkVErqeSe9giw441IppXI=") + "";
   public static final String NODE_PARSER_generatorByID = "" + StaticHelper.d("Nes/a2brJyz0FffsRaBE8M2nkamW") + "";
   public static final String NODE_PARSER_minID = "" + StaticHelper.d("5kOrL6i2lVqrzeXmMg==") + "";
   public static final String NODE_PARSER_maxID = "" + StaticHelper.d("uldfGy1PvmC6TvBz+g==") + "";
   public static final String NODE_PARSER_minID_desc = NODE_PARSER_minID
      + ""
      + StaticHelper.d("9AI9kPUfbqWwsHSMZE2fHf3JHSE5XFJXh2F9nDw8EpIHkRURIk5NyVENaz9SOndvovvHQtNJYFJKpBDOCtwi5e3t")
      + ""
      + NODE_PARSER_minID
      + ""
      + StaticHelper.d("FGWCB50Ouf7F1g==")
      + ""
      + NODE_PARSER_maxID
      + ""
      + StaticHelper.d("lduZo375A5ZrTwous/alf8zLXbWFSeAENQH+tlEhW4iSbAun7W4nytQ=")
      + "";
   public static final String NODE_PARSER_maxID_desc = NODE_PARSER_maxID
      + ""
      + StaticHelper.d("RFxQYp327HMpnkmadZ4LZRcunPpO4QD58wrOkbLHO3mCul5vKK0MsvFXf/e/uX9YUNcd/di0Cl3hx2GoLxN4GHdh")
      + ""
      + NODE_PARSER_minID
      + ""
      + StaticHelper.d("2xx387GvNLp1jQ==")
      + ""
      + NODE_PARSER_maxID
      + ""
      + StaticHelper.d("uBi1aFnvF4OmnIj05QAbCNyAZrsXFmFVXfzRVRqphakHGyt7wt8YdII=")
      + "";
   private static final String ATTR_PARSER_minIDFromSchedulerPrepartitioner = ""
      + StaticHelper.d("serUekBRDaL5qmTSslSzg+OukGPz2avZUTfZpBcA3mb39wdmP1ZAZw==")
      + "";
   private static final String ATTR_PARSER_minIDFromSchedulerPrepartitioner_desc = ""
      + StaticHelper.d("pnpHOESXp+YCD3TTNzmDmjs9/20sqdCPEfE/a8GV4eMf9YZddPF3N3ZIk8I5GsEJDIktvfJHnGHdSC7o76zxNgzjEqYXTfRRXYdmr5XYuFaGEg==")
      + ""
      + NODE_PARSER_minID
      + ""
      + StaticHelper.d("BvcQ7zE52zqe")
      + "";
   private static final String ATTR_PARSER_maxIDFromSchedulerPrepartitioner = ""
      + StaticHelper.d("KUml2BLp02IClYnMlA6VZx1fy6D1liO2nn3AJCJYY9NerNlW1i6DbA==")
      + "";
   private static final String ATTR_PARSER_maxIDFromSchedulerPrepartitioner_desc = ""
      + StaticHelper.d("axYa1HLBA26+YDSPHHZ1hjhzQOjE0lGw0lMqU61l9deEhyKNZGhYLSUkOtclxW/Fxfcw6/ilTrRFOzHAYTOHXZYjJCUpCOgr351O5863oD4A")
      + ""
      + NODE_PARSER_maxID
      + ""
      + StaticHelper.d("m13kNBIHh/9f")
      + "";
   private boolean minIDFromPrepartitioner = false;
   private boolean maxIDFromPrepartitioner = false;
   private String minIDString = null;
   private String maxIDString = null;
   private long minID = 0L;
   private long maxID = -2147483648L;
   private String generatorID;
   private int refTableID;
   private Table refTable;
   private String refTableName = null;
   private Field refField;
   private Generator refFieldGenerator;
   private String refFieldName;
   private FieldValueDTO refFieldLocalDTO;
   private UpdateBlackBox refTableUpdateBlackBox;
   private boolean refTableIsIncrementalUpdate;
   private boolean isIntraTupelReference;
   private GenerationContext internalCachedGC = new GenerationContext();
   private int refFieldID;
   private Generator generatorByID;
   private Object parentHasDistribution;
   private Distribution parentDistribution;
   private Generator parent;
   static final AtomicLong reuseUpdateObjcounter = new AtomicLong();

   public ReferenceIMPL() throws XmlException, ConfigurationException {
      this(null);
   }

   public ReferenceIMPL(Generator parent) throws XmlException, ConfigurationException {
      this(parent, NODE_PARSER_reference);
   }

   public ReferenceIMPL(Generator parent, String nodeTagName) throws XmlException, ConfigurationException {
      super(nodeTagName, "" + StaticHelper.d("C0WYUSXa6ugeAlYJSJcMqOMuUqthP2A5fBT0rG0hpN8nKrHkR6iouGMdLhO/Jp/BFQI/qGFEMO0KFD4H6Z7WjlicJg==") + "", parent);
      this.setName("" + StaticHelper.d("ct2wXicQmaOd2o23tofA4+s=") + "");
   }

   @Override
   protected void initStage3_Referenzes() throws XmlException, ConfigurationException {
      Project p = this.getProject();
      if (this.refTableName == null) {
         Element e = this;

         while (!(e instanceof Table) && e != null) {
            e = e.getParent();
         }

         if (e == null) {
            this.error("" + StaticHelper.d("LkBeufvSZm87pmt1/K8xcAPKwfRUygNsMECWeHyO") + "");
         }

         this.refTable = (Table)e;
      } else {
         this.refTable = p.getTable(this.refTableName);
      }

      if (this.refTable == null) {
         throw new XmlException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("JmNgt4La6oBNs5dWYhQSuEy/0JcED1auir72YSaEAgllel7eykcH6jlgUZnr")
               + ""
               + ""
               + StaticHelper.d("+/3AzY+FdL7F2hF/HNgSsPFXlNMl79GMe2LNgGun93k=")
               + ""
               + this.refTableName
               + ""
               + StaticHelper.d("6hwtEQsimfSnrDtPZUPqCJfupV5Wuu2l5w==")
               + ""
         );
      } else {
         this.refField = this.refTable.getField(this.refFieldName);
         if (this.refField == null) {
            throw new XmlException(
               this.getNodeInfo()
                  + ""
                  + StaticHelper.d("jeMhzt26+Ys5NYTWrPuwCJ4MoQlPg52akeY4lR4di/PLq6zViP5oedbaSvCB")
                  + ""
                  + ""
                  + StaticHelper.d("v6Qg4hSvvYKijDyQipeCMOmKqXOvSg4EWFukmUF8nE4=")
                  + ""
                  + this.refFieldName
                  + ""
                  + StaticHelper.d("nbUsiSJlonLbTLo02I/lDY0xQ5tQpMJ3xgml8TPAAblkYT5fOo5NOZJRMV2P24g=")
                  + ""
                  + this.refTableName
                  + ""
                  + StaticHelper.d("h9W/i8akN1aS")
                  + ""
            );
         } else {
            super.initStage3_Referenzes();
         }
      }
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
      this.refTableID = this.refTable.getTableID();
      this.refFieldID = this.refField.getFieldID();
      this.refFieldGenerator = this.refField.getGenerator();
      this.isIntraTupelReference = this.getParent().getParentField().getParent() == this.refTable;
      if (this.isIntraTupelReference || Constants.ENABLE_LAST_VALUE_CACHE_FOR_ALL_REFERENCES) {
         this.refFieldGenerator.enableLastValueCache();
      }

      this.refFieldLocalDTO = this.refField.getNewFieldValueDTO();
      this.refTableIsIncrementalUpdate = this.refTable.isIncrementalUpdate();
      if (this.generatorID != null && !this.generatorID.isEmpty()) {
         Element e = StaticHelper.getElementByID(this.refField, this.generatorID);
         if (e instanceof Generator) {
            this.generatorByID = (Generator)e;
         } else {
            this.error(
               ""
                  + StaticHelper.d("CNkaGGn43oJmaHUbgCyuEUcjFQmTqySxjeB5ybQ+hWU7vr8=")
                  + ""
                  + this.generatorID
                  + ""
                  + StaticHelper.d("z/juotAvgfxjXn59AKCCl7cRJT8=")
                  + ""
                  + this.refField.getNodeInfo()
            );
         }
      } else {
         this.generatorByID = this.refFieldGenerator;
      }

      this.parentHasDistribution = this.getParent().usesDistribution();
      this.parentDistribution = this.getParent().getDistribution();
      this.parent = this.getParent();
      if (this.getProject().isClone()) {
         ReferenceIMPL source = (ReferenceIMPL)this.getCloneSource();
         this.minID = source.minID;
         this.maxID = source.maxID;
      } else {
         if (this.minIDFromPrepartitioner) {
            Partition prePartition = this.refTable.getScheduler().getPartitioner().getPrePartition(this.getProject(), this.refTable);
            this.minID = prePartition.rowStart;
            if (log.isDebugEnabled()) {
               log.debug(
                  ""
                     + StaticHelper.d("nRcMXDueOYTduR4JiYRSdoReayVh5dR1GU4LLHjUnjQEIzmRLp+nIpY+OCAzAA==")
                     + ""
                     + this.minID
                     + ""
                     + StaticHelper.d("rrLrgOb8fB+z8WEuNax0T1CYKIE=")
                     + ""
                     + this.refTable.getSize()
                     + ""
                     + StaticHelper.d("stLuvUTDsgE=")
                     + ""
                     + this
               );
            }
         }

         if (this.maxIDFromPrepartitioner) {
            Partition prePartition = this.refTable.getScheduler().getPartitioner().getPrePartition(this.getProject(), this.refTable);
            this.maxID = prePartition.rowStop;
            if (log.isDebugEnabled()) {
               log.debug(
                  ""
                     + StaticHelper.d("uSp4QylI0aXH2XK5MnSXSoJ9anNDJ0uAu6/6s0Y4DybaTP0GwtV1Uzmvo2fAAA==")
                     + ""
                     + this.maxID
                     + ""
                     + StaticHelper.d("S25aExn+Dr/lbeGY7nsmK8w/KKA=")
                     + ""
                     + this.refTable.getSize()
                     + ""
                     + StaticHelper.d("xZz24BxcBsU=")
                     + ""
                     + this
               );
            }
         }

         if (this.minIDString != null) {
            try {
               this.minID = LongParser.parseStringToLong(this.minIDString, this);
            } catch (ParseException var4) {
               this.getNodeParser(NODE_PARSER_minID).error(var4);
            }

            if (this.minID < 0L) {
               this.getNodeParser(NODE_PARSER_minID).error("" + StaticHelper.d("I2Y5lcMd1gsQgO/9Zeg69L7PLPoqPaqjzXxATURhUIBS") + "" + this.minID);
            }
         }

         if (this.maxIDString != null) {
            try {
               this.maxID = LongParser.parseStringToLong(this.maxIDString, this);
            } catch (ParseException var3) {
               this.getNodeParser(NODE_PARSER_maxID).error(var3);
            }

            if (this.maxID < 0L) {
               this.getNodeParser(NODE_PARSER_maxID).error("" + StaticHelper.d("/o+oNhs0jWUPmI0iL3XB0/cngnJ32Hjc2/IR7O0BX1kf") + "" + this.minID);
            }
         }

         if (this.maxID < 0L) {
            this.maxID = this.refTable.getSize() - 1L;
         }

         if (this.maxID < this.minID) {
            throw new ConfigurationException(
               NODE_PARSER_maxID
                  + ""
                  + StaticHelper.d("9bYl254ZPjFyCg==")
                  + ""
                  + this.maxID
                  + ""
                  + StaticHelper.d("MeyNkbpfuju/3RpSdL0U")
                  + ""
                  + NODE_PARSER_minID
                  + ""
                  + StaticHelper.d("0bv1W3zPB+pmcQ==")
                  + ""
                  + this.minID
                  + ""
                  + StaticHelper.d("XIXOwrjAVCQ3Lw==")
                  + ""
            );
         }
      }
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.refTableIsIncrementalUpdate) {
         this.refTableUpdateBlackBox = this.refTable.getUpdateBlackBox();
         if (this.refTableUpdateBlackBox == null) {
            this.error(
               ""
                  + StaticHelper.d(
                     "e/WFOFR5brh+EDEJ5aXbgOa4vmSRoP/w1Y0neN5ccJ9Swz7CMbKQvyH2aUZj/pL9GYA4TmEE3fHirW9hhX62XX6QNwlD8CAxJi0TXZCvCh8aJtBfESy4Qbd+bH924i70bdfyeChNv/ME"
                  )
                  + ""
            );
         }
      }
   }

   @Override
   public FieldValueDTO getReferencedValue(long id, int updateID, GenerationContext currentGC) {
      this.getReferencedValue(id, updateID, currentGC, this.refFieldLocalDTO, null);
      return this.refFieldLocalDTO;
   }

   @Override
   public GenerationContext getReferencedValue(long id, int updateID, GenerationContext currentGC, FieldValueDTO currentFieldValue) {
      return this.getReferencedValue(id, updateID, currentGC, currentFieldValue, null);
   }

   @Override
   public GenerationContext getReferencedValue(long id, int updateID, GenerationContext providedGC, FieldValueDTO currentFieldValue, Update providedUpdate) {
      if (updateID < 0) {
         throw new GenerationException("" + StaticHelper.d("ymU+VUh70kVrBrAso7ug1UDoBSWx1CrIqSEk6avh9wpP8QsnNV/qU/QqYS4zjbHjXW7+HVfEzA==") + "" + updateID);
      } else {
         GenerationContext gcToUse;
         int fieldUpdateID;
         if (!this.refTableIsIncrementalUpdate) {
            fieldUpdateID = 0;
            gcToUse = this.internalCachedGC;
            gcToUse.setRowIDinfo(id, id, 0);
         } else if (this.isIntraTupelReference && validateUpdate(providedGC.getUpdate(), id, updateID, this.refTableID)) {
            gcToUse = providedGC;
            Update updateToUse = providedGC.getUpdate();
            fieldUpdateID = updateToUse.getFieldUpdateID(this.refFieldID);
            if (Constants.VALIDATE_MODE) {
               this.verifyChosenIds(id, fieldUpdateID, updateToUse);
            }
         } else if (validateUpdate(providedUpdate, id, updateID, this.refTableID)) {
            gcToUse = this.internalCachedGC;
            gcToUse.setUpdate(providedUpdate);
            fieldUpdateID = providedUpdate.getFieldUpdateID(this.refFieldID);
            if (Constants.VALIDATE_MODE) {
               this.verifyChosenIds(id, fieldUpdateID, providedUpdate);
            }
         } else {
            Update updateToUse = this.refTableUpdateBlackBox.getUpdate(id, updateID);
            gcToUse = this.internalCachedGC;
            gcToUse.setUpdate(updateToUse);
            fieldUpdateID = updateToUse.getFieldUpdateID(this.refFieldID);
            if (Constants.VALIDATE_MODE) {
               this.verifyChosenIds(id, fieldUpdateID, updateToUse);
            }
         }

         this.refFieldGenerator.getNextValue(id, fieldUpdateID, gcToUse, currentFieldValue);
         return gcToUse;
      }
   }

   @Override
   public void getIntraTupelReference(GenerationContext providedGC, FieldValueDTO currentFieldValue) {
      if (Constants.VALIDATE_MODE && !this.isIntraTupelReference) {
         this.notIntraTupleRefError();
      }

      int fieldUpdateID = this.refTableIsIncrementalUpdate ? providedGC.getUpdate().getFieldUpdateID(this.refFieldID) : 0;
      this.refFieldGenerator.getNextValue(providedGC.getID(), fieldUpdateID, providedGC, currentFieldValue);
   }

   public void notIntraTupleRefError() throws IllegalAccessError {
      throw new IllegalAccessError(
         ""
            + StaticHelper.d("stDhAE/iZz3N9w5+Lvtgx/zeoTLjrsAZM+TZPkTxIu/0GZVv5xNTT+JIgAOg8E/eO+1pwp/7bqOhSuxZxgZZ9xMSqZNrsBZ72xUEfuUviXddNvB8Bg+nVEJGGKe7GQ==")
            + ""
      );
   }

   private void verifyChosenIds(long id, int fieldUpdateID, Update updateToUse) {
      int updateID = updateToUse.getUpdateID();
      int lastvalidUpdateID = this.refTableUpdateBlackBox.getLastUpdateID();
      int newInUpdateID = this.refTableUpdateBlackBox.getNewInWhichUpdateID(id);
      long maxID = this.refTableUpdateBlackBox.getMaxID(updateID);
      long maxID_minusOneUpdateID = updateID > 0 ? this.refTableUpdateBlackBox.getMaxID(updateID - 1) : -1L;
      boolean updateIDBoundsCheck = updateID >= 0 && updateID <= lastvalidUpdateID;
      boolean fieldUpdateIDBoundsCheck = fieldUpdateID >= 0 && fieldUpdateID <= updateID;
      boolean fieldUpdateIDBeforeNewCheck = fieldUpdateID >= newInUpdateID && fieldUpdateID <= updateID;
      boolean idBoundsCheck = id >= 0L && id <= maxID;
      boolean idActionBoundsCheck = updateToUse.getAction() == UpdateBlackBox.ACTION.ACTION_NEW || id <= maxID_minusOneUpdateID;
      boolean actionNewIdBoundsCheck = updateToUse.getAction() != UpdateBlackBox.ACTION.ACTION_NEW
         || updateToUse.getAction() == UpdateBlackBox.ACTION.ACTION_NEW && id > maxID_minusOneUpdateID && id <= maxID;
      boolean actionNewUpdateIDMatchCheck = updateToUse.getAction() != UpdateBlackBox.ACTION.ACTION_NEW
         || this.refTableUpdateBlackBox.getNewInWhichUpdateID(id) == fieldUpdateID && fieldUpdateID == updateToUse.getUpdateID();
      if (!updateIDBoundsCheck
         || !fieldUpdateIDBoundsCheck
         || !fieldUpdateIDBeforeNewCheck
         || !idBoundsCheck
         || !idActionBoundsCheck
         || !actionNewIdBoundsCheck
         || !actionNewUpdateIDMatchCheck) {
         throw new GenerationException(
            ""
               + StaticHelper.d(
                  "EDlEMu2fduP8jJ2isLOnhdbUT62fV6KLT38GcXLwhANOGnwgh9U/rQ36cXZwZLEf4GARiIy6M8faxzNgOiNgEOZjKY+NfoS2FR3tPkL7iRw27nd4ZsT82a+45o2U1cExpJugPRDIbKW17K3ulL7L5cisJrTlpnyBnrzwKKB3q1XOfj/F/yQE"
               )
               + ""
               + this.getNodeInfo()
               + ""
               + StaticHelper.d("PniQyfktG+A8WVNe")
               + ""
               + this.refField.getNodeInfo()
               + ""
               + StaticHelper.d("dvGer8f9qIiiy1jioBm/bC/ms59QKw==")
               + ""
               + id
               + ""
               + StaticHelper.d("0v4NN5g3m4/3roDkRDnvCRmD")
               + ""
               + updateID
               + ""
               + StaticHelper.d("xDpy1+RPbBzk/FIJhoWsBSdvsVp0nMs=")
               + ""
               + fieldUpdateID
               + ""
               + StaticHelper.d("sP56MkbCPoCSHvNuSxJiKMdsWjeUCO2N4Y0IgbhgntYMPUCyLGBg/+jFjQ==")
               + ""
               + (updateIDBoundsCheck ? "" + StaticHelper.d("oztGBbyL15qlGXdJ") + "" : "" + StaticHelper.d("NscHJAYeiaBwepSLlg==") + "")
               + ""
               + StaticHelper.d("jzDtjczRDgr+a2UWSXjaxRbwLWwAWcvo7ZFhy82rOpdvrPFyxNDjNHni+v1kwfb4")
               + ""
               + updateID
               + ""
               + StaticHelper.d("Am+C5fgnI9aHJmsCNJOvlwjmdKPA04okLZd6PQKRiA==")
               + ""
               + lastvalidUpdateID
               + ""
               + StaticHelper.d("u69XgWxRfkom")
               + ""
               + (fieldUpdateIDBoundsCheck ? "" + StaticHelper.d("hkSndgdxyL5IQWTG") + "" : "" + StaticHelper.d("8qzG+XWdHZAzpaUWSA==") + "")
               + ""
               + StaticHelper.d("nzTX4fMk+aRq4AvA")
               + ""
               + ""
               + StaticHelper.d("4m/Hi+qb41Hqpf2NfH8c+4514G/4NnKdkVlwgMbBJQ6TWeVBe3wcBGKr4yuF/UWktnVk30nD")
               + ""
               + fieldUpdateID
               + ""
               + StaticHelper.d("rQZl2Cub6kxmpMX0ol81tuCbHsSeYQ==")
               + ""
               + updateID
               + ""
               + StaticHelper.d("65pkutdCyWXW")
               + ""
               + (fieldUpdateIDBeforeNewCheck ? "" + StaticHelper.d("2a4it2iY3tchWozu") + "" : "" + StaticHelper.d("evwNXemJv6qQlo1aqw==") + "")
               + ""
               + StaticHelper.d("Z5R5BCEr447haGlz")
               + ""
               + ""
               + StaticHelper.d("ftryvoeCpnZ3VdrGONXPBRV13YiqkdtYEJbIBgS5RLVNd/ZS6LzN3V6sy7m7iP9YpncX/Q==")
               + ""
               + newInUpdateID
               + ""
               + StaticHelper.d("bTiwlupOObaQiLWHfefGDbQNYje22KGC3qB8xw==")
               + ""
               + fieldUpdateID
               + ""
               + StaticHelper.d("D5CM8eHOHK2S/z0nDoPooSCBNd2OKA==")
               + ""
               + updateID
               + ""
               + StaticHelper.d("VZjtfE6pGiYE")
               + ""
               + (idBoundsCheck ? "" + StaticHelper.d("4A83SrK3saEAeFoN") + "" : "" + StaticHelper.d("z0PcUW6KAIRGYpqSeQ==") + "")
               + ""
               + StaticHelper.d("bJpyt4A+2NFGZ14n")
               + ""
               + ""
               + StaticHelper.d("TSYovwovZdH7PTBVe7vQ8yMU8B6+3Mh/ANUaFja4hcs=")
               + ""
               + id
               + ""
               + StaticHelper.d("JGq7jnS8rFYLBJ1H5QcUwdrfxqYEj75WHrrryVzpX/tzARUO52cUYCnv")
               + ""
               + updateID
               + ""
               + StaticHelper.d("IBIe8DCt7NTGlgM=")
               + ""
               + maxID
               + (idActionBoundsCheck ? "" + StaticHelper.d("9wnO49L7Ktu/1dhX") + "" : "" + StaticHelper.d("gPK1Nk0O4M7pPnDW6A==") + "")
               + ""
               + StaticHelper.d("GGufsWdCqoP3swSG")
               + ""
               + ""
               + StaticHelper.d("Rum/2qMj3b/iDsl7ajXstU358lvDgl/mKMAYRK1B+sg8Pm2H00D+OVmNscI0GP9p")
               + ""
               + id
               + ""
               + StaticHelper.d("nYNWDoNRX6ZTScFVoO9Bq+yrXGeJtwO3pSt0yjsxKEpupLjFmVJ7f/J6")
               + ""
               + (updateID - 1)
               + ""
               + StaticHelper.d("dS5r1TMvl3fFkg==")
               + ""
               + maxID_minusOneUpdateID
               + ""
               + StaticHelper.d("h0rbp9A0UCX8")
               + ""
               + (actionNewIdBoundsCheck ? "" + StaticHelper.d("dQRLJwULvXKwAV1i") + "" : "" + StaticHelper.d("ot5+1Eknvc538O1GkA==") + "")
               + ""
               + StaticHelper.d("nqhz/aZaIKGzho7B")
               + ""
               + ""
               + StaticHelper.d("u24/xvFzobVWs1tb0Cjkph9+PJY8xrZNqYm8rlHu3sbQlpsAnYSg/WPtktdoqRGbiNxvGiwtcSueD5NWk8wLANYjZhtrh5NoML4P")
               + ""
               + (updateID - 1)
               + ""
               + StaticHelper.d("bmJ8CGSCO+GWLQ==")
               + ""
               + maxID_minusOneUpdateID
               + ""
               + StaticHelper.d("ld6/cwrx0O5U0vM2/x0o")
               + ""
               + id
               + ""
               + StaticHelper.d("N5vNnER1Rko5i5scw1PYs2tyfj/1RAhvXmj29R86Ria3/5g=")
               + ""
               + updateID
               + ""
               + StaticHelper.d("MGsFkYVduq0g6Q==")
               + ""
               + maxID
               + ""
               + StaticHelper.d("cbqUXyi4DFWk")
               + ""
               + (actionNewUpdateIDMatchCheck ? "" + StaticHelper.d("totKGmR0394f6pRZ") + "" : "" + StaticHelper.d("3KsbN5udqM8VQFmqhA==") + "")
               + ""
               + StaticHelper.d("jmo3nEAgft2Hs2/N")
               + ""
               + ""
               + StaticHelper.d("fmE0BWJ8lzDMuOkonqrsf9Ltiv3yRwcuRN71zToRvNE19nNO3KJH+T8NxRtuTExuoK1wStQKg3M=")
               + ""
               + id
               + ""
               + StaticHelper.d("rh5msQIi4DYV8faXO7R3mLPCh5+wF8gBDAeZprN1oclrbx8GerHX1w==")
               + ""
               + this.refTableUpdateBlackBox.getNewInWhichUpdateID(id)
               + ""
               + StaticHelper.d("JixrV8HoS3oMzKyAvqiXwVf4tYdX75mDvl0=")
               + ""
               + fieldUpdateID
               + ""
               + StaticHelper.d("l3s+/dK5RTOna9A5cReN5x9VgrNjYwSRUWjEdpwejftfyV0IkBs=")
               + ""
               + updateToUse.getUpdateID()
               + ""
               + StaticHelper.d("U9jE8FHZLk1HHSfgdWQJ9Xu2H0SEmpUEy8lN")
               + ""
               + ""
               + StaticHelper.d("z6fnP2qDCKZF1Rxr8eGPha5dOcnyhT0Iqwa/F9iNng==")
               + ""
               + updateID
               + ""
               + StaticHelper.d("QNGxQNpq5CIHag==")
               + ""
               + this.refTableUpdateBlackBox.getNewIDsCountInUpdate(updateID)
               + ""
               + StaticHelper.d("x8Tax4otqg1WVii7vsWsPbbk5ewqR0wBngYhvrBcpGmOdNT1")
               + ""
               + updateID
               + ""
               + StaticHelper.d("XLjFcQPD+hf6ew==")
               + ""
               + this.refTableUpdateBlackBox.getChangedIDsCountInUpdate(updateID)
               + ""
               + StaticHelper.d("MHJgmiFaMnUVADZK768JIdzHeVQwwcp/7jwDhWmPJdNJ6Ea3")
               + ""
               + updateID
               + ""
               + StaticHelper.d("H1rIloaADeLbew==")
               + ""
               + this.refTableUpdateBlackBox.getDeletedIDsCountInUpdate(updateID)
               + ""
               + StaticHelper.d("nuLV1JMAWEZs1TGND4Cl2vObjhys")
               + ""
               + updateToUse
         );
      }
   }

   private static boolean validateUpdate(Update providedUpdate, long id, int updateID, int refTableID) {
      return providedUpdate != null && providedUpdate.equals(id, updateID, refTableID);
   }

   @Override
   public Field getRefField() {
      return this.refField;
   }

   @Override
   public Table getRefTable() {
      return this.refTable;
   }

   @Override
   public String getRefTableName() {
      return this.refTableName;
   }

   @Override
   public boolean getRefTableIsIncrementalUpdateTable() {
      return this.refTableIsIncrementalUpdate;
   }

   @Override
   public String getRefFieldName() {
      return this.refFieldName;
   }

   @Override
   public Generator getReferencedGenerator() {
      return this.generatorByID;
   }

   @Override
   public long getRandomExistingID(AbstractPDGFRandom rng, int updateID) {
      return this.refTableIsIncrementalUpdate
         ? this.refTableUpdateBlackBox.getRandomExistingID(rng, this.parentDistribution, updateID)
         : this.parent.getRandomSample(this.minID, this.maxID, rng);
   }

   @Override
   public long getRefTableMaxID(int updateID) {
      return this.refTableIsIncrementalUpdate ? this.refTableUpdateBlackBox.getMaxID(updateID) : this.maxID;
   }

   @Override
   public int getRefTableID() {
      return this.refTableID;
   }

   @Override
   public boolean isIntraTupelReference() {
      return this.isIntraTupelReference;
   }

   public String toString_Debug() {
      return this.getClass().getSimpleName()
         + ""
         + StaticHelper.d("spu2qw/1KfI0ay21t6kGOE/8XtALUKwCuPymmmCQz4ZtsdLnqg==")
         + ""
         + this.isIntraTupelReference
         + ""
         + StaticHelper.d("kag8nN/0N+/tN12vA6lEqvKAeaoFHm/NjxW/w3jbM/nCTG4VzTUeUoDVpXk=")
         + ""
         + this.refTableIsIncrementalUpdate
         + ""
         + StaticHelper.d("LcgTCAH1PThm2b5UJO/SMeXx21uWAJymt4c=")
         + ""
         + this.getNodeInfo()
         + ""
         + StaticHelper.d("Pc8r1d+2y3YGY8ZSYdD/1gXZMlePoHeuswsT")
         + ""
         + this.refFieldGenerator.getNodeInfo()
         + ""
         + StaticHelper.d("eZCsaezmOFrY")
         + "";
   }

   @Override
   protected void initStage0_configParsers_() throws ConfigurationException {
      this.getAttrParser(ATTRIBUTE_PARSER_ID).setUsed(true);
      this.removeAttrParser(ATTRIBUTE_PARSER_Name);
      this.addAttrParser(
         new BooleanParser<Element>(false, true, ATTR_PARSER_minIDFromSchedulerPrepartitioner, ATTR_PARSER_minIDFromSchedulerPrepartitioner_desc, this) {
            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               ReferenceIMPL.this.minIDFromPrepartitioner = theParsedValue;
            }
         }
      );
      this.addAttrParser(
         new BooleanParser<Element>(false, true, ATTR_PARSER_maxIDFromSchedulerPrepartitioner, ATTR_PARSER_maxIDFromSchedulerPrepartitioner_desc, this) {
            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               ReferenceIMPL.this.maxIDFromPrepartitioner = theParsedValue;
            }
         }
      );
      this.addAttrParser(new ReferenceIMPL.ForeignFieldNodeParser(true, true, this));
      this.addAttrParser(new ReferenceIMPL.ForeignTableNodeParser(false, true, this));
      this.addAttrParser(new ReferenceIMPL.GeneratorByID(false, true, this));
      this.addNodeParser(new StringParser(false, true, NODE_PARSER_minID, NODE_PARSER_minID_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            ReferenceIMPL.this.minIDString = value;
         }
      });
      this.addNodeParser(new StringParser(false, true, NODE_PARSER_maxID, NODE_PARSER_maxID_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            ReferenceIMPL.this.maxIDString = value;
         }
      });
   }

   @Override
   public Generator.LastValueCache getLastValueCacheOfGenByID() {
      return this.generatorByID.getLastValueCache();
   }

   public void enableLastValueCache() {
      this.refFieldGenerator.enableLastValueCache();
      if (this.generatorByID != null) {
         this.generatorByID.enableLastValueCache();
      }
   }

   private class ForeignFieldNodeParser extends AbstractParser<ReferenceIMPL> {
      public ForeignFieldNodeParser(boolean required, boolean used, ReferenceIMPL parent) throws ConfigurationException {
         super(required, used, ReferenceIMPL.NODE_PARSER_referencedField, parent, "" + StaticHelper.d("zDszTawshu/27lwhHwlFomZ63Gs5OY8yVVTUvg==") + "");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         ReferenceIMPL.this.refFieldName = node.getTextContent();
      }
   }

   private class ForeignTableNodeParser extends AbstractParser<ReferenceIMPL> {
      public ForeignTableNodeParser(boolean required, boolean used, ReferenceIMPL parent) throws ConfigurationException {
         super(required, used, ReferenceIMPL.NODE_PARSER_referencedTable, parent, "" + StaticHelper.d("gYBUQNQFtSgqqCLoVVOWSCFcwrCJ+g5O0VrHrg==") + "");
      }

      @Override
      protected void parse(Node node) throws XmlException {
         ReferenceIMPL.this.refTableName = node.getTextContent();
      }
   }

   private class GeneratorByID extends AbstractParser<ReferenceIMPL> {
      public GeneratorByID(boolean required, boolean used, ReferenceIMPL parent) throws ConfigurationException {
         super(
            required,
            used,
            ReferenceIMPL.NODE_PARSER_generatorByID,
            parent,
            "" + StaticHelper.d("CMB6UUkd/o8/hxB2DMCx+FaX4u/DUP2k8xOKJoqRN5mV/MUWPTWGewaRFD+v4v6z7qCb3WTTEPBuI3aKFCn5im22ckwMp8DncJ1afHLR1Q==") + ""
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         ReferenceIMPL.this.generatorID = node.getTextContent();
      }
   }
}
