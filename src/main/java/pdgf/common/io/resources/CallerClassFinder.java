package pdgf.common.io.resources;

public class CallerClassFinder {
   private static final CallerClassFinder.MySecurityManager mySecurityManager = new CallerClassFinder.MySecurityManager();

   public static String getCallerClassName(int callStackDepth) {
      return mySecurityManager.getCallerClassName(callStackDepth + 2);
   }

   public static Class getCallerClass(int callStackDepth) {
      return mySecurityManager.getCallerClass(callStackDepth + 2);
   }

   public static Class[] getCallerTree() {
      return mySecurityManager.getCallerClassContext();
   }

   public static String getCallerTree(int offset, int deepth) {
      StackTraceElement[] stes = new Throwable().fillInStackTrace().getStackTrace();
      StackTraceElement ste = null;
      offset = offset < 0 ? 0 : offset;
      StringBuilder sb = new StringBuilder();

      for (int i = offset; i < stes.length && i <= offset + deepth; i++) {
         sb.append(stes[i]).append('\n');
      }

      return sb.toString();
   }

   static class MySecurityManager extends SecurityManager {
      public Class getCallerClass(int callStackDepth) {
         Class[] contex = this.getClassContext();
         return contex != null && callStackDepth < contex.length ? contex[callStackDepth] : null;
      }

      public Class[] getCallerClassContext() {
         return this.getClassContext();
      }

      public String getCallerClassName(int callStackDepth) {
         Class[] contex = this.getClassContext();
         return contex != null && callStackDepth < contex.length ? contex[callStackDepth].getName() : null;
      }
   }
}
