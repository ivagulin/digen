package pdgf.util.externalValidation;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import pdgf.util.cmdCommands.Command;
import pdgf.util.cmdCommands.CommandPreconditionException;

public class ValidateStringExistance extends AbstractFileValidator {
   private static File stringsFile;
   private static HashMap<String, Long> strings;

   public ValidateStringExistance() {
      this.getCommandFactory().addCommand(ValidateStringExistance.LoadReferenceStringsCommand.class);
   }

   public static void main(String[] args) {
      new ValidateStringExistance().startSingle(args);
   }

   @Override
   public boolean validateJobPreconditions() {
      if (strings != null && !strings.isEmpty()) {
         return true;
      } else {
         System.out
            .println(
               "Reference strings are missing. Load strings file with:"
                  + this.getCommandFactory().getHelpCommand().getHelpForCommand(ValidateStringExistance.LoadReferenceStringsCommand.class)
            );
         return false;
      }
   }

   @Override
   public String getValidationErrorLogEntry(AbstractFileValidator.FileEntry entry, AbstractFileValidator.ValidationResult validationResult) {
      return entry.getLineNo()
         + ": Contains a String '"
         + entry.getExtracted()[0]
         + "' which is not in the list of provided strings. Full line: "
         + entry.getFullLine();
   }

   @Override
   public void validate(AbstractFileValidator.FileEntry entry, AbstractFileValidator.ValidationResult validationResult) {
      validationResult.setValid(strings.get(entry.getExtracted()[0]) != null);
   }

   public void loadStrings(String filename) throws FileNotFoundException {
      File f = new File(filename);
      if (stringsFile != null && stringsFile.equals(f)) {
         System.out.println("Strings source file is identical. Skip reload.");
      } else {
         stringsFile = f;
         System.out.println("loading strings from file: " + filename);
         HashMap<String, Long> tmpStrings = new HashMap<>();
         BufferedReader in = null;
         String tmp = null;
         long lineNo = 0L;

         try {
            for (in = new BufferedReader(new InputStreamReader(new FileInputStream(stringsFile))); (tmp = in.readLine()) != null; lineNo++) {
               Long dupplicateLine = tmpStrings.put(tmp, lineNo);
               if (dupplicateLine != null) {
                  System.out.println("Duplicate String '" + tmp + "' in lines " + dupplicateLine + " and " + lineNo);
               }
            }

            in.close();
         } catch (IOException var11) {
            try {
               in.close();
            } catch (IOException var10) {
            }

            throw new FileNotFoundException("Failed to read from file: " + var11.getMessage());
         }

         long uniqueKeys = tmpStrings.keySet().size();
         System.out.println("loading strings successful count#: " + lineNo + " unique: " + uniqueKeys + " duplicates: " + (lineNo - uniqueKeys));
         strings = tmpStrings;
      }
   }

   @Override
   public AbstractFileValidator getInstance() {
      return new ValidateStringExistance();
   }

   public static class LoadReferenceStringsCommand extends Command<ValidateStringExistance> {
      public LoadReferenceStringsCommand() {
         super("strings", "s", "", "", 1, 1, 2);
      }

      protected void execute(ValidateStringExistance invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.loadStrings(tokens[1]);
      }
   }
}
