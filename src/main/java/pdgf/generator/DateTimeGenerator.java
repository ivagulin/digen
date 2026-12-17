package pdgf.generator;

import java.text.MessageFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Map;
import org.apache.log4j.Logger;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.caching.MemoryAllocatorIF;
import pdgf.util.caching.SpreadGeneratorCache;
import pdgf.util.io.generator.DateFormaterWriteable;

public class DateTimeGenerator extends Generator implements MemoryAllocatorIF {
   public static final Logger log = Logger.getLogger(DateTimeGenerator.class);
   public static final boolean DEBUG = false;
   public static final String NODE_PARSER_start = "startDate";
   public static final String NODE_PARSER_start_desc = "Begin of time interval from which values are generated. Expecting either a human readable time format or properties. Default format: "
      + Constants.DATETIME_FORMAT_DEFAULT
      + " Examples: 2013-12-31 23:45:59 or "
      + '$'
      + "{someUserDefinedPropertie}";
   public static final String NODE_PARSER_end = "endDate";
   public static final String NODE_PARSER_end_desc = "End of time interval from which values are generated. Expecting either a human readable time format or properties. Default format: "
      + Constants.DATETIME_FORMAT_DEFAULT
      + " Examples: 2013-12-31 23:45:59 or "
      + '$'
      + "{someUserDefinedPropertie}";
   public static final String NODE_PARSER_histStart = "historicalStartDate";
   public static final String NODE_PARSER_histEnd = "historicalEndDate";
   public static final String NODE_PARSER_historicalUpdateIDs = "historicalUpdateIDsCount";
   public static final String NODE_PARSER_historicalUpdateIDs_desc = "Number of updateID's treated logically as 'historical'. Logically historical updateIDs can have a different date/time range than 'normal' updateID's. For historical updateIDs the date/time range: [historicalStartDate, historicalEndDate] is used";
   public static final String NODE_PARSER_histStart_desc = "in case your historical range (range [0,1[ or in case 'historicalUpdateIDsCount' is set [0,historicalUpdateIDsCount[ ) should differ from the following range. End of time interval from which values are generated. Expecting either a human readable time format or properties. Default format: "
      + Constants.DATETIME_FORMAT_DEFAULT
      + " Examples: 2013-12-31 23:45:59 or "
      + '$'
      + "{someUserDefinedPropertie}";
   public static final String NODE_PARSER_histEnd_desc = "in case your historical range (range [0,1[ or in case 'historicalUpdateIDsCount' is set [0,historicalUpdateIDsCount[ ) should differ from the following range. Begin of time interval from which values are generated. Expecting either a human readable time format or properties. Default format: "
      + Constants.DATETIME_FORMAT_DEFAULT
      + " Examples: 2013-12-31 23:45:59 or "
      + '$'
      + "{someUserDefinedPropertie}";
   public static final String NODE_PARSER_inputFormat = "inputFormat";
   public static final String NODE_PARSER_inputFormat_desc = "Date or time input format for 'startDate', 'endDate', 'historicalStartDate' and 'historicalEndDate'. Default format: "
      + Constants.DATETIME_FORMAT_DEFAULT;
   public static final String NODE_PARSER_outputFormat = "outputFormat";
   public static final String NODE_PARSER_outputFormat_desc = "Date or time output format. Default format: " + Constants.DATETIME_FORMAT_DEFAULT;
   public static final String NODE_PARSER_fixedStepSize = "useFixedStepSize";
   public static final String NODE_PARSER_noRng = "disableRng";
   public static final String NODE_PARSER_fixedStepSize_desc = "If set to false (default), each date_n will be computed with: date_n = date_n-1 + random . In this case 'disableRng' should be set to true!. If set to true, each date will have a distance of [startDate, endDate]/numberOfRows to its next date. ";
   public static final String NODE_PARSER_noRng_desc = "If set to true, instead of choosing randomly, this generator uses the the current row id as random source. If  'useFixedStepSize' is set to false";
   public static final String REFERENCE_BY_ID_startRef = "startDateRef";
   public static final String REFERENCE_BY_ID_endRef = "endDateRef";
   public static final String REFERENCE_BY_ID_histStartRef = "historicalStartDateRef";
   public static final String REFERENCE_BY_ID_histEndRef = "historicalEndDateRef";
   public static final String DATE_TIME_GENERATOR_DESCRIPTION = "DateTime generator. You have to define a start and end date. Either by specifying named references to foreign sources of date values ("
      + ReferenceIMPL.ATTRIBUTE_PARSER_ID
      + "=\""
      + "startDateRef"
      + "\", "
      + ReferenceIMPL.ATTRIBUTE_PARSER_ID
      + "=\""
      + "endDateRef"
      + "\", "
      + ReferenceIMPL.ATTRIBUTE_PARSER_ID
      + "=\""
      + "historicalStartDateRef"
      + "\", "
      + ReferenceIMPL.ATTRIBUTE_PARSER_ID
      + "=\""
      + "historicalEndDateRef"
      + "\") or specifying static ranges with: ['"
      + "startDate"
      + "', '"
      + "endDate"
      + "'] and optional,  if '"
      + "historicalUpdateIDsCount"
      + "' !=0, additionally with ['"
      + "startDate"
      + "', '"
      + "endDate"
      + "']";
   protected static final SpreadGeneratorCache spreadCache = SpreadGeneratorCache.instance();
   protected long[] spread = new long[1];
   int currentUpdateID = -1;
   protected SimpleDateFormat df = new SimpleDateFormat(Constants.DATETIME_FORMAT_DEFAULT, Constants.DEFAULT_LOCALE);
   protected DateFormaterWriteable dfValue;
   protected Calendar cal = Calendar.getInstance(Constants.DEFAULT_TIMEZONE, Constants.DEFAULT_LOCALE);
   protected long currentOffset;
   protected String inputDateFormatString = Constants.DATETIME_FORMAT_DEFAULT;
   protected String outputDateFormatString;
   protected Table myParentTable;
   protected long histTableSize;
   protected int historicalUpdateIDsCount = 1;
   protected boolean parentTableIsHistoricalOnly = false;
   protected long perUpdateRange;
   protected long startDate;
   protected long endDate;
   protected long histEndDate;
   protected long histStartDate;
   protected long perUpdateRange_hist;
   protected boolean differentHistStartEndDate;
   protected boolean useFixedStepSize = false;
   protected long currentFixedStepSize = 0L;
   protected boolean disabledRng = false;
   protected Reference startDateReference;
   protected Reference endDateReference;
   protected Reference histStartDateReference;
   protected Reference histEndDateReference;
   protected boolean startDateIsReference = false;
   protected boolean endDateIsReference = false;
   long last = Long.MIN_VALUE;
   private boolean startDateIsStatic;
   private boolean endDateIsStatic;
   private boolean histStartDateIsStatic;
   private boolean histStartDateIsReference;
   private boolean histEndDateIsStatic;
   private boolean histEndDateIsReference;
   protected DateTimeGenerator.Mode currentMode;

