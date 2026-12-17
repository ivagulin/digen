package pdgf.util.externalValidation;

import java.io.File;
import java.io.FileNotFoundException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import pdgf.util.cmdCommands.Command;
import pdgf.util.cmdCommands.CommandPreconditionException;

public class TimedReferenceValidator extends AbstractFileValidator {
   private static HashMap<String, Long> references = null;
   private List<AbstractFileValidator.ExtractMode> referenceExtractMode = new ArrayList<>();
   private File referencesFile;
   private SimpleDateFormat fileDateFormater;
   private SimpleDateFormat referenceFileDateFormater;

   public TimedReferenceValidator() {
      this.getCommandFactory().addCommand(TimedReferenceValidator.FileTimeDelimiterModeCommand.class);
      this.getCommandFactory().addCommand(TimedReferenceValidator.FileTimeCutModeCommand.class);
      this.getCommandFactory().addCommand(TimedReferenceValidator.LoadReferenceFileCommand.class);
      this.getCommandFactory().addCommand(TimedReferenceValidator.ReferenceFileCutModeCommand.class);
      this.getCommandFactory().addCommand(TimedReferenceValidator.ReferenceFileDelimiterModeCommand.class);
      this.getCommandFactory().addCommand(TimedReferenceValidator.ReferenceFileTimeCutModeCommand.class);
      this.getCommandFactory().addCommand(TimedReferenceValidator.ReferenceFileTimeDelimiterModeCommand.class);
   }

   public static void main(String[] args) {
      new ValidateStringExistance().startSingle(args);
   }

   public void setReferenceExtratcionMode(AbstractFileValidator.ExtractMode m) {
      this.addExtractMode(0, m);
   }

   @Override
   public AbstractFileValidator getInstance() {
      return null;
   }

   public void loadReferenceFile(String fileName) {
      File f = new File(fileName);
      if (this.referencesFile != null && this.referencesFile.equals(f)) {
         System.out.println("References source file is identical. Skip reload.");
      } else {
         this.referencesFile = f;
         references = null;
      }
   }

   @Override
   boolean validateJobPreconditions() {
      if (this.referenceExtractMode == null) {
         System.out
            .println(
               "Reference extraction mode is missing! Specify with "
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(TimedReferenceValidator.ReferenceFileDelimiterModeCommand.class)
                  + " or: "
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(TimedReferenceValidator.ReferenceFileCutModeCommand.class)
            );
      }

      if (this.referencesFile == null) {
         System.out
            .println(
               "Reference source file is missing! Load with "
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(TimedReferenceValidator.LoadReferenceFileCommand.class)
            );
      }

      if (references == null) {
         System.out.println("Extracting references from : " + this.referencesFile.getAbsolutePath());
         HashMap<String, Long> tmpMap = new HashMap<>();

         try {
            for (AbstractFileValidator.FileEntry entry : new AbstractFileValidator.ValidatorFile(this.referencesFile, this.referenceExtractMode)) {
               String refName = entry.getExtracted()[0];
               String dateAsString = entry.getExtracted()[1];

               try {
                  long date = this.referenceFileDateFormater.parse(dateAsString).getTime();
                  Long dupplicateLine = tmpMap.put(refName, date);
                  if (dupplicateLine != null) {
                     System.out.println("Duplicate Reference '" + entry.getExtracted() + "' in lines " + dupplicateLine + " and " + entry.getLineNo());
                  }
               } catch (ParseException var10) {
                  var10.printStackTrace();
               }
            }
         } catch (FileNotFoundException var11) {
            var11.printStackTrace();
         }

         references = tmpMap;
      }

      return true;
   }

   @Override
   void validate(AbstractFileValidator.FileEntry e, AbstractFileValidator.ValidationResult validationResult) {
      Long result = references.get(e.getExtracted()[0]);
      String validationMSG = null;
      if (result == null) {
         validationMSG = "Reference '" + e.getExtracted()[0] + "' does not exist";
      } else {
         try {
            long curTimeStamp = Long.parseLong(e.getExtracted()[1]);
            if (result > curTimeStamp) {
               validationMSG = "Reference timestamp '" + result + "' in future compared to current timestamp '" + curTimeStamp + "'";
            }
         } catch (NumberFormatException var7) {
            validationMSG = "Reference timestamp not valid: '" + e.getExtracted()[1] + "'";
         }
      }

      validationResult.setValid(validationMSG != null);
      validationResult.setMessage(validationMSG);
   }

   @Override
   String getValidationErrorLogEntry(AbstractFileValidator.FileEntry e, AbstractFileValidator.ValidationResult validationResult) {
      return e.getLineNo() + ": Contains a reference '" + e.getExtracted() + "' which is not in the list of provided references. Full line: " + e.getFullLine();
   }

   public void setReferenceTimeExtractionMode(AbstractFileValidator.ExtractMode m) {
      this.referenceExtractMode.add(1, m);
   }

   public void setFileFormatString(String string) {
      this.fileDateFormater = new SimpleDateFormat(string);
   }

