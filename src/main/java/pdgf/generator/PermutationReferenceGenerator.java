package pdgf.generator;

import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.UpdateBlackBox;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.seeding.SeedingStrategy;
import pdgf.core.dbSchema.Reference;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.BooleanParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.math.BijectivePermutation;

public class PermutationReferenceGenerator extends DefaultReferenceGenerator {
   private static final String NODE_PARSER_overrideBoundsCheck = "overrideBoundsCheck";
   private boolean boundsCheckEnabled = true;
   private BijectivePermutation[] permutations = null;
   private Reference reference = null;
   private UpdateBlackBox refUpdateBB;
   private boolean refTableIsIncrementalUpdate;

   public PermutationReferenceGenerator() throws ConfigurationException {
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      super.initialize(workers);
      this.reference = super.getReference();
      this.refTableIsIncrementalUpdate = this.reference.getRefTable().isIncrementalUpdate();
      this.refUpdateBB = this.reference.getRefTable().getUpdateBlackBox();
      if (this.getProject().isClone()) {
         PermutationReferenceGenerator that = (PermutationReferenceGenerator)this.getCloneSource();
         this.permutations = that.permutations;
      } else {
         SeedingStrategy seedStrat = this.getProject().getSeedingStrategy();
         int fieldID = this.getParentField().getFieldID();
         int tableID = this.getParentField().getParent().getTableID();
         AbstractPDGFRandom permuationRNG = this.getNewElementRng(0L);
         BijectivePermutation[] tmp;
         if (this.refTableIsIncrementalUpdate) {
            tmp = new BijectivePermutation[this.refUpdateBB.getLastUpdateID()];

            for (int i = 0; i < tmp.length; i++) {
               permuationRNG.setSeed(seedStrat.getUpdateSeed(i, fieldID, tableID));
               tmp[i] = BijectivePermutation.newInstance(this.refUpdateBB.getExistingIDsCount(i), permuationRNG);
            }
         } else {
            permuationRNG.setSeed(seedStrat.getUpdateSeed(0, fieldID, tableID));
            tmp = new BijectivePermutation[]{BijectivePermutation.newInstance(this.reference.getRefTableMaxID(0) - 1L, permuationRNG)};
         }

         this.permutations = tmp;
      }
   }

   @Override
   protected long getRandomIDForReference(AbstractPDGFRandom rng, GenerationContext generationContext, int updateID) throws XmlException {
      long curRow = generationContext.getCurRow();
      if (this.boundsCheckEnabled) {
         this.boundariesCheck(generationContext, updateID, curRow, this.reference.getRefTableMaxID(updateID));
      }

      long choosenID;
      if (this.refTableIsIncrementalUpdate) {
         choosenID = this.refUpdateBB.getExistingID(this.permutations[updateID].getPermutation(curRow), updateID);
      } else {
         choosenID = this.permutations[0].getPermutation(curRow);
      }

      return choosenID;
   }

   private void boundariesCheck(GenerationContext generationContext, int updateID, long curRow, long existingIdsCountInUpdate) throws XmlException {
      if (curRow > existingIdsCountInUpdate) {
         this.boundariesCheckError(generationContext, updateID, curRow, existingIdsCountInUpdate);
      }
   }

   private void boundariesCheckError(GenerationContext generationContext, int updateID, long curRow, long existingIdsCountInUpdate) throws XmlException {
      this.error(
         "Permutation exhausted!. The source table has not enought unique ID's in update to do a sampling without replacement. To override this check add a <overrideBoundsCheck>1</overrideBoundsCheck> node.\nrefTable: "
            + this.reference.getRefTable().getName()
            + "\nCurRow: "
            + curRow
            + "\nrefTableExistingID's: "
            + existingIdsCountInUpdate
            + "\nprovided updateID: "
            + updateID
            + " gc.upID: "
            + generationContext.getUpdateID()
      );
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      super.initStage0_configParsers();
      this.addNodeParser(
         new BooleanParser(
            false,
            true,
            "overrideBoundsCheck",
            "disables check, if to much unique samples are requeste form this permuation based reference generator. If the permuations 'wraps' an error is thrown.",
            this
         ) {
            @Override
            public void retrieveParsedValues(boolean value) throws XmlException, ConfigurationException {
               PermutationReferenceGenerator.this.boundsCheckEnabled = value;
            }
         }
      );
   }
}
