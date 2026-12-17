package pdgf.core.exceptions;

public class GenerationException extends RuntimeException {
   public GenerationException() {
   }

   public GenerationException(String arg0) {
      super(arg0);
   }

   public GenerationException(Throwable arg0) {
      super(arg0);
   }

   public GenerationException(String arg0, Throwable arg1) {
      super(arg0, arg1);
   }
}
