package pdgf.core.exceptions;

public class NotSupportedException extends RuntimeException {
   public NotSupportedException(String msg) {
      super(msg);
   }

   public NotSupportedException(Throwable cause) {
      super(cause);
   }

   public NotSupportedException(String msg, Throwable cause) {
      super(msg, cause);
   }
}
