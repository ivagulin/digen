package pdgf.common.io;

import java.io.IOException;
import java.io.OutputStream;

public class ProcessWorker extends Thread {
   private final Process process;
   private Integer exit;
   private volatile boolean _isAlive;
   private StreamIOUtil.MultiOutputStream processMultiOutputStream;

   private ProcessWorker(Process process, String name) {
      super("ProcessWorker" + name);
      this.setDaemon(true);
      this.process = process;
      this.processMultiOutputStream = StreamIOUtil.toMultiOutputStream(process.getInputStream(), null);
   }

   public ProcessWorker(Process process) {
      this(process, "");
   }

   public StreamIOUtil.MultiOutputStream getMultiOutputStream() {
      return this.processMultiOutputStream;
   }

   public void addOutputStreamToProcessInputStream(OutputStream os) throws IOException {
      this.processMultiOutputStream.addOutputStream(os);
   }

   public ProcessWorker addErrStreamHandler(String prefix, StreamIOUtil.StringHandler sh) {
      new StreamIOUtil.InputStreamHandler(this.process.getErrorStream(), prefix, false, sh);
      return this;
   }

   public ProcessWorker addInputstreamHandler(String prefix, StreamIOUtil.StringHandler sh) throws IOException {
      this.getMultiOutputStream().addOutputStream(new StreamIOUtil.StringHandlerOutputStream(prefix, false, sh));
      return this;
   }

   public void destroyProcess() {
      try {
         this.process.getOutputStream().close();
         this.process.getErrorStream().close();
         this.processMultiOutputStream.close();
         this.process.getInputStream().close();
      } catch (IOException var2) {
         var2.printStackTrace();
      }

      this.process.destroy();
   }

   @Override
   public void run() {
      this._isAlive = true;

      try {
         this.exit = this.process.waitFor();
      } catch (InterruptedException var5) {
      } finally {
         this._isAlive = false;
      }
   }

   public int waitFor() throws InterruptedException {
      return this.process.waitFor();
   }

   public boolean isProcessAlive() {
      return this._isAlive;
   }

   public Integer getExitCode() {
      return this.exit;
   }
}
