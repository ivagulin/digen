package pdgf.actions;

import pdgf.core.exceptions.ActionRunPreconditionException;

public class ActionPrioritySortObject implements Comparable {
   private String[] commandAndParameters;
   private Action a;

   public ActionPrioritySortObject(Action cmd, String[] commandAndParameters) throws InstantiationException, IllegalAccessException {
      this.commandAndParameters = commandAndParameters;
      this.a = cmd;
   }

   public void setCommandAndParameters(String[] commandAndParameters) {
      this.commandAndParameters = commandAndParameters;
   }

   public String[] getCommandAndParameters() {
      return this.commandAndParameters;
   }

   @Override
   public int compareTo(Object o) {
      if (this == o) {
         return 0;
      } else if (o instanceof ActionPrioritySortObject) {
         ActionPrioritySortObject tmp = (ActionPrioritySortObject)o;
         return this.a.compareTo(tmp.a);
      } else {
         return 0;
      }
   }

   public void execute() throws ActionRunPreconditionException, Exception {
      this.a.execute(this.commandAndParameters);
   }
}
