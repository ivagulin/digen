package pdgf.generator;

import org.apache.log4j.Logger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.io.resources.file.LineAccessFile;
import pdgf.util.math.BijectivePermutation;

public class DictList extends Generator {
   private static final Logger log = Logger.getLogger(Generator.class);
   public static final String NODE_PARSER_unique = "unique";
   public static final String NODE_PARSER_unique_desc = "Specifies if picked lines should be unique. Like taking samples from an urn without replacement";
   public static final String NODE_PARSER_seperator = "separator";
   public static final String NODE_PARSER_count = "size";
   public static final String NODE_PARSER_count_desc = "Number of randomly picked dictionary entries to concatenate. Default 1. Should be used in conjunction with 'separator' to define the delimiter to be used between dictionary entries. Specify the 'unique' parameter if you want to avoid that sometimes the same random line gets chosen when concatenating dictionary entries.";
   public static final String NODE_PARSER_noRng = "disableRng";
   public static final String GENERATOR_DictList_desc = "Randomly (using the specified distribution) picking a line from a specified dictionary file. If disableRng is true than lines from file are correlate with row number of table (10th row in table = value of 10th row in file. With enabled <unique> option you can not choose more distinct lines than available lines in source file (value of <size> must not be greater than available lines in specified file";
   public static final String NODE_PARSER_noRng_desc = "If this is true, picked lines from file correlate with row number of the currently generated row. e.g. Row 1 will pick dictionary entry 1 and in row 2 dictionary entry 2 will be picked.";
   public static final String NODE_PARSER_seperator_description = "Separator string inserted between multiple randomly picked dictionary lines. Standard is a single whitespace ' '. Has only an effect if 'size' is greater 1";
   private boolean disabledRng = false;
   private boolean unique = false;
   private BijectivePermutation permutation;
   private String separator = " ";
   private boolean multipleChoices;
   private int count = 0;
   private LineAccessFile dictFile;
   private long dictFile_lineCount;
   private StringBuilder textBuffer;

   public DictList() throws ConfigurationException {
      super(
         "Randomly (using the specified distribution) picking a line from a specified dictionary file. If disableRng is true than lines from file are correlate with row number of table (10th row in table = value of 10th row in file. With enabled <unique> option you can not choose more distinct lines than available lines in source file (value of <size> must not be greater than available lines in specified file"
      );
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.multipleChoices = this.count > 1;
      if (this.multipleChoices && this.disabledRng) {
         this.error(" does not allow <disableRng> to be true while <size> is > 1");
      }

      this.dictFile = this.getFile();
      this.dictFile_lineCount = this.dictFile.getLineCount();
      if (this.count > this.dictFile_lineCount) {
         this.error(
            "size was set to: "
               + this.count
               + " which is greater than the number of available lines ("
               + this.dictFile.getLineCount()
               + ")in File: "
               + this.dictFile.getFileName()
               + ". With enabled unique option you can not choose more distinct lines then available lines in source file."
         );
      }

      long fieldSize = this.getParentField().getSize();
      if (fieldSize != -2147483648L && fieldSize > 0L && fieldSize < 2147483647L) {
         this.textBuffer = new StringBuilder((int)fieldSize);
      } else {
         this.textBuffer = new StringBuilder();
      }

      if (this.unique) {
         this.permutation = BijectivePermutation.newInstance(this.dictFile_lineCount, this.getRNG());
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      if (this.multipleChoices) {
         StringBuilder textBuffer = this.textBuffer;
         LineAccessFile dictFile = this.dictFile;
         long dictFile_lineCount = this.dictFile_lineCount;
         String separator = this.separator;
         textBuffer.setLength(0);
         if (this.unique) {
            BijectivePermutation permutation = this.permutation;
            long offset = permutation.getPermutation(generationContext.getID() % dictFile_lineCount);
            long i = 0L;

            while (true) {
               textBuffer.append(dictFile.getLine(permutation.getPermutation((offset + i) % dictFile_lineCount)));
               if (i == this.count) {
                  break;
               }

               textBuffer.append(separator);
               i++;
            }
         } else {
            for (long i = 0L; i < this.count; i++) {
               textBuffer.append(dictFile.getLine(this.getRandomLineNumber(rng, generationContext, dictFile_lineCount)));
               if (i == this.count) {
                  break;
               }

               textBuffer.append(separator);
            }
         }

         currentFieldValue.setValue(textBuffer.toString());
      } else {
         currentFieldValue.setValue(this.dictFile.getLine(this.getRandomLineNumber(rng, generationContext, this.dictFile_lineCount)));
      }
   }

   private long getRandomLineNumber(AbstractPDGFRandom rng, GenerationContext gc, long maxValue) {
      return this.disabledRng ? gc.getID() % maxValue : this.getRandomSample(0L, maxValue - 1L, rng);
   }

   public void setRngDisabled(boolean disabledRng) {
      this.disabledRng = disabledRng;
   }

   public boolean getRngIsDisabled() {
      return this.disabledRng;
   }

   public void setUnique(boolean unique) {
      this.unique = unique;
   }

   public boolean isUnique() {
      return this.unique;
   }

   public void setSeperator(String seperator) {
      this.separator = seperator;
   }

   public String getSeperator() {
      return this.separator;
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setDistributionRequired(false);
      this.setFilesRequired(1);
      this.addNodeParser(
         new StringParser(
            false,
            true,
            "separator",
            "Separator string inserted between multiple randomly picked dictionary lines. Standard is a single whitespace ' '. Has only an effect if 'size' is greater 1",
            this
         ) {
            @Override
            public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
               DictList.this.separator = value;
            }
         }
      );
      this.addNodeParser(
         new LongParser(
            1L,
            2147483647L,
            false,
            true,
            "size",
            "Number of randomly picked dictionary entries to concatenate. Default 1. Should be used in conjunction with 'separator' to define the delimiter to be used between dictionary entries. Specify the 'unique' parameter if you want to avoid that sometimes the same random line gets chosen when concatenating dictionary entries.",
            this
         ) {
            @Override
            public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
               DictList.this.count = (int)theParsedValue;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(false, true, "unique", "Specifies if picked lines should be unique. Like taking samples from an urn without replacement", this) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               DictList.this.unique = value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "disableRng",
            "If this is true, picked lines from file correlate with row number of the currently generated row. e.g. Row 1 will pick dictionary entry 1 and in row 2 dictionary entry 2 will be picked.",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               DictList.this.disabledRng = value;
            }
         }
      );
   }
}
