package pdgf.core.dbSchema;

import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.dataGenerator.beans.Update;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;

public interface Reference {
   void getIntraTupelReference(GenerationContext var1, FieldValueDTO var2);

   FieldValueDTO getReferencedValue(long var1, int var3, GenerationContext var4);

   GenerationContext getReferencedValue(long var1, int var3, GenerationContext var4, FieldValueDTO var5);

   GenerationContext getReferencedValue(long var1, int var3, GenerationContext var4, FieldValueDTO var5, Update var6);

   Field getRefField();

   Table getRefTable();

   String getRefTableName();

   boolean getRefTableIsIncrementalUpdateTable();

   String getRefFieldName();

   long getRandomExistingID(AbstractPDGFRandom var1, int var2);

   long getRefTableMaxID(int var1);

   int getRefTableID();

   boolean isIntraTupelReference();

   Generator getReferencedGenerator();

   Generator.LastValueCache getLastValueCacheOfGenByID();
}
