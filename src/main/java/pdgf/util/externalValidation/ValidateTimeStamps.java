package pdgf.util.externalValidation;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import pdgf.util.cmdCommands.Command;
import pdgf.util.cmdCommands.CommandPreconditionException;

public class ValidateTimeStamps extends AbstractFileValidator {
   private SimpleDateFormat dateFormater = null;
   private long previousTime = 0L;
   private String previousTimeAsText = "";
   private boolean strictEvaluation = false;

   public ValidateTimeStamps() {
      this.getCommandFactory().addCommand(ValidateTimeStamps.FormatCommand.class);
      this.getCommandFactory().addCommand(ValidateTimeStamps.CompareStrict.class);
   }

   public static void main(String[] args) {
      new ValidateTimeStamps().startSingle(args);
   }

   @Override
   boolean validateJobPreconditions() {
      this.previousTimeAsText = "";
      this.previousTime = Long.MIN_VALUE;
      if (this.dateFormater == null) {
         System.out
            .println(
               "Date format not specified. Specify command:\n"
                  + this.getCommandFactory().getHelpCommand().getShortHelpForCommand(ValidateTimeStamps.FormatCommand.class)
            );
         return false;
      } else {
         return true;
      }
   }

   @Override
   String getValidationErrorLogEntry(AbstractFileValidator.FileEntry e, AbstractFileValidator.ValidationResult r) {
      return e.getLineNo() + ": " + this.getFileToValidate().getName() + r.getMessage();
   }

   @Override
   void validate(AbstractFileValidator.FileEntry entry, AbstractFileValidator.ValidationResult r) {
      String extractDataFromLine = entry.getExtracted()[0];

      try {
         long time = this.dateFormater.parse(extractDataFromLine).getTime();
         if (this.isStrictEvaluation()) {
            r.setValid(time > this.previousTime);
         } else {
            r.setValid(time >= this.previousTime);
         }

         if (!r.isValid()) {
            long dif = this.previousTime - time;
            String msg = " Contains a date time:"
               + time
               + " previous time: "
               + this.previousTime
               + " diff: "
               + dif
               + "  As Text: '"
               + extractDataFromLine
               + "'  previous:"
               + this.previousTimeAsText
               + " diff: "
               + this.dateFormater.format(dif)
               + " which is smaller than the previous date.";
            r.setMessage(msg);
         }

         this.previousTime = time;
         this.previousTimeAsText = extractDataFromLine;
      } catch (ParseException var9) {
         r.setValid(false);
         r.setMessage("Value '" + extractDataFromLine + "' is not a valid date");
      }
   }

   public void setFormatString(String string) {
      this.dateFormater = new SimpleDateFormat(string);
   }

   public boolean isStrictEvaluation() {
      return this.strictEvaluation;
   }

   public void setStrictEvaluation(boolean b) {
      this.strictEvaluation = b;
   }

   @Override
   public AbstractFileValidator getInstance() {
      return new ValidateTimeStamps();
   }

   public static class CompareStrict extends Command<ValidateTimeStamps> {
      public CompareStrict() {
         super("strict", null, "evaluate consecutive dates with date_n < date_n+1 instead of date_n <= date_n+1", "", 0, 0);
      }

      protected void execute(ValidateTimeStamps invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setStrictEvaluation(true);
      }
   }

   public static class FormatCommand extends Command<ValidateTimeStamps> {
      public FormatCommand() {
         super("dateformat", "df", "date format string to be used to parse the date e.g. 'yyyy-MM-dd'", "<dateFormat>", 1, 1);
      }

      protected void execute(ValidateTimeStamps invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setFormatString(tokens[1]);
      }
   }
}
