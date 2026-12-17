package pdgf.util.io.messaging;

import org.apache.log4j.Level;

public class ObserverMessage {
   private Level level;
   private Object Message;
   private Throwable t;

   public ObserverMessage(Level level, Object message, Throwable t) {
      this.level = level;
      this.Message = message;
      this.t = t;
   }

   public Level getLevel() {
      return this.level;
   }

   public void setLevel(Level level) {
      this.level = level;
   }

   public Object getMessage() {
      return this.Message;
   }

   public void setMessage(Object message) {
      this.Message = message;
   }

   public Throwable getT() {
      return this.t;
   }

   public void setT(Throwable t) {
      this.t = t;
   }

   @Override
   public String toString() {
      return this.level.toString() + " " + this.Message.toString() + (this.t != null ? this.t.toString() : "");
   }
}
