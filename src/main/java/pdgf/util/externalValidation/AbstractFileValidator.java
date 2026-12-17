package pdgf.util.externalValidation;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Pattern;
import pdgf.common.io.IOUtil;
import pdgf.util.Constants;
import pdgf.util.cmdCommands.Command;
import pdgf.util.cmdCommands.CommandFactory;
import pdgf.util.cmdCommands.CommandPreconditionException;

public abstract class AbstractFileValidator {
   private CommandFactory cf = new CommandFactory();
   private File logfile;
   private PrintStream errorLogFile;
   private long totalLines;
   private long totalErrors;
   private File fileToValidate;
   private List<AbstractFileValidator.ExtractMode> extractModes = new ArrayList<>();

   public AbstractFileValidator() {
      this.cf.addCommand(AbstractFileValidator.LoadFileToCheckCommand.class);
      this.cf.addCommand(AbstractFileValidator.DelimiterModeCommand.class);
      this.cf.addCommand(AbstractFileValidator.CutModeCommand.class);
      this.cf.addCommand(AbstractFileValidator.BatchCommand.class);

      try {
         this.logfile = IOUtil.newFile(
            Constants.PDGF_LOG_FOLDER, this.getClass().getSimpleName() + "_" + new SimpleDateFormat("dd-MM-yyy_hh-mm-ss").format(new Date()) + ".txt"
         );
      } catch (IOException var3) {
         var3.printStackTrace();
      }

      try {
         this.errorLogFile = new PrintStream(new BufferedOutputStream(new FileOutputStream(this.logfile)));
      } catch (FileNotFoundException var2) {
         var2.printStackTrace();
      }
   }

   public CommandFactory getCommandFactory() {
      return this.cf;
   }

   public void startBatch(String stringBatchFile) {
      File f = new File(stringBatchFile);
      Scanner scanner = null;

      label79: {
         try {
            scanner = new Scanner(f);
            long lineNo = 0L;

            while (true) {
               if (!scanner.hasNextLine()) {
                  break label79;
               }

               lineNo++;
               String line = scanner.nextLine();
               String[] params = line.split(" ");
               if (!line.trim().isEmpty() && params.length > 0 && (params.length <= 1 || !params[0].startsWith("#"))) {
                  sanitizeParams(params);
                  this.buildProccess(params);
               }
            }
         } catch (FileNotFoundException var11) {
            var11.printStackTrace();
         } finally {
            if (scanner != null) {
               scanner.close();
            }
         }

         return;
      }

      this.printFinalResult();
   }

   public File getFileToValidate() {
      return this.fileToValidate;
   }

   private static void sanitizeParams(String[] params) {
      for (int i = 0; i < params.length; i++) {
         String p = params[i].trim();
         p = stripDoubleTicks(p);
         params[i] = p;
      }
   }

   private static String stripDoubleTicks(String p) {
      if (p.startsWith("\"")) {
         p = p.substring(1, p.length());
      }

      if (p.endsWith("\"")) {
         p = p.substring(0, p.length() - 1);
      }

      return p;
   }

   public void startSingle(String[] args) {
      this.buildProccess(args);
      this.printFinalResult();
   }

   private void printFinalResult() {
      this.errorLogFile.close();
      System.out
         .println("\n=====================================\nTotal ERRORS in all files of batch: " + this.getErrorsFormatted(this.totalLines, this.totalErrors));
      System.out.println("For more detailed error information see log file: " + this.logfile.getAbsolutePath());
      System.exit(0);
   }

   private String getErrorsFormatted(long totalLines, long errorLines) {
      return errorLines + " of " + totalLines + " lines (" + this.formatErrPercentage(totalLines, errorLines) + ")";
   }

   private String formatErrPercentage(long totalLines, long errorLines) {
      double errPct = totalLines == 0L ? 0.0 : 100.0 / totalLines * errorLines;
      return new DecimalFormat("0.##").format(errPct) + "%";
   }

