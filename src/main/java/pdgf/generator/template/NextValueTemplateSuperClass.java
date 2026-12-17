package pdgf.generator.template;

import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public abstract class NextValueTemplateSuperClass {
   protected Generator parent;

   public void initialize(Generator parent) {
      this.parent = parent;
   }

   public FieldValueDTO generator(int idx, AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO currentFieldValue) throws Exception {
      this.parent.runSubGenerator(idx, rng, gc, currentFieldValue);
      return currentFieldValue;
   }
}