   public DateTimeGenerator() throws ConfigurationException {
      super(DATE_TIME_GENERATOR_DESCRIPTION);
   }

   public DateTimeGenerator(String desc) throws ConfigurationException {
      super(desc);
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      Controller.getInstance().getDataGenerator().registerMemoryAllocator(this);
      this.myParentTable = this.getParentField().getParent();
      this.initDateVariables();
   }

   private void testInternalState() throws XmlException {
      if (!(this.startDateIsStatic ^ this.startDateIsReference)) {
         this.error("start date must be either static or a reference");
      }

      if (!(this.endDateIsStatic ^ this.endDateIsReference)) {
         this.error("end date must be either static or a reference");
      }

      if (this.histStartDateIsStatic && this.histStartDateIsReference) {
         this.error("historical start date can not be static and a reference");
      }

      if (this.histEndDateIsStatic && this.histEndDateIsReference) {
         this.error("historical end date can not be static and a reference");
      }

      if (!(this.startDateIsStatic ^ this.startDateIsReference) || !(this.endDateIsStatic ^ this.endDateIsReference)) {
         this.error("start date and end date must be set");
      }

      if (this.histStartDateIsStatic ^ this.histStartDateIsReference && !(this.histEndDateIsStatic ^ this.histEndDateIsReference)) {
         this.error("If a historical start date was set, a historical end date must be set too");
      }

      if (!(this.histStartDateIsStatic ^ this.histStartDateIsReference) && this.histEndDateIsStatic ^ this.histEndDateIsReference) {
         this.error("If a historical end date was set, a historical start date must be set too");
      }
   }