   private void buildProccess(String[] args) {
      AbstractFileValidator instance = this.getInstance();
      parseCmdLineArgs(args, instance);
      this.proccessJob(instance);
   }

   public abstract AbstractFileValidator getInstance();

   private boolean validateJobPreconditions_0() {
      if (this.fileToValidate == null) {
         System.out
            .println(
               "File to be validated is not loaded. Load file with: "
                  + this.cf.getHelpCommand().getHelpForCommand(AbstractFileValidator.LoadFileToCheckCommand.class)
            );
         return false;
      } else if (this.extractModes.isEmpty()) {
         System.out.println("Extraction mode not specified");
         return false;
      } else {
         return this.validateJobPreconditions();
      }
   }

   abstract boolean validateJobPreconditions();

   private void proccessJob(AbstractFileValidator validator) {
      boolean jobHasError = false;
      if (validator.validateJobPreconditions_0()) {
         long lineNo = 0L;
         long errors = 0L;
         Scanner scanner = null;
         AbstractFileValidator.ValidationResult validationResult = new AbstractFileValidator.ValidationResult();

         label92: {
            try {
               System.out.println("Processing: " + validator.fileToValidate.getAbsolutePath() + " size:" + validator.fileToValidate.length());

               for (AbstractFileValidator.FileEntry e : new AbstractFileValidator.ValidatorFile(validator.fileToValidate, validator.extractModes)) {
                  lineNo++;
                  this.totalLines++;
                  validator.validate(e, validationResult.reset());
                  if (!validationResult.isValid()) {
                     if (!jobHasError) {
                        jobHasError = true;
                        this.errorLogFile.println("\nErrors in file: " + validator.fileToValidate.getAbsolutePath() + "\n=================================");
                     }

                     this.errorLogFile.println(validator.getValidationErrorLogEntry(e, validationResult));
                     errors++;
                     this.totalErrors++;
                  }
               }

               if (lineNo <= 0L) {
                  this.errorLogFile.println("\nERROR file: " + validator.fileToValidate.getAbsolutePath() + " is empty!");
               }
               break label92;
            } catch (FileNotFoundException var15) {
               var15.printStackTrace();
            } finally {
               if (scanner != null) {
                  scanner.close();
               }
            }

            return;
         }

         if (!jobHasError) {
            this.errorLogFile.println("\nValid file: " + validator.fileToValidate.getAbsolutePath());
         }

         String msg = "Validation errors in: "
            + validator.getErrorsFormatted(lineNo, errors)
            + ". in file: "
            + validator.fileToValidate.getAbsolutePath()
            + "\n";
         System.out.println(msg);
      }
   }

   abstract String getValidationErrorLogEntry(AbstractFileValidator.FileEntry var1, AbstractFileValidator.ValidationResult var2);

   abstract void validate(AbstractFileValidator.FileEntry var1, AbstractFileValidator.ValidationResult var2);

   private String splitsToString(String[] splits, boolean printPosition) {
      StringBuilder sb = new StringBuilder();

      for (int i = 0; i < splits.length; i++) {
         if (printPosition) {
            sb.append(i).append("\t:");
         }

         sb.append(splits[i]).append('\n');
      }

      return sb.toString();
   }

   private static void parseCmdLineArgs(String[] args, AbstractFileValidator instance) {
      if (args.length == 0) {
         System.out.println("missing arguemnts");
      } else {
         List<Command> commandsArray = null;

         try {
            commandsArray = instance.cf.cmdLineArgsToSortedCommandArray(args);
         } catch (CommandPreconditionException var8) {
            var8.printStackTrace();
         }

         if (commandsArray != null) {
            for (Command command : commandsArray) {
               try {
                  command.execute(instance);
               } catch (CommandPreconditionException var6) {
                  var6.printStackTrace();
               } catch (Exception var7) {
                  var7.printStackTrace();
               }
            }
         }
      }
   }

