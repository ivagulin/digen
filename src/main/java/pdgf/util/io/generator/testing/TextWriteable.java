package pdgf.util.io.generator.testing;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import javassist.CannotCompileException;
import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtField;
import javassist.NotFoundException;
import javassist.compiler.CompileError;

public class TextWriteable {
   public static void main(String[] args) throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException, IOException, NoSuchMethodException, SecurityException, IllegalArgumentException, InvocationTargetException, CompileError {
      ClassPool pool = ClassPool.getDefault();
      CtClass sbClass = pool.get(StringBuilder.class.getName());
      System.out.println("Fields:");
      CtField fcount = sbClass.getField("count");
   }
}
