package pdgf.common;

public class Timer extends Thread {
   private long waitTime;
   private transient volatile boolean running = true;
   private long start;

   public Timer(long waitTime, String name) {
      super("Timer#" + name);
      this.waitTime = waitTime;
   }

   @Override
   public void run() {
      this.start = System.currentTimeMillis();

      try {
         sleep(this.waitTime);
      } catch (InterruptedException var2) {
         var2.printStackTrace();
      }

      this.running = false;
   }

   public boolean isRunning() {
      return this.running;
   }

   public long remaining() {
      return !this.running ? 0L : this.waitTime - (System.currentTimeMillis() - this.start);
   }
}
