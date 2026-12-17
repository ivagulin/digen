package pdgf.output;

import java.util.Arrays;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.util.StaticHelper;
import pdgf.util.caching.AppendableCache;

public class CSVRowOutput extends FileOutputSkeleton {
   private static final Logger log = Logger.getLogger(CSVRowOutput.class);
   private static final boolean PADDING_DEFAULT = false;
   private static final boolean PADDING_OBJECT_ARRAY_DEFAULT = false;
   private static final boolean QUOTES_ENABLED = false;
   public static final String NODE_PARSER_fieldIDOffset = "fieldIDOffset";
   public static final String NODE_PARSER_fieldIDOffset_desc = " exclude [0,fieldIDOffset[ ids. These ids are not written. ";
   public static final String NODE_PARSER_ExcludedHistoricalFields = "ExcludedHistoricalFields";
   public static final String NODE_PARSER_ExcludedHistoricalFields_desc = "[0-FieldNumber[ wich is excluded when updateID = 0. FieldNumber is the first field to be written to file. updateID can be specified via the <ExcludedHistoricalFields historicalUpdateIDsCount=\"\"> attribute ";
   public static final String NODE_PARSER_delimiterAtLineEnd = "delimiterAtLineEnd";
   public static final String NODE_PARSER_padding = "padding";
   public static final String NODE_PARSER_padding_desc = "if true, padds value with whitespace(s) till <field><size> characters are written. Default:false Example <delimiter> is: ;  Let <field name='a'><size>5</size> and <field name='b'><size>6</size>. Values a='foo', b='bar'. Output will be: 'foo  ;bar   ;'";
   public static final String NODE_PARSER_paddingObjectArray = "paddingObjectArray";
   public static final String NODE_PARSER_paddingObjectArray_desc = "if this is true and <padding> is also true, Object [] are also padded automatically. Default: false";
   private boolean delimiterAtLineEnd = false;
   private static final int PADDING_ARRAY_LENGTH = 4096;
   private static final String NODE_PARSER_quoteStrings = "quoteStrings";
   private static final char QUOTES_DEFAULT_CHAR = '"';
   private static final String NODE_PARSER_quotationCharacter = "quotationCharacter";
   private char[] paddingArray = null;
   private boolean padding = false;
   private boolean doObjectArrayPadding = false;
   private boolean isTextQuoteEnabled = false;
   private char quoteChar = '"';
   private boolean excludeHistoricalFields = false;
   private int excludeHistoricalFieldsID_upIDStart = 0;
   private int excludeHistoricalFieldsID = 0;
   private int fieldIDOffset = 0;

   public CSVRowOutput() throws ConfigurationException {
      super(
         "Takes a RowDataDTO (containing a generated row) and writes this row into a CSV file. This RowOutput does not provide ordering of rows. Rows are written when they arrive form the worker threads. Two or more programm runs may not result in the same output as it conceners ordering of generated rows."
      );
   }

   @Override
   protected void initialize_(int workerCount) {
      if (this.padding) {
         this.paddingArray = new char[4096];
         Arrays.fill(this.paddingArray, ' ');
      }

      this.delimiterAtLineEnd = this.addDelimiter && this.delimiterAtLineEnd;
   }

   @Override
   protected void assembleLine(RowDataDTO rDataDTO, AppendableCache buffer, int threadID) {
      int start;
      if (this.excludeHistoricalFields && this.getCurrentTableUpdateID() < this.excludeHistoricalFieldsID_upIDStart) {
         start = this.excludeHistoricalFieldsID;
      } else {
         start = this.fieldIDOffset;
      }

      int lastFieldValueIndex = rDataDTO.fieldValues.length - 1;
      int i = start;

      while (true) {
         FieldValueDTO fvDTO = rDataDTO.fieldValues[i];
         Object value = fvDTO.getValue();
         boolean addQuotes = this.isTextQuoteEnabled && StaticHelper.needSingleQuote(fvDTO.getSQLType());
         if (addQuotes) {
            buffer.append(this.quoteChar);
         }

         if (value == null && this.padding) {
            this.padd(fvDTO.fieldSize, buffer);
         } else {
            this.writeObject(value, fvDTO, this.padding, buffer);
         }

         if (addQuotes) {
            buffer.append(this.quoteChar);
         }

         if (i == lastFieldValueIndex) {
            if (this.delimiterAtLineEnd) {
               buffer.append(this.delimiter);
            }

            buffer.append(NEW_LINE);
            return;
         }

         if (this.addDelimiter) {
            buffer.append(this.delimiter);
         }

         i++;
      }
   }

   private final void writeObject(Object value, FieldValueDTO fvDTO, boolean padding, AppendableCache buffer) {
      if (padding) {
         if (value == null) {
            this.padd(fvDTO.fieldSize, buffer);
         } else {
            int tmp = buffer.length();
            buffer.append(value);
            this.padd(fvDTO.fieldSize - (buffer.length() - tmp), buffer);
         }
      } else if (value != null) {
         buffer.append(value);
      }
   }