   public void setExtratcionMode(AbstractFileValidator.ExtractMode m) {
      if (!this.extractModes.isEmpty()) {
         System.out.println("Overriding already set mode '" + m.getClass().getSimpleName() + "'. New mode: " + m);
      }

      this.addExtractMode(0, m);
   }

   public void addExtractMode(AbstractFileValidator.ExtractMode m) {
      this.extractModes.add(m);
   }

   public void addExtractMode(int i, AbstractFileValidator.ExtractMode m) {
      int size = this.extractModes.size();
      if (i < this.extractModes.size()) {
         this.extractModes.set(i, m);
      } else {
         if (i != size) {
            throw new IndexOutOfBoundsException("index " + i + " exceeds size: " + size);
         }

         this.extractModes.add(m);
      }
   }

   public void loadFileToCheck(String string) throws FileNotFoundException {
      File tmp = new File(string);
      if (!tmp.exists()) {
         throw new FileNotFoundException(string);
      } else {
         this.fileToValidate = tmp;
      }
   }

   public static class BatchCommand extends Command<AbstractFileValidator> {
      public BatchCommand() {
         super("batch", "b", "Batch processing mode", "<file>", 1, 1, 1);
      }

      protected void execute(AbstractFileValidator invoker, String[] t) throws CommandPreconditionException, Exception {
         invoker.startBatch(t[1]);
      }
   }

   public class CutExtractMode implements AbstractFileValidator.ExtractMode {
      private int cutStart;
      private int cutStop;

      public CutExtractMode(int start, int stop) {
         this.cutStart = start;
         this.cutStop = stop;
         if (start < 0 || stop < 0 || start == stop || stop < start) {
            throw new IllegalArgumentException("invalid cut mode parameters. Required: 0<=start<stop. start: " + start + " stop: " + stop);
         }
      }

      @Override
      public String extract(String line) {
         return line.substring(this.cutStart, this.cutStop);
      }

      @Override
      public int hashCode() {
         int hash = 217 + this.cutStart;
         return 31 * hash + this.cutStop;
      }

      @Override
      public boolean equals(Object obj) {
         if (!(obj instanceof AbstractFileValidator.CutExtractMode)) {
            return false;
         } else {
            AbstractFileValidator.CutExtractMode that = (AbstractFileValidator.CutExtractMode)obj;
            return that.cutStart == this.cutStart && that.cutStop == this.cutStop;
         }
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + "{cutStart: " + this.cutStart + ", cutStop: " + this.cutStop + "}";
      }
   }

   public static class CutModeCommand extends Command<AbstractFileValidator> {
      public CutModeCommand() {
         super("cut", "c", "Cut operation mode", "<start> <stop>", 2, 2, 4);
      }

      protected void execute(AbstractFileValidator invoker, String[] t) throws CommandPreconditionException, Exception {
         invoker.setExtratcionMode(invoker.new CutExtractMode(this.tokenAsInteger(1, t), this.tokenAsInteger(2, t)));
      }
   }

   public class DelimiterExtractMode implements AbstractFileValidator.ExtractMode {
      private String delimiter;
      private int delimiter_pos;

      public DelimiterExtractMode(String delimiter, int delimiter_pos) {
         this.delimiter = delimiter;
         this.delimiter_pos = delimiter_pos;
      }

      @Override
      public String extract(String line) {
         String[] splits = line.split(Pattern.quote(this.delimiter));

         try {
            return splits[this.delimiter_pos];
         } catch (ArrayIndexOutOfBoundsException var4) {
            throw new ArrayIndexOutOfBoundsException(
               "invalid date position '" + var4.getMessage() + "' Available splits:" + AbstractFileValidator.this.splitsToString(splits, true)
            );
         }
      }

      @Override
      public int hashCode() {
         return this.delimiter_pos ^ this.delimiter.hashCode();
      }

