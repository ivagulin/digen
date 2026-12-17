package pdgf.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HashMap;
import javassist.CannotCompileException;
import javassist.ClassPool;
import javassist.CtClass;
import javassist.CtNewMethod;
import javassist.NotFoundException;

public final class CompileableTemplateFactory {
   private ClassPool pool;
   private long counter = 0L;
   private MessageDigest md;
   private HashMap<String, Class> cache = new HashMap<>();
   private HashMap<String, String[]> cache2 = new HashMap<>();
   private static final CompileableTemplateFactory me = new CompileableTemplateFactory();
   private static final char[] DIGITS_UPPER = new char[]{'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};

   private CompileableTemplateFactory() {
      this.pool = ClassPool.getDefault();

      try {
         this.md = MessageDigest.getInstance("MD5");
      } catch (NoSuchAlgorithmException var2) {
         var2.printStackTrace();
      }
   }

   public static CompileableTemplateFactory instance() {
      return me;
   }

   public synchronized <T> T getTemplateClass(String name, String[] methodsAsString, Class<T> superclass, Class<?>[] interfaces) throws NotFoundException, CannotCompileException, InstantiationException, IllegalAccessException {
      String hash = "JA" + new String(encodeHex(this.getHash(methodsAsString, superclass, interfaces)));
      Class<T> clazz = this.cache.get(hash);
      if (clazz != null) {
         String[] tmp = this.cache2.get(hash);
         if (!Arrays.equals((Object[])methodsAsString, (Object[])tmp)) {
            System.err.println("### Class pool cache HASH COLLISON###");
            System.err.println(Arrays.toString((Object[])methodsAsString));
            System.err.println(Arrays.toString((Object[])tmp));
         }
      } else {
         String newClassName = name != null ? name + hash : hash;
         CtClass templateClass = this.pool.makeClass(newClassName);
         if (superclass != null) {
            CtClass ctSuperClass = this.pool.get(superclass.getName());
            templateClass.setSuperclass(ctSuperClass);
         }

         if (interfaces != null && interfaces.length > 0) {
            CtClass[] ctInterfaces = new CtClass[interfaces.length];

            for (int i = 0; i < interfaces.length; i++) {
               ctInterfaces[i] = this.pool.get(interfaces[i].getName());
            }

            templateClass.setInterfaces(ctInterfaces);
         }

         for (int i = 0; i < methodsAsString.length; i++) {
            templateClass.addMethod(CtNewMethod.make(methodsAsString[i], templateClass));
         }

         clazz = templateClass.toClass();
         this.cache.put(hash, clazz);
         this.cache2.put(hash, methodsAsString);
      }

      return clazz.newInstance();
   }

   public <T> String constructClassName(Class<T> superclass, Class<?>[] interfaces) {
      return "Template_"
         + (superclass != null ? superclass.getName() : (interfaces != null && interfaces.length >= 1 && interfaces[0] != null ? interfaces[0].getName() : ""))
         + System.currentTimeMillis()
         + '_'
         + this.counter++;
   }

   protected static char[] encodeHex(byte[] data) {
      int l = data.length;
      char[] out = new char[l << 1];
      int i = 0;

      for (int j = 0; i < l; i++) {
         out[j++] = DIGITS_UPPER[(240 & data[i]) >>> 4];
         out[j++] = DIGITS_UPPER[15 & data[i]];
      }

      return out;
   }

   private final <T> byte[] getHash(String[] methodsAsString, Class<T> superclass, Class<?>[] interfaces) {
      for (int i = 0; i < methodsAsString.length; i++) {
         this.md.update(methodsAsString[i].getBytes());
      }

      if (interfaces != null) {
         for (int i = 0; i < interfaces.length; i++) {
            this.md.update(interfaces[i].getName().getBytes());
         }
      }

      if (superclass != null) {
         this.md.update(superclass.getName().getBytes());
      }

      return this.md.digest();
   }

   public final class ByteArrayWrapper {
      private final byte[] data;
      private final int hashcode;

      public ByteArrayWrapper(byte[] data) {
         if (data == null) {
            throw new NullPointerException();
         } else {
            this.data = data;
            this.hashcode = Arrays.hashCode(data);
         }
      }

      @Override
      public boolean equals(Object other) {
         return !(other instanceof CompileableTemplateFactory.ByteArrayWrapper)
            ? false
            : Arrays.equals(this.data, ((CompileableTemplateFactory.ByteArrayWrapper)other).data);
      }

      @Override
      public int hashCode() {
         return this.hashcode;
      }
   }
}
