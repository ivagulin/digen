package pdgf.output;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.generator.ForGenerator;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.CustomEncodingAppendableCache;
import pdgf.util.random.PdgfDefaultRandom;

public class MultiLineOutput extends AbstractMultiLineOutput {
   private boolean interleaveMultilines = false;
   private int multilineFieldId;
   private long tableSeed;

   public MultiLineOutput() throws ConfigurationException {
      super(
         "If you used a"
            + ForGenerator.class.getName()
            + " or a similar construct generating an List<Object> of values per field and row, this output will split and replicate this single line into multiple lines. Example: Original Line: {1,2,{A,B,C},3,{D,E,F}}  will result in: {1,2,A,3,D}, {1,2,B,3,E}, {1,2,B,3,F}. \nAdditionally this output can interleave the virtual lines in within a batch. Example with batch size 3: \n {1,1,{A,B,C},1,{D,E,F}}\n {2,2,{A,B,C},2,{D,E,F}}\n {3,3,{A,B,C},3,{D,E,F}}\n Will produce 9 virtual lines:\n"
            + "{1,1,A,1,D}\n"
            + "{1,1,B,1,E}\n"
            + "{1,1,C,1,F}\n"
            + "{2,2,A,2,D}\n"
            + "{2,2,B,2,E}\n"
            + "{2,2,C,2,F}\n"
            + "{3,3,A,3,D}\n"
            + "{3,3,B,3,E}\n"
            + "{3,3,C,3,F}\n"
            + "It randomly interleaves the lines (but keeps the order of the sublines):\n"
            + "{3,3,A,3,D}\n"
            + "{3,3,B,3,E}\n"
            + "{2,2,A,2,D}\n"
            + "{1,1,A,1,D}\n"
            + "{1,1,B,1,E}\n"
            + "{2,2,B,2,E}\n"
            + "{2,2,C,2,F}\n"
            + "{1,1,C,1,F}\n"
            + "{3,3,C,3,F}\n"
      );
   }

   @Override
   void assembleMultiLine(RowDataDTO r, CustomEncodingAppendableCache buf, ArrayList<String> lines, int threadID) {
      FieldValueDTO[] fvdtos = r.fieldValues;
      int internalLines = ((List)fvdtos[this.multilineFieldId].getValue()).size();
      char delimiter = this.delimiter;
      int lastFvdtoIdx = fvdtos.length - 1;

      for (int internalLineID = 0; internalLineID < internalLines; internalLineID++) {
         int fieldId = 0;

         while (true) {
            Object val = fvdtos[fieldId].getValue();
            if (val instanceof List) {
               List listVal = (List)val;
               val = listVal.get(internalLineID);
            }

            if (val != null) {
               buf.append(val);
            }

            if (fieldId == lastFvdtoIdx) {
               buf.append(NEW_LINE);
               finishLine(buf, lines);
               break;
            }

            buf.append(delimiter);
            fieldId++;
         }
      }
   }

   @Override
   protected void tableChanged_(int newTableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
      super.tableChanged_(newTableID, newTableUpdateID, firstRowID, fileChanged);
      this.tableSeed = this.getProject().getSeedingStrategy().getUpdateSeed(newTableUpdateID, 0, newTableID);
   }

   @Override
   protected void preFlush(long sortingID, int threadID) {
      if (this.interleaveMultilines) {
         AppendableCache finalCache = this.currentFileWriter.getOutputBuilderCache(sortingID, threadID);
         ArrayList<ArrayList<String>> lineBuffer = this.lineBuffers[threadID];
         int lineBufferBlocks = lineBuffer.size();
         Iterator<String>[] blockOfLines = new Iterator[lineBufferBlocks];

         for (int i = 0; i < lineBufferBlocks; i++) {
            blockOfLines[i] = lineBuffer.get(i).iterator();
         }

         lineBuffer.clear();
         PdgfDefaultRandom r = new PdgfDefaultRandom(SeedingStrategy.getGenericSeed(this.tableSeed, sortingID));
         int remaining = lineBufferBlocks;

         while (remaining > 0) {
            int pos = r.nextInt(remaining);
            Iterator<String> iter = blockOfLines[pos];
            finalCache.append(iter.next());
            if (!iter.hasNext()) {
               swap(blockOfLines, pos, --remaining);
            }
         }
      } else {
         super.preFlush(sortingID, threadID);
      }
   }

   private static <T> void swap(T[] array, int i, int j) {
      T tmp = array[i];
      array[i] = array[j];
      array[j] = tmp;
   }

   @Override
   void postProcessAssembledLines(long sortingID, int threadID, ArrayList<ArrayList<String>> lineBuffer) {
   }

   @Override
   protected void configParsers_() throws ConfigurationException {
      this.addNodeParser(new LongParser<MultiLineOutput>(0L, 2147483647L, true, true, "multilineFieldId", "", this) {
         private static final long serialVersionUID = 1L;

         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            MultiLineOutput.this.multilineFieldId = (int)theParsedValue;
         }
      });
      this.addNodeParser(
         new BooleanParser<MultiLineOutput>(
            false, true, "interleaveMultilines", "interleaves multilines of a batch. (controlled by scheduler batch size)", this
         ) {
            private static final long serialVersionUID = 1L;

            @Override
            public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
               MultiLineOutput.this.interleaveMultilines = theParsedValue;
            }
         }
      );
   }
}
