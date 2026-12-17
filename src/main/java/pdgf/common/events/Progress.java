package pdgf.common.events;

import java.io.Serializable;

public interface Progress extends Serializable {
   String getName();

   long getTimeRemaining();

   double getPercentageDone();

   long getStartTime();

   long getElapsedTime();
}
