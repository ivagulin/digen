package pdgf.util.externalValidation;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.HashMap;
import pdgf.util.cmdCommands.Command;
import pdgf.util.cmdCommands.CommandPreconditionException;

public class ReferenceValidator extends AbstractFileValidator {
   private static HashMap<String, Long> references = null;
   private AbstractFileValidator.ExtractMode referenceExtractMode;
   private File referencesFile;

   public ReferenceValidator() {
      this.getCommandFactory().addCommand(ReferenceValidator.LoadReferenceFileCommand.class);
      this.getCommandFactory().addCommand(ReferenceValidator.ReferenceFileCutModeCommand.class);
      this.getCommandFactory().addCommand(ReferenceValidator.ReferenceFileDelimiterModeCommand.class);
   }

   public static void main(String[] args) {
      new ValidateStringExistance().startSingle(args);
   }

   public void setReferenceExtratcionMode(AbstractFileValidator.ExtractMode mode) {
      this.referenceExtractMode = mode;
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
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(ReferenceValidator.ReferenceFileDelimiterModeCommand.class)
                  + " or: "
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(ReferenceValidator.ReferenceFileCutModeCommand.class)
            );
      }

      if (this.referencesFile == null) {
         System.out
            .println(
               "Reference source file is missing! Load with "
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(ReferenceValidator.LoadReferenceFileCommand.class)
            );
      }

      if (references == null) {
         System.out.println("Extracting references from : " + this.referencesFile.getAbsolutePath());
         HashMap<String, Long> tmpMap = new HashMap<>();

         try {
            for (AbstractFileValidator.FileEntry entry : new AbstractFileValidator.ValidatorFile(this.referencesFile, this.referenceExtractMode)) {
               Long dupplicateLine = tmpMap.put(entry.getExtracted()[0], entry.getLineNo());
               if (dupplicateLine != null) {
                  System.out.println("Duplicate Reference '" + entry.getExtracted()[0] + "' in lines " + dupplicateLine + " and " + entry.getLineNo());
               }
            }
         } catch (FileNotFoundException var6) {
            var6.printStackTrace();
         }

         references = tmpMap;
      }

      return true;
   }

   @Override
   void validate(AbstractFileValidator.FileEntry e, AbstractFileValidator.ValidationResult validationResult) {
      validationResult.setValid(references.containsKey(e.getExtracted()[0]));
   }

   @Override
   String getValidationErrorLogEntry(AbstractFileValidator.FileEntry e, AbstractFileValidator.ValidationResult validationResult) {
      return e.getLineNo()
         + ": Contains a reference '"
         + e.getExtracted()[0]
         + "' which is not in the list of provided references. Full line: "
         + e.getFullLine();
   }

   public static class LoadReferenceFileCommand extends Command<ReferenceValidator> {
      public LoadReferenceFileCommand() {
         super("reffile", "rf", "", "", 1, 1, 3);
      }

      protected void execute(ReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.loadReferenceFile(tokens[1]);
      }
   }

   public static class ReferenceFileCutModeCommand extends Command<ReferenceValidator> {
      public ReferenceFileCutModeCommand() {
         super("refcut", "rc", "Cut operation mode", "<start> <stop>", 2, 2, 4);
      }

      protected void execute(ReferenceValidator invoker, String[] t) throws CommandPreconditionException, Exception {
         invoker.setReferenceExtratcionMode(invoker.new CutExtractMode(this.tokenAsInteger(1, t), this.tokenAsInteger(2, t)));
      }
   }

   public static class ReferenceFileDelimiterModeCommand extends Command<ReferenceValidator> {
      public ReferenceFileDelimiterModeCommand() {
         super("refdelimiter", "rd", "Delimiter operation mode", "<delimiter> <delimiterPosition>", 2, 2, 4);
      }

      protected void execute(ReferenceValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setReferenceExtratcionMode(invoker.new DelimiterExtractMode(tokens[1], this.tokenAsInteger(2, tokens)));
      }
   }
}