   private void initDateVariables() throws XmlException {
      this.df.setTimeZone(Constants.DEFAULT_TIMEZONE);
      this.cal.clear();
      this.startDateReference = this.getReferenceIfExists("startDateRef");
      this.endDateReference = this.getReferenceIfExists("endDateRef");
      this.histStartDateReference = this.getReferenceIfExists("historicalStartDateRef");
      this.histEndDateReference = this.getReferenceIfExists("historicalEndDateRef");
      this.startDateIsStatic = this.getNodeParser("startDate").isExecuted();
      this.startDateIsReference = this.startDateReference != null;
      this.endDateIsStatic = this.getNodeParser("endDate").isExecuted();
      this.endDateIsReference = this.endDateReference != null;
      this.histStartDateIsStatic = this.getNodeParser("historicalStartDate").isExecuted();
      this.histStartDateIsReference = this.histStartDateReference != null;
      this.histEndDateIsStatic = this.getNodeParser("historicalEndDate").isExecuted();
      this.histEndDateIsReference = this.histEndDateReference != null;
      this.testInternalState();
      this.differentHistStartEndDate = this.histStartDateIsStatic || this.histStartDateIsReference || this.histEndDateIsStatic || this.histEndDateIsReference;
      this.parentTableIsHistoricalOnly = !this.myParentTable.isIncrementalUpdate();
      if (this.parentTableIsHistoricalOnly) {
         if (this.startDateIsStatic && this.endDateIsStatic) {
            this.currentMode = DateTimeGenerator.Mode.HIST_WITHOUT_REF;
         } else {
            this.currentMode = DateTimeGenerator.Mode.HIST_WITH_REF;
         }
      } else if (this.differentHistStartEndDate) {
         if (this.histStartDateIsStatic && this.histEndDateIsStatic) {
            if (this.startDateIsStatic && this.endDateIsStatic) {
               this.currentMode = DateTimeGenerator.Mode.HIST_UPDATE_DIFFERENT_DATES_WITHOUT_REF;
            } else {
               this.currentMode = DateTimeGenerator.Mode.HIST_UPDATE_DIFFERENT_DATES_WITH_UPDATE_REF;
            }
         } else if (this.startDateIsStatic && this.endDateIsStatic) {
            this.currentMode = DateTimeGenerator.Mode.HIST_UPDATE_DIFFERENT_DATES_WITH_HIST_REF;
         } else {
            this.currentMode = DateTimeGenerator.Mode.HIST_UPDATE_DIFFERENT_DATES_WITH_ALL_REF;
         }
      } else if (this.startDateIsStatic && this.endDateIsStatic) {
         this.currentMode = DateTimeGenerator.Mode.HIST_UPDATE_WITHOUT_REF;
      } else {
         this.currentMode = DateTimeGenerator.Mode.HIST_UPDATE_WITH_REF;
      }

      if (this.startDateIsStatic) {
         this.startDate = this.getDateFromParser("startDate");
      } else {
         this.startDate = -2147483648L;
      }

      if (this.endDateIsStatic) {
         this.endDate = this.getDateFromParser("endDate");
      } else {
         this.endDate = -2147483648L;
      }

      if (this.endDate < this.startDate) {
         this.error("value of <endDate> must be greater then <startDate> ");
      }

      long dateRange = this.endDate - this.startDate;
      if (this.differentHistStartEndDate) {
         if (this.histStartDateIsStatic) {
            this.histStartDate = this.getDateFromParser("historicalStartDate");
         } else {
            this.histStartDate = -2147483648L;
         }

         if (this.histEndDateIsStatic) {
            this.histEndDate = this.getDateFromParser("historicalEndDate");
         } else {
            this.histEndDate = -2147483648L;
         }

         if (this.histEndDate < this.histStartDate) {
            this.error("value of <historicalEndDate> must be greater then <historicalStartDate> ");
         }
      }

      switch (this.currentMode) {
         case HIST_WITHOUT_REF:
            this.histTableSize = this.myParentTable.getSize();
            if (this.histTableSize <= 0L) {
               this.error("Table size is <= 0: " + this.histTableSize);
            }

            this.currentOffset = this.startDate;
            this.currentFixedStepSize = dateRange / this.histTableSize;
            if (!this.useFixedStepSize) {
               if (this.histTableSize > 2147483647L) {
                  this.error("Too much rows in this Table.  SpreadGenerator can only handle 2147483647 rows.");
               }

               try {
                  this.spread = spreadCache.getSpread(0, this.getParentField(), (int)this.histTableSize, dateRange);
               } catch (SpreadGeneratorCache.CacheOverflowException var6) {
                  throw new XmlException(var6);
               }
            }
            break;
         case HIST_UPDATE_DIFFERENT_DATES_WITHOUT_REF:
            this.perUpdateRange_hist = (this.histEndDate - this.histStartDate) / this.historicalUpdateIDsCount;
            int lastHistoricalID = this.historicalUpdateIDsCount - 1;
            int updateIDCount = this.myParentTable.getUpdateLastID() - lastHistoricalID;
            this.perUpdateRange = dateRange / updateIDCount;
            break;
         case HIST_UPDATE_WITHOUT_REF:
            int updateIDsCount = this.myParentTable.getUpdateLastID() + 1;
            this.perUpdateRange = dateRange / updateIDsCount;
            break;
         default:
            this.error("switch case " + this.currentMode + " Not implemented yet in initDateVariables()");
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws XmlException, SpreadGeneratorCache.CacheOverflowException {
      long timeStamp;
      switch (this.currentMode) {
         case HIST_WITHOUT_REF:
            if (this.useFixedStepSize && this.disabledRng) {
               timeStamp = this.currentOffset + gc.getCurRow() * this.currentFixedStepSize;
            } else if (!this.useFixedStepSize && this.disabledRng) {
               timeStamp = this.currentOffset + this.spread[this.checkedIntCast(gc.getCurRow())];
            } else if (this.useFixedStepSize && !this.disabledRng) {
               timeStamp = this.currentOffset + this.getRandomSample(0L, this.histTableSize - 1L, rng) * this.currentFixedStepSize;
            } else {
               timeStamp = this.currentOffset + this.spread[this.checkedIntCast(this.getRandomSample(0L, this.histTableSize - 1L, rng))];
            }
            break;
         case HIST_UPDATE_DIFFERENT_DATES_WITHOUT_REF:
         case HIST_UPDATE_WITHOUT_REF:
            int updateID = gc.getUpdate().getUpdateID();
            if (updateID != this.currentUpdateID) {
               this.currentUpdateID = updateID;
               if (Constants.VALIDATE_MODE) {
                  this.updateTimeSpreadAndVerify(updateID, gc);
               } else {
                  this.updateTimeSpread(this.currentUpdateID, gc);
               }
            }

            if (Constants.VALIDATE_MODE) {
               this.validateRow(gc);
            }

            if (this.useFixedStepSize && this.disabledRng) {
               timeStamp = this.currentOffset + gc.getCurRow() * this.currentFixedStepSize;
            } else if (!this.useFixedStepSize && this.disabledRng) {
               timeStamp = this.currentOffset + this.spread[this.checkedIntCast(gc.getCurRow())];
            } else if (this.useFixedStepSize && !this.disabledRng) {
               timeStamp = this.currentOffset + this.getRandomSample(0L, gc.getUpdate().getRowsThisUpdate(), rng) * this.currentFixedStepSize;
            } else {
               timeStamp = this.currentOffset + this.spread[this.getRandomSample(0, this.checkedIntCast(gc.getUpdate().getRowsThisUpdate()), rng)];
            }
            break;
         default:
            timeStamp = -2147483648L;
            this.error("Not implemented yet in nextValue");
      }

      if (Constants.VALIDATE_MODE) {
         this.validateTimestampContinuity(gc, timeStamp);
      }

      currentFieldValue.setBothValues(this.dfValue.setValue(timeStamp));
   }

   private int checkedIntCast(long row) {
      if (row > 2147483647L || row < 0L) {
         this.throwFailedCheckedCastException(row);
      }

      return (int)row;
   }

   private void throwFailedCheckedCastException(long row) {
      throw new RuntimeException(
         "GenerationContext row: "
            + row
            + " is > Integer.MaxValue. Cannot proceed as row is used as array index. "
            + (
               row < 0L
                  ? "As row is < 0, it appears that this generator was called via a reference. References DO NOT SUPPORT rowIDs!. A generator accessing gc.getRowID() cannot be referenced!"
                  : ""
            )
      );
   }

   protected void updateTimeSpread(int updateID, GenerationContext gc) throws XmlException, SpreadGeneratorCache.CacheOverflowException {
      this.spread = null;
      long range;
      switch (this.currentMode) {
         case HIST_UPDATE_DIFFERENT_DATES_WITHOUT_REF:
            if (updateID < this.historicalUpdateIDsCount) {
               this.currentOffset = this.histStartDate + updateID * this.perUpdateRange_hist;
               range = this.perUpdateRange_hist;
               if (this.currentOffset > this.histEndDate) {
                  this.error("currentOffset is beyond the end date in updateID " + updateID);
               }
            } else {
               int internalUpdateID = updateID - this.historicalUpdateIDsCount;
               this.currentOffset = this.startDate + internalUpdateID * this.perUpdateRange;
               if (this.currentOffset > this.endDate) {
                  this.error("currentOffset is beyond the end date in updateID " + updateID);
               }

               range = this.perUpdateRange;
            }
            break;
         case HIST_UPDATE_WITHOUT_REF:
            this.currentOffset = this.startDate + updateID * this.perUpdateRange;
            if (this.currentOffset > this.endDate) {
               this.error("currentOffset is beyond the end date in updateID " + updateID);
            }

            range = this.perUpdateRange;
            break;
         default:
            range = -2147483648L;
            this.error("Not implemented yet in updateTimeSpread");
      }

      long rows;
      if (this.parentTableIsHistoricalOnly) {
         rows = this.myParentTable.getSize();
      } else {
         rows = gc.getUpdate().getRowsThisUpdate();
      }

      if (rows > 2147483647L) {
         throw new GenerationException("to much rows in this update! Only Integer.max = 2147483647 rows allowed for spread generator.");
      } else {
         int count = (int)rows;
         if (count > range) {
            throw new GenerationException("to much rows in this update! Rows excced available time range. rows:" + count + " range:" + range);
         } else {
            this.currentFixedStepSize = range / count;
            this.spread = spreadCache.getSpread(updateID, this.getParentField(), count, range);
            if (Constants.VALIDATE_MODE && this.spread[this.spread.length - 1] > range) {
               log.warn(
                  "VALIDATION ERROR: last value in spread["
                     + (this.spread.length - 1)
                     + "]="
                     + this.spread[this.spread.length - 1]
                     + " exceeds specified range: "
                     + range
               );
            }
         }
      }
   }

   protected void updateTimeSpreadAndVerify(int currentUpdateID, GenerationContext gc) throws XmlException, SpreadGeneratorCache.CacheOverflowException {
      long oldOffset = this.currentOffset;
      long spreadLength_last = this.spread.length;
      long spreadMINValue_last = this.spread[0];
      long spreadMAXValue_last = this.spread[this.spread.length - 1];
      long minOff_last = this.spread[0] + oldOffset;
      long maxOff_last = this.spread[this.spread.length - 1] + oldOffset;
      String minOffString_last = this.dfValue.format(this.spread[0] + oldOffset);
      String maxOffString_last = this.dfValue.format(this.spread[this.spread.length - 1] + oldOffset);
      this.updateTimeSpread(currentUpdateID, gc);
      this.validateSpread();
      long spreadLength = this.spread.length;
      long spreadMINValue = this.spread[0];
      long spreadMAXValue = this.spread[this.spread.length - 1];
      long minOff = this.spread[0] + this.currentOffset;
      long maxOff = this.spread[this.spread.length - 1] + this.currentOffset;
      String minOffString = this.dfValue.format(this.spread[0] + this.currentOffset);
      String maxOffString = this.dfValue.format(this.spread[this.spread.length - 1] + this.currentOffset);
      boolean hasError = maxOff_last > minOff;
      long offsetDifference = this.currentOffset - oldOffset;
      long minDifference = minOff - minOff_last;
      long maxDifference = maxOff - maxOff_last;
      if (hasError) {
         log.info(
            MessageFormat.format(
               "{0}: update time Frame:\n\tOLD spread[{1}] min:{2} \tmax:{3} \toffset:{4} \n\tNEW spread[{5}] min:{6} \tmax:{7} \toffset:{8} \n\tOLD/NEW diff:   [{18}, \t{19}] \tOffsetDiff: {9} \tERROR?: {20}\n\tOLD finalRange: [{10}, \t{11}] \t[{12}, \t{13}] \n\tNEW finalRange: [{14}, \t{15}] \t[{16}, \t{17}]\n",
               this.getClass().getSimpleName() + this.getNodeInfo(),
               spreadLength_last,
               spreadMINValue_last,
               spreadMAXValue_last,
               oldOffset,
               spreadLength,
               spreadMINValue,
               spreadMAXValue,
               this.currentOffset,
               offsetDifference,
               minOff_last,
               maxOff_last,
               minOffString_last,
               maxOffString_last,
               minOff,
               maxOff,
               minOffString,
               maxOffString,
               minDifference,
               maxDifference,
               hasError
            )
         );
      }
   }

   private void validateRow(GenerationContext gc) {
      if (gc.getCurRow() != gc.getUpdate().getInUpdateRowID()) {
         log.info(
            "VALIDATE MODE ERROR: ROW MISMATCH: gc.getCurRow() :" + gc.getCurRow() + " gc.getUpdate().getInUpdateRowID():" + gc.getUpdate().getInUpdateRowID()
         );
      }
   }

   private void validateTimestampContinuity(GenerationContext gc, long timeStamp) {
      if (this.last >= timeStamp) {
         log.info("VALIDATE MODE ERROR: last timestamp is bigger then current one! last: " + this.last + " this:" + timeStamp + " debug:" + gc);
      }

      this.last = timeStamp;
   }

   private void validateSpread() {
      for (int i = 0; i < this.spread.length - 1; i++) {
         if (this.spread[i] >= this.spread[i + 1]) {
            log.info("VALIDATE MODE ERROR: SPREAD CACHE ERROR! spread[" + i + "]=" + this.spread[i] + "  spread[" + (i + 1) + "]=" + this.spread[i + 1]);
         }
      }
   }

   private void setInputDateFormatString(String formatString) {
      this.inputDateFormatString = formatString;
      this.df.applyPattern(formatString);
   }

   private void setOutputDateFormatString(String formatString) {
      this.outputDateFormatString = formatString;
      this.dfValue = DateFormaterWriteable.getDateFormater(new SimpleDateFormat(this.outputDateFormatString));
   }

   @Override
   public Table getParentTable() {
      return this.getParentField().getParent();
   }

   @Override
   public long getMemorySize() {
      Table parentTable = this.getParentField().getParent();
      long count;
      if (parentTable.isIncrementalUpdate()) {
         UpdateBlackBox ubb = parentTable.getUpdateBlackBox();
         count = Math.max(ubb.getRowsInUpdate(1), ubb.getRowsInUpdate(0));
      } else {
         count = parentTable.getSize();
      }

      return spreadCache.getRequiredStorageSize(count);
   }

   protected long getDateFromParser(String stringParserName) throws XmlException {
      Map<String, Double> properties = this.getProject().getXMLProperties();
      StringParser startStringParser = (StringParser)this.getNodeParser(stringParserName);
      long date = -2147483648L;

      try {
         String parserTextValue = startStringParser.getText();
         if (properties.containsKey(parserTextValue)) {
            date = properties.get(parserTextValue).longValue();
         } else {
            for (String key : properties.keySet()) {
               if (parserTextValue.contains(key)) {
                  return new Double(this.evaluateStringToDouble(parserTextValue)).longValue();
               }
            }

            date = this.df.parse(parserTextValue).getTime();
         }
      } catch (ParseException var9) {
         this.error(
            " <"
               + stringParserName
               + "> is not a valid date format. Expected: "
               + this.inputDateFormatString
               + " value was: "
               + startStringParser.getText()
               + "\nAdditional information: "
               + var9.getLocalizedMessage()
         );
      }

      return date;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setReferencesUsed(0, 2);
      this.addNodeParser(new StringParser(false, true, "endDate", NODE_PARSER_end_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
         }
      });
      this.addNodeParser(new StringParser(false, true, "startDate", NODE_PARSER_start_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
         }
      });
      this.addNodeParser(new StringParser(false, true, "historicalEndDate", NODE_PARSER_histEnd_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
         }
      });
      this.addNodeParser(new StringParser(false, true, "historicalStartDate", NODE_PARSER_histStart_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
         }
      });
      this.addNodeParser(
         new LongParser(
            0L,
            2147483647L,
            false,
            true,
            "historicalUpdateIDsCount",
            "Number of updateID's treated logically as 'historical'. Logically historical updateIDs can have a different date/time range than 'normal' updateID's. For historical updateIDs the date/time range: [historicalStartDate, historicalEndDate] is used",
            this
         ) {
            @Override
            public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
               DateTimeGenerator.this.historicalUpdateIDsCount = (int)value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "useFixedStepSize",
            "If set to false (default), each date_n will be computed with: date_n = date_n-1 + random . In this case 'disableRng' should be set to true!. If set to true, each date will have a distance of [startDate, endDate]/numberOfRows to its next date. ",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               DateTimeGenerator.this.useFixedStepSize = value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "disableRng",
            "If set to true, instead of choosing randomly, this generator uses the the current row id as random source. If  'useFixedStepSize' is set to false",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               DateTimeGenerator.this.disabledRng = value;
            }
         }
      );
      this.addNodeParser(new StringParser(false, true, "inputFormat", NODE_PARSER_inputFormat_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            DateTimeGenerator.this.setInputDateFormatString(value);
         }
      });
      this.addNodeParser(new StringParser(true, true, "outputFormat", NODE_PARSER_outputFormat_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            DateTimeGenerator.this.setOutputDateFormatString(value);
         }
      });
   }

   protected static enum Mode {
      HIST_WITHOUT_REF,
      HIST_WITH_REF,
      HIST_UPDATE_WITHOUT_REF,
      HIST_UPDATE_WITH_REF,
      HIST_UPDATE_DIFFERENT_DATES_WITHOUT_REF,
      HIST_UPDATE_DIFFERENT_DATES_WITH_HIST_REF,
      HIST_UPDATE_DIFFERENT_DATES_WITH_UPDATE_REF,
      HIST_UPDATE_DIFFERENT_DATES_WITH_ALL_REF;
   }
}
