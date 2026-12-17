package pdgf.core.dbSchema;

import java.sql.Types;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.NumberUtils;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.AbstractParser;
import pdgf.core.parser.BooleanParser;
import pdgf.core.parser.DoubleParser;
import pdgf.core.parser.GeneratorNodeParser;
import pdgf.core.parser.LongParser;
import pdgf.plugin.Generator;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;

public class Field extends Element<Table> implements Cloneable {
   public static final String NODE_PARSER_field_desc = "" + StaticHelper.d("MbQItqJQySPEJtnDAke+VEC/RoWNnx1flKejJtMa/nE8q9f0Pths1ORmJpztY2coPBOc") + "";
   private static final Logger log = Logger.getLogger(Field.class);
   public static final String Node_PARSER_field = "" + StaticHelper.d("IsaoxwSDGwvu546Sfg==") + "";
   public static final String NODE_PARSER_null = "" + StaticHelper.d("8mabvdnSVnAjJaje") + "";
   public static final String ATTR_PARSER_unique = "" + StaticHelper.d("bp39sbM+iy3rf+CydBY=") + "";
   public static final String ATTR_PARSER_primary = "" + StaticHelper.d("PWUwBsrL19ZPnKSCVejC") + "";
   public static final String ATTR_PARSER_size = "" + StaticHelper.d("Yd2CHQpG79tizYdH") + "";
   public static final String ATTR_PARSER_type = "" + StaticHelper.d("uLruIECP/nFO8qcN") + "";
   private static final String NODE_PARSER_updatePercentage = "" + StaticHelper.d("A3Ts4+KzTyKyjdNQ1On0lZ+LcFC+LqQA") + "";
   public static final String NODE_PARSER_updatePercentage_desc = ""
      + StaticHelper.d("WX+2YWIpGe4UxP3PMfGbCF6oDiYQ5Wk2AGm5yfSA1zxulnZQVPZ5UzCA3bPKODrll8piO4VSF+gUFMY3/xGirBUT2Q==")
      + "";
   public static final String ATTR_PARSER_size_DESC = ""
      + StaticHelper.d(
         "fr/sBmfQmzIB7GBt3jZezZUs7ZtBZpBaC2GcJ+tQjOkPvgTQre0vFZCBwLB3f13acBEgWZIhrNfmiMHxXPUGvvB/rHjxkKjg8bEh2UUTPQOmgCimoFZNdHK87nkJsQFdsfXSz341Iffk8rbcxn+gW4s8T7e/czsCm3MecvdQ/HiH5431zPjjAenDrrcKILL4gueOmhft9xKjZAhn1fZ+7FVI0B+5QK3R9dufu6CmF/xxUyoBtkQfNcO7sPVv6ZG3VK5m2octoLtghUWLlksTruo8ZBjaHa7KXCqpu5wUCfTfejCnfxjg/2kB+UwrJEsmouX0HphukjU9g1CKS57caCpfWFfpKYSjl2TLAavbIoOpsECNaRBZswzw4nLBbeTS1XXPf5GUR7RWZQGAvWcxP8ShUZijDPdqbA/virFQ3U7guzfl5U6dRLiINHqWB7TQZMhbOUgAdENF+CP86Q/EpfqkVISAEO4ARxXqeA=="
      )
      + "";
   public static final String ATTR_PARSER_unique_desc = ""
      + StaticHelper.d(
         "VY4TUqspoTcoqkNTrWmE7pQIX2jDJ9/EXm/uTvsQVHke/VJN6x6mdpzCnslTpi4dhd1uGXpMDn3pnDVse5y/FhQFh7pE+zUipmdO8tAaDtIsqES9ca+JE/oF2oI1h+gGztNWwnxS1OItsRP51Xo5ujh+jHmXYqGeEhzakjS84bkEL+0+afeiiw=="
      )
      + "";
   public static final String ATTR_PARSER_type_desc = ""
      + StaticHelper.d(
         "HH0sgdzL9FhJ8anBid9NoeOukAXknWMKORzXu/Frr/4LVBIA9PdkLc0hoJk8wY6YtHcoTmWbbzi5yv/SpQl88SnW9eLp5qG2lgOM40I5P3cWqeGGxsmcINwWZ3QOznbr6ANf5/+ff3TAiJyATOSN9o9K1UZYjs2vxAlHPZqYhTASvL7uFQ=="
      )
      + "";
   public static final String ATTR_PARSER_primary_desc = ""
      + StaticHelper.d(
         "UXVteIqPF6HScnhOM+F8/wYkSkP8VJhW76r0Llll+DP7nmS0aHWpmLu/7VY15tILZwSWyh42gw44lfCsbmc+UAlUOlzFYt/Ue4ryVImYcKlgDLDf7LkZiqv4hXq4PI07AVv9rbR3GYtPuFlkP5/283oQbzya3qmaKpH1ufqHE+G/AGfQ3CJyaP8="
      )
      + "";
   private int fieldID;
   private int parentTableID;
   private String type;
   private int typeAsInt;
   private boolean unique = false;
   private boolean primary = false;
   private int nullChance = 0;
   private Generator generator;
   private double updatePercentage = Constants.DEFAULT_FIELD_UPDATE_PERCENTAGE;
   private int hashCode;
   private int size;

