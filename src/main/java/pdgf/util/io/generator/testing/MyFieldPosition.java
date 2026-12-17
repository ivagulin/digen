package pdgf.util.io.generator.testing;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.text.FieldPosition;
import javassist.CannotCompileException;
import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtConstructor;
import javassist.CtField;
import javassist.NotFoundException;

public class MyFieldPosition extends FieldPosition {
   public MyFieldPosition() {
      super(0);
   }

   public static void main(String[] args) throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException, NoSuchMethodException, SecurityException, NoSuchFieldException {
      CtClass c = ClassPool.getDefault().get("java.text.Format.FieldDelegate");
      c.setName("pdgf.util.format.DontCareFieldPosition");
      c.setModifiers(1);
      System.out.println("CT class fields");

      for (CtField field : c.getFields()) {
         System.out.println(field);
      }

      CtField f = c.getField("INSTANCE");
      System.out.println(f.getFieldInfo());
      System.out.println("CT class CtConstructor");

      for (CtConstructor con : c.getDeclaredConstructors()) {
         con.setModifiers(1);
         System.out.println("con " + con);
      }

      Class z = c.toClass();
      System.out.println("class constructors:");

      for (Constructor con : z.getConstructors()) {
         System.out.println(con.toGenericString());
      }

      System.out.println("class fields:");

      for (Field field : z.getFields()) {
         System.out.println(field);
      }

      Object o = z.newInstance();
      System.out.println(z.toString());
   }
}
