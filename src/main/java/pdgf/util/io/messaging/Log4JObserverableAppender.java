package pdgf.util.io.messaging;

import java.util.ArrayList;
import org.apache.log4j.AppenderSkeleton;
import org.apache.log4j.Logger;
import org.apache.log4j.spi.LoggingEvent;

public class Log4JObserverableAppender extends AppenderSkeleton implements MyObserverable {
   static Logger logger;
   private static final ArrayList<MyObserver> obs = new ArrayList<>();
   private static boolean changed = false;

   protected void append(LoggingEvent arg0) {
      this.setChanged();
      this.notifyObservers(arg0);
   }

   @Override
   public synchronized void addObserver(MyObserver o) {
      if (!obs.contains(o)) {
         obs.add(o);
      }
   }

   @Override
   public synchronized void deleteObserver(MyObserver o) {
      obs.remove(o);
   }

   @Override
   public void notifyObservers() {
      this.notifyObservers(null);
   }

   @Override
   public void notifyObservers(Object o) {
      Object[] arrLocal;
      synchronized (this) {
         if (!changed) {
            return;
         }

         arrLocal = obs.toArray();
         this.clearChanged();
      }

      for (int i = arrLocal.length - 1; i >= 0; i--) {
         ((MyObserver)arrLocal[i]).update(this, o);
      }
   }

   @Override
   public synchronized void deleteObservers() {
      obs.clear();
   }

   @Override
   public synchronized void setChanged() {
      changed = true;
   }

   @Override
   public synchronized void clearChanged() {
      changed = false;
   }

   @Override
   public synchronized boolean hasChanged() {
      return changed;
   }

   @Override
   public synchronized int countObservers() {
      return obs.size();
   }

   public void close() {
   }

   public boolean requiresLayout() {
      return false;
   }
}
