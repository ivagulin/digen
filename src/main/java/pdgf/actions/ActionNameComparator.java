package pdgf.actions;

import java.util.Comparator;

public class ActionNameComparator implements Comparator<Action> {
   public int compare(Action o1, Action o2) {
      return o1.getCommandName().compareToIgnoreCase(o2.getCommandName());
   }
}