   public Field(String type, int size) throws ConfigurationException {
      this(null);
      Integer type_tmp = StaticHelper.getSQLType(type);
      if (type_tmp == null) {
         try {
            this.error("" + StaticHelper.d("Ig4dwYlpnFUKng==") + "" + type + "" + StaticHelper.d("kp/QC5MAi/03TFiEO/4em17+hSDcXiu/GsgHgYqHDQSbpA==") + "");
         } catch (XmlException var5) {
            throw new ConfigurationException(var5);
         }
      } else {
         this.typeAsInt = type_tmp;
      }

      this.size = size;
   }

   public Field() throws ConfigurationException {
      this(null);
   }

   public Field(Table t) throws ConfigurationException {
      super(Node_PARSER_field, NODE_PARSER_field_desc, t);
   }

   @Override
   public void initStage2_NodeRelations() throws XmlException, ConfigurationException {
      super.initStage2_NodeRelations();
      this.parentTableID = this.getParent().getTableID();
      this.hashCode = NumberUtils.pack((short)this.parentTableID, (short)this.fieldID);
   }

   @Override
   public void initStage7_SuperclassInitialize(int workers) throws ConfigurationException, XmlException {
      if (this.getSize() < 0) {
         this.size = 0;
      }

      if (this.primary && this.nullChance > 0) {
         throw new XmlException(
            this.getNodeInfo()
               + ""
               + StaticHelper.d("ESHk7N9ITNA/zA==")
               + ""
               + ATTR_PARSER_primary
               + ""
               + StaticHelper.d("jDBldoc0QU7VZcCy/kW8e4SqOupLuBA=")
               + ""
               + NODE_PARSER_null
               + ""
               + StaticHelper.d("InQCVykwCRphEXf5drvFIc5OQCiP/YvjVjdYVpWsQ9QA1zLFYg8YGoX4hMAw5jq4/nW7u+qXos6zBw1ZZ+s=")
               + ""
         );
      }
   }

   public int getSize() {
      return this.size;
   }

   public void setSize(int size) {
      this.size = size;
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }

   @Override
   public Long getSeed() {
      return this.seed == null ? this.getProject().getSeedingStrategy().getFieldSeed(this.fieldID, this.parentTableID) : this.seed;
   }

   public String getType() {
      return this.type;
   }

   public int getTypeID() {
      return this.typeAsInt;
   }

   public boolean isUnique() {
      return this.unique;
   }

   public void setUnique(boolean unique) {
      this.unique = unique;
   }

   public boolean isPrimary() {
      return this.primary;
   }

   public void setPrimary(boolean primary) {
      this.primary = primary;
   }

   public double getUpdatePercentage() {
      return this.updatePercentage;
   }

   public FieldValueDTO getNewFieldValueDTO() {
      return new FieldValueDTO(this.typeAsInt, this);
   }

   public void setNullChance(int nullChance) {
      this.nullChance = nullChance;
   }

   public int getNullChance() {
      return this.nullChance;
   }

   public void setFieldID(int j) {
      this.fieldID = j;
   }

   public int getFieldID() {
      return this.fieldID;
   }

   public int getParentTableID() {
      return this.parentTableID;
   }

   public void setUpdatePct(double i) {
      this.updatePercentage = i;
   }

   public Generator getGenerator() {
      return this.generator;
   }

   @Override
   public int hashCode() {
      return this.hashCode;
   }

   @Override
   public boolean equals(Object obj) {
      if (!(obj instanceof Field)) {
         return false;
      } else {
         Field f = (Field)obj;
         return f.parentTableID == this.parentTableID && f.fieldID == this.fieldID;
      }
   }

