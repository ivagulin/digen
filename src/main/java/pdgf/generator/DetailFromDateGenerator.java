package pdgf.generator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.Constants;
import pdgf.util.io.generator.DateFormaterWriteable;
import pdgf.util.io.generator.IntWriteable;

public class DetailFromDateGenerator extends DateTimeGenerator {
   private final String NODE_PARSER_isFiscal = "isFiscal";
   private static final long HALF_A_YEAR_IN_MILLISECONDS = 15811200000L;
   private static final int INT_TO_STRING_RADIX = 10;
   private Reference sourceFieldReference;
   private IntWriteable intValue = new IntWriteable();
   private SimpleDateFormat holidayDateFormat;
   private SimpleDateFormat lastDayInMonthDateFormat;
   private SimpleDateFormat marketHourFormatString;
   private SimpleDateFormat officeHourFormatString;
   private boolean isFiscal = false;
   private boolean isHoliday = false;
   private boolean isLastDayInWeek = false;
   private boolean isLastDayInMonth = false;
   private boolean isWeekDay = false;
   private boolean isMarketHour = false;
   private boolean isOfficeHour = false;
   private boolean getQuarterOfYear = false;
   private boolean getDayOfWeekNum = false;
   private boolean getSellingSeason = false;
   private boolean isMonthSequenceNumber = false;
   private boolean isWeekSequenceNumber = false;
   private boolean isQuarterSequence = false;
   private boolean isSecondsSequenceNumber = false;
   private int startYear;
   private ArrayList<String> holidays = null;
   private String tempString;

