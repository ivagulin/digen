package pdgf.core.exceptions;

public class CycleException extends RuntimeException {
   public CycleException() {
   }

   public CycleException(String arg0) {
      super(arg0);
   }

   public CycleException(Throwable arg0) {
      super(arg0);
   }

   public CycleException(String arg0, Throwable arg1) {
      super(arg0, arg1);
   }
}
