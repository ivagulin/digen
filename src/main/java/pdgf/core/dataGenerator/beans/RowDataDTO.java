package pdgf.core.dataGenerator.beans;

import pdgf.util.StaticHelper;

public class RowDataDTO implements Cloneable {
   public FieldValueDTO[] fieldValues;
   public long row = 0L;
   private Update update;

   public FieldValueDTO[] fwDto() {
      return this.fieldValues;
   }

   public FieldValueDTO getFieldValue(String name) {
      for (FieldValueDTO f : this.fieldValues) {
         if (f.getField().getName().equals(name)) {
            return f;
         }
      }

      return null;
   }

   public void setRow(long currentRowID) {
      this.row = currentRowID;
   }

   public long getRow() {
      return this.row;
   }

   public FieldValueDTO[] getFieldValuesList() {
      return this.fieldValues;
   }

   public RowDataDTO clone() throws CloneNotSupportedException {
      RowDataDTO clone = (RowDataDTO)super.clone();
      FieldValueDTO[] fieldClones = new FieldValueDTO[this.fieldValues.length];

      for (int i = 0; i < fieldClones.length; i++) {
         fieldClones[i] = this.fieldValues[i].clone();
      }

      clone.fieldValues = fieldClones;
      return clone;
   }

   public void set(long currentRowID, FieldValueDTO[] fieldValues) {
      this.row = currentRowID;
      this.fieldValues = fieldValues;
   }

   public void set(long currentRowID, FieldValueDTO[] fieldValues2, Update currentUpdate) {
      this.row = currentRowID;
      this.fieldValues = fieldValues2;
      this.update = currentUpdate;
   }

   public void setUpdate(Update update) {
      this.update = update;
   }

   public Update getUpdate() {
      return this.update;
   }

   public void set(long workUnitRowStart, Update currentUpdate) {
      this.row = workUnitRowStart;
      this.update = currentUpdate;
   }

   @Override
   public String toString() {
      return RowDataDTO.class.getSimpleName()
         + ""
         + StaticHelper.d("teHz9pqSaNEdVlJq1GQL")
         + ""
         + this.row
         + ""
         + StaticHelper.d("prYmDAF0urTn")
         + ""
         + this.update;
   }

   public void reset() {
      this.row = -2147483648L;
      this.update = null;
   }
}