   private final void padd(long padMe, AppendableCache encodingCharLineCache) {
      if (padMe > 0L) {
         if (padMe <= 4096L) {
            encodingCharLineCache.append(this.paddingArray, 0, (int)padMe);
         } else {
            this.bigPadding(padMe, encodingCharLineCache);
         }
      }
   }

   public void bigPadding(long padMe, AppendableCache encodingCharLineCache) {
      int times = (int)(padMe / 4096L);
      int remainder = (int)(padMe % 4096L);

      for (int i = 0; i < times; i++) {
         encodingCharLineCache.append(this.paddingArray);
      }

      encodingCharLineCache.append(this.paddingArray, 0, remainder);
   }

   @Override
   protected void tableChanged_(int tableID, int newTableUpdateID, long firstRowID, boolean fileChanged) {
   }

   @Override
   protected void configParsers_() throws ConfigurationException {
      this.addNodeParser(new CSVRowOutput.ExcludeHistoricalNodeParser(false, true, this));
      this.addNodeParser(new BooleanParser(false, true, "quoteStrings", "Puts quotation marks arround strings. Default quotation mark:\"", this) {
         @Override
         public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
            CSVRowOutput.this.isTextQuoteEnabled = value;
         }
      });
      this.addNodeParser(
         new StringParser<Element>(false, true, "quotationCharacter", "Puts quotation marks arround strings. Default quotation mark:\"", this) {
            @Override
            public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
               if (value.length() > 1) {
                  throw new XmlException("quotationCharacter: " + value + " is to long. Only one character allowed.");
               } else {
                  CSVRowOutput.this.quoteChar = value.charAt(0);
               }
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false, true, "delimiterAtLineEnd", "Put delimiter char also at line end? Values:\t {true | false} Default: " + this.delimiterAtLineEnd, this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               CSVRowOutput.this.delimiterAtLineEnd = value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "padding",
            "if true, padds value with whitespace(s) till <field><size> characters are written. Default:false Example <delimiter> is: ;  Let <field name='a'><size>5</size> and <field name='b'><size>6</size>. Values a='foo', b='bar'. Output will be: 'foo  ;bar   ;'",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               CSVRowOutput.this.padding = value;
            }
         }
      );
      this.addNodeParser(
         new BooleanParser(
            false, true, "paddingObjectArray", "if this is true and <padding> is also true, Object [] are also padded automatically. Default: false", this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               CSVRowOutput.this.doObjectArrayPadding = value;
            }
         }
      );
      this.addNodeParser(new LongParser(1L, 2147483647L, false, true, "fieldIDOffset", " exclude [0,fieldIDOffset[ ids. These ids are not written. ", this) {
         @Override
         public void retrieveParsedValues(long value) throws XmlException, ConfigurationException {
            CSVRowOutput.this.fieldIDOffset = (int)value;
         }
      });
   }

   private class ExcludeHistoricalNodeParser extends AbstractParser<Element> {
      public ExcludeHistoricalNodeParser(boolean isRequired, boolean isUsed, Element csvRowOutput) throws ConfigurationException {
         super(
            isRequired,
            isUsed,
            "ExcludedHistoricalFields",
            csvRowOutput,
            "[0-FieldNumber[ wich is excluded when updateID = 0. FieldNumber is the first field to be written to file. updateID can be specified via the <ExcludedHistoricalFields historicalUpdateIDsCount=\"\"> attribute "
         );
         this.addSubAttrParser(
            new AbstractParser<Element>(false, true, "historicalUpdateIDsCount", csvRowOutput, "") {
               @Override
               protected void parse(Node node) throws XmlException, ConfigurationException {
                  CSVRowOutput.this.excludeHistoricalFieldsID_upIDStart = StaticHelper.getXMLNodeTextContentAsInt(
                     node, 0, Integer.MAX_VALUE, this.getParserParent()
                  );
                  CSVRowOutput.log
                     .debug(XMLUtil.getXmlNodePath(node) + " excludeHistoricalFieldsID_upIDStart:" + CSVRowOutput.this.excludeHistoricalFieldsID_upIDStart);
               }
            }
         );
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = node.getTextContent();
         if (text != null && !text.isEmpty()) {
            CSVRowOutput.this.excludeHistoricalFieldsID = StaticHelper.getXMLNodeTextContentAsInt(node, 0, Integer.MAX_VALUE, this.getParserParent());
            CSVRowOutput.this.excludeHistoricalFields = true;
         } else {
            CSVRowOutput.this.excludeHistoricalFields = false;
            CSVRowOutput.this.excludeHistoricalFieldsID = 0;
         }
      }
   }
}
