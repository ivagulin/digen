package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.GenerationException;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class UpdateActionTypeGenerator extends Generator {
   private static final String NOT_AFFECTED = "NOT_AFFECTED";
   private static final String HISTORICAL = "HISTORICAL";
   private String NEW = "NEW";
   private String DELETE = "DELETE";
   private String CHANGE = "CHANGE";
   private static final String NODE_PARSER_new = "newName";
   private static final String NODE_PARSER_change = "changeName";
   private static final String NODE_PARSER_delete = "deleteName";
   private static final String NODE_PARSER_new_desc = "newName";
   private static final String NODE_PARSER_change_desc = "changeName";
   private static final String NODE_PARSER_delete_desc = "deleteName";

   public UpdateActionTypeGenerator() throws ConfigurationException {
      super("Simple Action type generator.");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) {
      UpdateBlackBox.ACTION action = generationContext.getUpdate().getAction();
      switch (action) {
         case ACTION_CHANGE:
            currentFieldValue.setBothValues(this.CHANGE, action);
            break;
         case ACTION_DELETE:
            currentFieldValue.setBothValues(this.DELETE, action);
            break;
         case ACTION_NEW:
            currentFieldValue.setBothValues(this.NEW, action);
            break;
         case NOT_AFFECTED:
            currentFieldValue.setBothValues("NOT_AFFECTED", action);
            break;
         default:
            throw new GenerationException(
               "Developer exception! Unhandled update ACTION enum switch case: '" + action.name() + "' check UpdateBlackBox.ACTION enum for new values."
            );
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new StringParser(false, true, "newName", "newName", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            UpdateActionTypeGenerator.this.NEW = value;
         }
      });
      this.addNodeParser(new StringParser(false, true, "changeName", "changeName", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            UpdateActionTypeGenerator.this.CHANGE = value;
         }
      });
      this.addNodeParser(new StringParser(false, true, "deleteName", "deleteName", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            UpdateActionTypeGenerator.this.DELETE = value;
         }
      });
   }
}