   public void setReferenceFileFormatString(String string) {
      this.referenceFileDateFormater = new SimpleDateFormat(string);
   }

   public void setFileTimeExtractionMode(AbstractFileValidator.ExtractMode m) {
      this.addExtractMode(1, m);
   }

   public void addReferenceExtractMode(AbstractFileValidator.ExtractMode m) {
      this.referenceExtractMode.add(m);
   }

   public void addRefereceExtractMode(int i, AbstractFileValidator.ExtractMode m) {
      int size = this.referenceExtractMode.size();
      if (i < this.referenceExtractMode.size()) {
         this.referenceExtractMode.set(i, m);
      } else {
         if (i != size) {
            throw new IndexOutOfBoundsException("index " + i + " exceeds size: " + size);
         }

         this.referenceExtractMode.add(m);
      }
   }

   public static class FileFormatCommand extends Command<TimedReferenceValidator> {
      public FileFormatCommand() {
         super("filedateformat", "fdf", "date format string to be used to parse the date e.g. 'yyyy-MM-dd'", "<dateFormat>", 1, 1);
      }

      protected void execute(TimedReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setFileFormatString(tokens[1]);
      }
   }

   public static class FileTimeCutModeCommand extends Command<TimedReferenceValidator> {
      public FileTimeCutModeCommand() {
         super("fileTimeCut", "ftc", "Cut operation mode for time column", "<start> <stop>", 2, 2, 4);
      }

      protected void execute(TimedReferenceValidator invoker, String[] t) throws CommandPreconditionException, Exception {
         invoker.setFileTimeExtractionMode(invoker.new CutExtractMode(this.tokenAsInteger(1, t), this.tokenAsInteger(2, t)));
      }
   }

   public static class FileTimeDelimiterModeCommand extends Command<TimedReferenceValidator> {
      public FileTimeDelimiterModeCommand() {
         super("fileTimeDelimiter", "ftd", "Delimiter operation mode for time column", "<delimiter> <delimiterPosition>", 2, 2, 4);
      }

      protected void execute(TimedReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setFileTimeExtractionMode(invoker.new DelimiterExtractMode(tokens[1], this.tokenAsInteger(2, tokens)));
      }
   }

   public static class LoadReferenceFileCommand extends Command<TimedReferenceValidator> {
      public LoadReferenceFileCommand() {
         super("reffile", "rf", "", "", 1, 1, 3);
      }

      protected void execute(TimedReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.loadReferenceFile(tokens[1]);
      }
   }

   public static class ReferenceFileCutModeCommand extends Command<TimedReferenceValidator> {
      public ReferenceFileCutModeCommand() {
         super("refcut", "rc", "Cut operation mode", "<start> <stop>", 2, 2, 4);
      }

      protected void execute(TimedReferenceValidator invoker, String[] t) throws CommandPreconditionException, Exception {
         invoker.setReferenceExtratcionMode(invoker.new CutExtractMode(this.tokenAsInteger(1, t), this.tokenAsInteger(2, t)));
      }
   }

   public static class ReferenceFileDelimiterModeCommand extends Command<TimedReferenceValidator> {
      public ReferenceFileDelimiterModeCommand() {
         super("refdelimiter", "rd", "Delimiter operation mode", "<delimiter> <delimiterPosition>", 2, 2, 4);
      }

      protected void execute(TimedReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setReferenceExtratcionMode(invoker.new DelimiterExtractMode(tokens[1], this.tokenAsInteger(2, tokens)));
      }
   }

   public static class ReferenceFileFormatCommand extends Command<TimedReferenceValidator> {
      public ReferenceFileFormatCommand() {
         super("referencefiledateformat", "rfdf", "date format string to be used to parse the date e.g. 'yyyy-MM-dd'", "<dateFormat>", 1, 1);
      }

      protected void execute(TimedReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setReferenceFileFormatString(tokens[1]);
      }
   }

   public static class ReferenceFileTimeCutModeCommand extends Command<TimedReferenceValidator> {
      public ReferenceFileTimeCutModeCommand() {
         super("refcutTime", "rct", "Cut operation mode for time column", "<start> <stop>", 2, 2, 4);
      }

      protected void execute(TimedReferenceValidator invoker, String[] t) throws CommandPreconditionException, Exception {
         invoker.setReferenceTimeExtractionMode(invoker.new CutExtractMode(this.tokenAsInteger(1, t), this.tokenAsInteger(2, t)));
      }
   }

   public static class ReferenceFileTimeDelimiterModeCommand extends Command<TimedReferenceValidator> {
      public ReferenceFileTimeDelimiterModeCommand() {
         super("refdelimiterTime", "rdt", "Delimiter operation mode for time column", "<delimiter> <delimiterPosition>", 2, 2, 4);
      }

      protected void execute(TimedReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setReferenceTimeExtractionMode(invoker.new DelimiterExtractMode(tokens[1], this.tokenAsInteger(2, tokens)));
      }
   }
}
