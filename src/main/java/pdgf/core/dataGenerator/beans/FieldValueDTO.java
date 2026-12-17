package pdgf.core.dataGenerator.beans;

import pdgf.core.dbSchema.Field;
import pdgf.util.StaticHelper;

public final class FieldValueDTO implements Cloneable {
   public Object value = null;
   public Object plainValue = null;
   public long fieldSize;
   private int type;
   private Field field = null;
   private int updateIDUpdate = 0;
   private int updateIDField = 0;
   public static final String nullString = "" + StaticHelper.d("hub/3AmyP9Q=") + "";

   public FieldValueDTO() {
   }

   public FieldValueDTO(int type, Field field) {
      this.type = type;
      this.field = field;
      this.fieldSize = field.getSize();
   }

   public int getSQLType() {
      return this.type;
   }

   public void setSQLType(int type) {
      this.type = type;
   }

   public Field getField() {
      return this.field;
   }

   public Object getValue() {
      return this.value;
   }

   public void setValue(Object value) {
      this.value = value;
   }

   public void setPlainValue(Object plainValue) {
      this.plainValue = plainValue;
   }

   public Object getPlainValue() {
      return this.plainValue;
   }

   public void setBothValues(Object value) {
      this.value = value;
      this.plainValue = value;
   }

   public void setBothValues(Object value, Object plainValue) {
      this.value = value;
      this.plainValue = plainValue;
   }

   public void setValues(FieldValueDTO fvDTO) {
      this.value = fvDTO.value;
      this.plainValue = fvDTO.plainValue;
   }

   public void setUpdateInfo(int updateIDUpdate, int updateIDField) {
      this.updateIDUpdate = updateIDUpdate;
      this.updateIDField = updateIDField;
   }

   public void setUpdateIDUpdate(int updateIDUpdate) {
      this.updateIDUpdate = updateIDUpdate;
   }

   public int getUpdateIDUpdate() {
      return this.updateIDUpdate;
   }

   public void setUpdateIDField(int updateIDField) {
      this.updateIDField = updateIDField;
   }

   public int getUpdateIDField() {
      return this.updateIDField;
   }

   public boolean changedThisUpdate() {
      return this.updateIDField == this.updateIDUpdate;
   }

   public long getLongValue() {
      return this.plainValue != null ? getLongValue(this.plainValue) : getLongValue(this.value);
   }

   private static long getLongValue(Object plainValue2) {
      if (plainValue2 instanceof Number) {
         return ((Number)plainValue2).longValue();
      } else {
         throw new NumberFormatException("" + StaticHelper.d("MC+ZQNrNB+o7oH3yGDcn/1n8x5PGkdr9/gD0Y6jl4Q==") + "" + plainValue2);
      }
   }

   public int getIntValue() {
      return this.plainValue != null ? getIntValue(this.plainValue) : getIntValue(this.value);
   }

   private static int getIntValue(Object plainValue2) {
      if (plainValue2 instanceof Number) {
         return ((Number)plainValue2).intValue();
      } else {
         throw new NumberFormatException("" + StaticHelper.d("eJHlOlq5qDO2jWjA7biquZLEWE8NqIpM/GkGBbpFtw==") + "" + plainValue2);
      }
   }

   public double getDoubleValue() {
      return this.plainValue != null ? getDoubleValue(this.plainValue) : getDoubleValue(this.value);
   }

   private static double getDoubleValue(Object plainValue2) {
      if (plainValue2 instanceof Number) {
         return ((Number)plainValue2).doubleValue();
      } else {
         throw new NumberFormatException("" + StaticHelper.d("CQdxTRoW1xQQo5VZN51j9uzo7RLsDSRlQov1FmFWQg==") + "" + plainValue2);
      }
   }

   public void reset() {
      this.value = null;
      this.plainValue = null;
   }

   public FieldValueDTO clone() throws CloneNotSupportedException {
      return (FieldValueDTO)super.clone();
   }

   @Override
   public String toString() {
      return this.value == null ? nullString : this.value.toString();
   }
}
