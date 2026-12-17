package pdgf.common;

import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Signaler extends Thread {
   private ReentrantLock lock = new ReentrantLock();
   private Condition nextSignal = this.lock.newCondition();
   private volatile boolean isSignaled;
   private volatile boolean running;
   private Signaler.SignalDispatcher sd;

   public Signaler(String name, ThreadGroup tg, boolean deamon, Signaler.SignalDispatcher sd) {
      super(tg, name);
      this.setDaemon(deamon);
      this.sd = sd;
      this.running = true;
      this.isSignaled = false;
   }

   public Signaler(String name, boolean deamon, Signaler.SignalDispatcher sd) {
      this(name, null, deamon, sd);
   }

   @Override
   public void run() {
      while (this.running) {
         this.awaitNextSignal();
      }
   }

   private void awaitNextSignal() {
      this.lock.lock();

      try {
         while (!this.isSignaled && this.running) {
            this.nextSignal.await();
         }

         if (this.isSignaled && this.running) {
            this.isSignaled = false;
            this.dispatchSignal();
         }
      } catch (InterruptedException var5) {
         this.running = false;
      } finally {
         this.lock.unlock();
      }
   }

   private void dispatchSignal() {
      this.sd.doSignal();
   }

   public void signal() {
      this.lock.lock();

      try {
         this.isSignaled = true;
         this.nextSignal.signalAll();
      } finally {
         this.lock.unlock();
      }
   }

   public void stopMe() {
      this.lock.lock();

      try {
         this.isSignaled = false;
         this.running = false;
         this.nextSignal.signalAll();
      } finally {
         this.lock.unlock();
      }
   }

   public interface SignalDispatcher {
      void doSignal();
   }
}