   public DetailFromDateGenerator() throws ConfigurationException {
      super("Gets parts from a timestamp in another field (like year, quarter, ...)");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      Controller.getInstance().getDataGenerator().registerMemoryAllocator(this);
      this.myParentTable = this.getParentField().getParent();
      this.sourceFieldReference = this.getReference(0);
      if (!this.sourceFieldReference.isIntraTupelReference()) {
         this.error(
            ((ReferenceIMPL)this.sourceFieldReference).getXmlNode(),
            " reference points to an foreigen table. You must only specify fields of Table: '" + this.getParentField().getParent().getName() + "'"
         );
      }

      if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.IS_HOLIDAY.name())) {
         this.isHoliday = true;
         String tempFormatString = "MMdd";
         this.holidayDateFormat = new SimpleDateFormat(tempFormatString, Constants.DEFAULT_LOCALE);
         this.holidayDateFormat.setTimeZone(Constants.DEFAULT_TIMEZONE);
         this.holidays = new ArrayList<>();
         this.holidays.add("1225");
         this.holidays.add("0101");
         this.holidays.add("0201");
         this.holidays.add("0301");
         this.holidays.add("0401");
         this.holidays.add("0501");
         this.holidays.add("0601");
         this.holidays.add("0701");
         this.holidays.add("0801");
         this.holidays.add("0901");
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.IS_LAST_DAY_IN_WEEK.name())) {
         this.isLastDayInWeek = true;
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.IS_LAST_DAY_IN_MONTH.name())) {
         this.isLastDayInMonth = true;
         String tempFormatString = "dd";
         this.lastDayInMonthDateFormat = new SimpleDateFormat(tempFormatString, Constants.DEFAULT_LOCALE);
         this.lastDayInMonthDateFormat.setTimeZone(Constants.DEFAULT_TIMEZONE);
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.IS_WEEK_DAY.name())) {
         this.isWeekDay = true;
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.IS_MARKET_HOUR.name())) {
         this.isMarketHour = true;
         this.marketHourFormatString = new SimpleDateFormat("HHmmss");
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.IS_OFFICE_HOUR.name())) {
         this.isOfficeHour = true;
         this.officeHourFormatString = new SimpleDateFormat("HHmmss");
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.MONTH_SEQUENCE.name())) {
         this.isMonthSequenceNumber = true;
         this.startDate = this.getDateFromParser("startDate");
         this.cal.setTimeInMillis(this.startDate);
         this.startYear = this.cal.get(1);
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.WEEK_SEQUENCE.name())) {
         this.isWeekSequenceNumber = true;
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.QUARTER_SEQUENCE.name())) {
         this.isQuarterSequence = true;
         this.startDate = this.getDateFromParser("startDate");
         this.cal.setTimeInMillis(this.startDate);
         this.startYear = this.cal.get(1);
      } else if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.SECONDS_SEQUENCE.name())) {
         this.isSecondsSequenceNumber = true;
         this.startDate = this.getDateFromParser("startDate");
      } else {
         if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.QUARTER_OF_YEAR.name())) {
            this.getQuarterOfYear = true;
         }

         if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.DAY_OF_WEEK_NUM.name())) {
            this.getDayOfWeekNum = true;
         }

         if (this.outputDateFormatString.contains(DetailFromDateGenerator.Mode.SELLING_SEASON.name())) {
            this.getSellingSeason = true;
         }
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws XmlException {
      this.sourceFieldReference.getReferencedValue(generationContext.getID(), generationContext.getUpdateID(), generationContext, currentFieldValue);
      Object tmp = currentFieldValue.getPlainValue();
      if (tmp instanceof Number) {
         long currentDate = ((Number)tmp).longValue();
         if (this.isFiscal) {
            currentDate += 15811200000L;
         }

         this.cal.setTimeInMillis(currentDate);
         if (this.isHoliday) {
            String dateF = this.holidayDateFormat.format(currentDate);
            currentFieldValue.setBothValues(this.holidays.contains(dateF));
         } else if (this.isLastDayInWeek) {
            currentFieldValue.setBothValues(getDayOfWeek(this.cal) == 7);
         } else if (this.isLastDayInMonth) {
            currentFieldValue.setBothValues(isNextDayFirstInMonth(this.cal));
         } else if (this.isWeekDay) {
            currentFieldValue.setBothValues(getDayOfWeek(this.cal) < 6);
         } else if (this.isMarketHour) {
            String date = this.marketHourFormatString.format(currentDate);
            currentFieldValue.setBothValues(date.compareTo("093000") >= 0 && date.compareTo("160000") <= 0);
         } else if (this.isOfficeHour) {
            String date = this.officeHourFormatString.format(currentDate);
            currentFieldValue.setBothValues(date.compareTo("080000") >= 0 && date.compareTo("170000") <= 0);
         } else if (this.isMonthSequenceNumber) {
            int currentYear = this.cal.get(1);
            currentFieldValue.setBothValues(this.cal.get(2) + (currentYear - this.startYear) * 12);
         } else if (this.isWeekSequenceNumber) {
            currentFieldValue.setBothValues(generationContext.getCurRow() / 7L);
         } else if (this.isQuarterSequence) {
            int currentYear = this.cal.get(1);
            int currentQuarter = 0;
            switch (this.cal.get(2)) {
               case 0:
               case 1:
               case 2:
                  currentQuarter = 0;
                  break;
               case 3:
               case 4:
               case 5:
                  currentQuarter = 1;
                  break;
               case 6:
               case 7:
               case 8:
                  currentQuarter = 2;
                  break;
               case 9:
               case 10:
               case 11:
                  currentQuarter = 3;
            }

            currentFieldValue.setBothValues(currentQuarter + (currentYear - this.startYear) * 4);
         } else if (this.isSecondsSequenceNumber) {
            currentFieldValue.setBothValues((currentDate - this.startDate) / 86400000L);
         } else {
            this.tempString = this.outputDateFormatString;
            if (this.getQuarterOfYear) {
               this.applyFlagToDefaultFormatString(DetailFromDateGenerator.Mode.QUARTER_OF_YEAR.name(), Integer.toString(getQuarter(this.cal), 10));
            }

            if (this.getDayOfWeekNum) {
               this.applyFlagToDefaultFormatString(DetailFromDateGenerator.Mode.DAY_OF_WEEK_NUM.name(), Integer.toString(getDayOfWeek(this.cal), 10));
            }

            if (this.getSellingSeason) {
               this.applyFlagToDefaultFormatString(DetailFromDateGenerator.Mode.SELLING_SEASON.name(), getSellingSeason(this.cal));
            }

            currentFieldValue.setBothValues(this.dfValue.setValue(currentDate));
         }
      } else {
         this.error("Reference " + this.sourceFieldReference + " did not contain a Number");
      }
   }

   private static int getQuarter(Calendar cal) {
      return cal.get(2) / 3 + 1;
   }

   private static int getDayOfWeek(Calendar cal) {
      int temp = cal.get(7) - 1;
      return temp == 0 ? 7 : temp;
   }

   private static String getSellingSeason(Calendar cal) {
      int currentMonth = cal.get(2);
      if (currentMonth <= 2) {
         return "Winter";
      } else if (currentMonth <= 4) {
         return "Spring";
      } else if (currentMonth <= 7) {
         return "Summer";
      } else {
         return currentMonth <= 9 ? "Fall" : "Christmas";
      }
   }

   private static boolean isNextDayFirstInMonth(Calendar cal) {
      cal.add(5, 1);
      boolean result = cal.get(5) == 1;
      cal.add(5, -1);
      return result;
   }

   private void applyFlagToDefaultFormatString(String flag, String replacement) {
      this.tempString = this.tempString.replace(flag, replacement);
      this.df.applyPattern(this.tempString);
      this.dfValue = DateFormaterWriteable.getDateFormater(this.tempString);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      super.initStage0_configParsers();
      this.setReferencesUsed(1, 1);
      this.addNodeParser(new BooleanParser(false, true, "isFiscal", "If this is true, half a year is added to the date set", this) {
         @Override
         public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
            DetailFromDateGenerator.this.isFiscal = value;
         }
      });
      this.getNodeParser("startDate").setRequired(false);
      this.getNodeParser("endDate").setRequired(false);
   }

   static enum Mode {
      IS_HOLIDAY,
      IS_LAST_DAY_IN_WEEK,
      IS_LAST_DAY_IN_MONTH,
      IS_WEEK_DAY,
      IS_MARKET_HOUR,
      IS_OFFICE_HOUR,
      QUARTER_OF_YEAR,
      DAY_OF_WEEK_NUM,
      SELLING_SEASON,
      MONTH_SEQUENCE,
      WEEK_SEQUENCE,
      QUARTER_SEQUENCE,
      SECONDS_SEQUENCE;
   }
}