      @Override
      public boolean equals(Object obj) {
         if (!(obj instanceof AbstractFileValidator.DelimiterExtractMode)) {
            return false;
         } else {
            AbstractFileValidator.DelimiterExtractMode that = (AbstractFileValidator.DelimiterExtractMode)obj;
            return that.delimiter.equals(this.delimiter) && that.delimiter_pos == this.delimiter_pos;
         }
      }

      @Override
      public String toString() {
         return this.getClass().getSimpleName() + "{delimiter: " + this.delimiter + ", delimiter_pos: " + this.delimiter_pos + "}";
      }
   }

   public static class DelimiterModeCommand extends Command<AbstractFileValidator> {
      public DelimiterModeCommand() {
         super("delimiter", "d", "Delimiter operation mode", "<delimiter> <delimiterPosition>", 2, 2, 4);
      }

      protected void execute(AbstractFileValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.setExtratcionMode(invoker.new DelimiterExtractMode(tokens[1], this.tokenAsInteger(2, tokens)));
      }
   }

   public interface ExtractMode {
      String extract(String var1);
   }

   public class FileEntry {
      private String[] extracted;
      private long lineNo;
      private String fullLine;

      public FileEntry(String fullLine, String[] relevantPart, long lineNo) {
         this.fullLine = fullLine;
         this.extracted = relevantPart;
         this.lineNo = lineNo;
      }

      public String[] getExtracted() {
         return this.extracted;
      }

      public long getLineNo() {
         return this.lineNo;
      }

      public String getFullLine() {
         return this.fullLine;
      }
   }

   public static class LoadFileToCheckCommand extends Command<AbstractFileValidator> {
      public LoadFileToCheckCommand() {
         super("file", "f", "", "", 1, 1, 3);
      }

      protected void execute(AbstractFileValidator invoker, String[] tokens) throws CommandPreconditionException, Exception {
         invoker.loadFileToCheck(tokens[1]);
      }
   }

   public static class ValidationResult {
      private boolean valid;
      private String message;

      public boolean isValid() {
         return this.valid;
      }

      public void setValid(boolean valid) {
         this.valid = valid;
      }

      public String getMessage() {
         return this.message;
      }

      public void setMessage(String message) {
         this.message = message;
      }

      public AbstractFileValidator.ValidationResult reset() {
         this.valid = false;
         this.message = null;
         return this;
      }
   }

   public class ValidatorFile implements Iterable<AbstractFileValidator.FileEntry> {
      private File f;
      private Scanner scanner;
      private AbstractFileValidator.ExtractMode[] extractMode;

      public ValidatorFile(File f, List<AbstractFileValidator.ExtractMode> mode) throws FileNotFoundException {
         this(f, mode.toArray(new AbstractFileValidator.ExtractMode[mode.size()]));
      }

      public ValidatorFile(File f, AbstractFileValidator.ExtractMode... mode) throws FileNotFoundException {
         this.f = f;
         this.scanner = new Scanner(f);
         this.extractMode = mode;
      }

      @Override
      public Iterator<AbstractFileValidator.FileEntry> iterator() {
         return new AbstractFileValidator.ValidatorFile.ValidatorFileIterator();
      }

      public class ValidatorFileIterator implements Iterator<AbstractFileValidator.FileEntry> {
         private long lineNo;

         @Override
         public boolean hasNext() {
            return ValidatorFile.this.scanner.hasNextLine();
         }

         public AbstractFileValidator.FileEntry next() {
            String line = ValidatorFile.this.scanner.nextLine();
            String[] parts = new String[ValidatorFile.this.extractMode.length];

            for (int i = 0; i < ValidatorFile.this.extractMode.length; i++) {
               parts[i] = ValidatorFile.this.extractMode[i].extract(line);
            }

            return AbstractFileValidator.this.new FileEntry(line, parts, this.lineNo++);
         }

         @Override
         public void remove() {
            throw new UnsupportedOperationException();
         }
      }
   }
}