   @Override
   protected void initStage0_configParsers_() throws ConfigurationException {
      this.getNodeParser(NODE_PARSER_rng).setRequired(false).setUsed(true);
      this.getNodeParser(NODE_PARSER_seed).setRequired(false).setUsed(true);
      this.addAttrParser(new Field.TypeNodeParser(true, true, this));
      this.addAttrParser(new BooleanParser(false, true, ATTR_PARSER_primary, ATTR_PARSER_primary_desc, this) {
         @Override
         public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
            Field.this.primary = theParsedValue;
         }
      });
      this.addAttrParser(new BooleanParser(false, true, ATTR_PARSER_unique, ATTR_PARSER_unique_desc, this) {
         @Override
         public void retrieveParsedValues(boolean theParsedValue) throws XmlException, ConfigurationException {
            Field.this.primary = theParsedValue;
         }
      });
      this.addAttrParser(new LongParser(0L, 2147483647L, false, true, ATTR_PARSER_size, ATTR_PARSER_size_DESC, this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            Field.this.setSize((int)theParsedValue);
         }
      });
      this.addAttrParser(
         new DoubleParser(0.0, 100.0, false, true, NODE_PARSER_updatePercentage, NODE_PARSER_updatePercentage_desc, this) {
            @Override
            public void retrieveParsedValues(double value) throws XmlException, ConfigurationException {
               Field.this.updatePercentage = value;
               if (!(Field.this.updatePercentage <= 100.0) || !(Field.this.updatePercentage >= 0.0)) {
                  this.error(
                     Field.NODE_PARSER_updatePercentage
                        + ""
                        + StaticHelper.d("dzfwQ56E1ZCU2+lf")
                        + ""
                        + Field.this.updatePercentage
                        + ""
                        + StaticHelper.d("vI2fHC5pGVQNSJl6kfYqaaP6OLkOcB/NO/i40mmKIjZC")
                        + ""
                  );
               }
            }
         }
      );
      this.addNodeParser(
         new GeneratorNodeParser<Field>(1, 1, true, this) {
            @Override
            public void retrieveGenerators(Generator[] array) throws XmlException {
               if (array == null || array.length > 1) {
                  this.error(
                     ""
                        + StaticHelper.d(
                           "d5zPllem2pEHpQ8l+n59hBV7amyjgYykOSqN93deNviNP7HF+Wb1JVdCdjye38VcLsxb0vPXCX+B7TU0wHiU3cLBoYsrWb9xUpGHx6vdBqWRhLadFCH49kGUprF1Wc9XKcRcvff7ezTMlXyLWkItSR544InYmeu624SB7YMW69tLGgYnB/ti"
                        )
                        + ""
                        + "gen"
                        + ""
                        + StaticHelper.d("fIK3g/m4m7aNs+Oft4Y=")
                        + ""
                  );
               }

               Field.this.generator = array[0];
            }
         }
      );
   }

   private class TypeNodeParser extends AbstractParser<Field> {
      public TypeNodeParser(boolean required, boolean used, Field parent) throws ConfigurationException {
         super(required, used, Field.ATTR_PARSER_type, parent, Field.ATTR_PARSER_type_desc);
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String nodeText = null;
         if (node != null && (nodeText = node.getTextContent()) != null && !nodeText.isEmpty()) {
            Field.this.type = nodeText;
            Integer type_tmp = StaticHelper.getSQLType(Field.this.type);
            if (type_tmp == null) {
               this.error(
                  node,
                  "" + StaticHelper.d("XceobqleCOIPjg==") + "" + Field.this.type + "" + StaticHelper.d("9LWiyTflLa/L6/34JXwU/FOJOsst1gG3jVHZ3TpBuRPM") + ""
               );
            } else {
               Field.this.typeAsInt = type_tmp;
            }
         } else {
            this.error(
               node,
               ""
                  + StaticHelper.d("Zq7BFYMYAvlJ371Kmf5AHTQZYJea58p3U5u/GTAPXkCrcF1in1A=")
                  + ""
                  + this.getName()
                  + ""
                  + StaticHelper.d("e+rmP+CsN+SnpLWeuskTb3iyPbyOz1MM77YpfSqWH2qozg==")
                  + ""
                  + this.getName()
                  + ""
                  + StaticHelper.d("Qo8f8A7S67ZBRw==")
                  + ""
            );
         }
      }

      @Override
      public String[] getAllowedValues() {
         java.lang.reflect.Field[] fields = Types.class.getFields();
         java.lang.reflect.Field firstfield = null;

         try {
            firstfield = Types.class.getField("" + StaticHelper.d("i7D4mGtzinkTkK+2ZXND") + "");
         } catch (NoSuchFieldException var9) {
         } catch (SecurityException var10) {
         }

         int pos = 0;
         String[] result = new String[fields.length];
         if (firstfield != null) {
            result[pos++] = firstfield.getName();
         }

         for (java.lang.reflect.Field field : fields) {
            if (firstfield == null || !field.getName().equals(firstfield.getName())) {
               result[pos++] = field.getName();
            }
         }

         return result;
      }
   }
}
