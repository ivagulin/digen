package pdgf.util.io.messaging;

public interface MyObserverable {
   void addObserver(MyObserver var1);

   void deleteObserver(MyObserver var1);

   void notifyObservers();

   void notifyObservers(Object var1);

   void deleteObservers();

   void setChanged();

   void clearChanged();

   boolean hasChanged();

   int countObservers();
}
