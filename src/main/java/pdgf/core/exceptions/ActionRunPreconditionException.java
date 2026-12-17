package pdgf.core.exceptions;

public class ActionRunPreconditionException extends Exception {
   public ActionRunPreconditionException(String string) {
      super(string);
   }

   public ActionRunPreconditionException(String string, Throwable cause) {
      super(string, cause);
   }
}
