package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dbSchema.Reference;
import pdgf.core.dbSchema.ReferenceIMPL;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public class EmailGenerator extends Generator {
   private static final String lastnameReferenceID = "lastname";
   private static final String firstnameReferenceID = "firstname";
   private Reference lastnameReference;
   private Reference firstnameReference;

   public EmailGenerator() throws ConfigurationException {
      super("Generates Mail adresses from the name fields");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      this.lastnameReference = this.getReference("lastname");
      this.firstnameReference = this.getReference("firstname");
      if (this.lastnameReference == null) {
         this.error(
            "Reference with id lastname is missing. Expected: <" + ReferenceIMPL.NODE_PARSER_reference + " " + ATTRIBUTE_PARSER_ID + "=\"" + "lastname" + "\">"
         );
      }

      if (this.firstnameReference == null) {
         this.error(
            "Reference with id "
               + this.firstnameReference
               + " is missing. Expected: <"
               + ReferenceIMPL.NODE_PARSER_reference
               + " "
               + ATTRIBUTE_PARSER_ID
               + "=\""
               + this.firstnameReference
               + "\">"
         );
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      StringBuilder mailadress = new StringBuilder();
      long gcID = gc.getID();
      int gcUpID = gc.getUpdateID();
      mailadress.append(this.firstnameReference.getReferencedValue(gcID, gcUpID, gc).toString().trim());
      mailadress.append('.');
      mailadress.append(this.lastnameReference.getReferencedValue(gcID, gcUpID, gc).toString().trim());
      mailadress.append('@');
      mailadress.append(this.getFile().getLine((int)this.getRandomSample(0L, this.getFile().getLineCount() - 1L, rng)));
      currentFieldValue.setValue(mailadress.toString());
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setFilesRequired(1);
      this.setReferencesUsed(2, 2);
   }
}
