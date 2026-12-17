package pdgf.common.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

public class StreamIOUtil {
   public static final OutputStream NULL_OUTPUT_STREAM = new OutputStream() {
      @Override
      public void write(byte[] b) throws IOException {
      }

      @Override
      public void write(byte[] b, int off, int len) throws IOException {
      }

      @Override
      public void write(int b) throws IOException {
      }
   };

   public static OutputStream nullOutputStream() {
      return NULL_OUTPUT_STREAM;
   }

   public static void pipeInputToSystem(Process process) {
      pipeInputToSystem(process, null);
   }

   public static void pipeInputToSystem(Process process, String string) {
      pipeInToOut(process.getErrorStream(), System.err, string);
      pipeInToOut(process.getInputStream(), System.out, string);
   }

   public static void pipeInputToNull(Process process) {
      pipeInToOut(process.getErrorStream(), NULL_OUTPUT_STREAM, null);
      pipeInToOut(process.getInputStream(), NULL_OUTPUT_STREAM, null);
   }

   public static StreamIOUtil.MultiOutputStream toMultiOutputStream(InputStream src, OutputStream... out) {
      return new StreamIOUtil.MultiOutputStream(src, out);
   }

   public static void pipeInToOut(final InputStream src, final PrintStream dest, String prefix) {
      if (prefix != null && prefix.length() > 0) {
         prefix = "\n" + prefix;
         final byte[] prefixbyte = prefix.getBytes();
         newInputOutputStreamPipe(new Runnable() {
            @Override
            public void run() {
               try {
                  BufferedReader bis = new BufferedReader(new InputStreamReader(src));

                  String next;
                  while ((next = bis.readLine()) != null) {
                     dest.write(prefixbyte);
                     dest.append(next);
                     dest.flush();
                  }
               } catch (IOException var3) {
               }
            }
         });
      } else {
         newInputOutputStreamPipe(new Runnable() {
            @Override
            public void run() {
               try {
                  byte[] buffer = new byte[1024];
                  int n = 0;

                  while (n != -1) {
                     dest.write(buffer, 0, n);
                     dest.flush();
                     n = src.read(buffer);
                  }
               } catch (IOException var3) {
               }
            }
         });
      }
   }

   private static Thread newInputOutputStreamPipe(Runnable runnable) {
      Thread t = new Thread(runnable, "InputOutputStreamPipe");
      t.setDaemon(true);
      t.start();
      return t;
   }

   public static void pipeInToOut(InputStream src, final OutputStream dest, String prefix) {
      if (prefix != null && prefix.length() > 0) {
         final byte[] prefixbyte = prefix.getBytes();
         newInputOutputStreamPipe(new Runnable() {
            @Override
            public void run() {
               try {
                  int ret = -1;

                  while ((ret = System.in.read()) != -1) {
                     dest.write(ret);
                     if (ret == 10) {
                        dest.write(prefixbyte);
                     }

                     dest.flush();
                  }
               } catch (IOException var2) {
               }
            }
         });
      } else {
         newInputOutputStreamPipe(new Runnable() {
            @Override
            public void run() {
               try {
                  int ret = -1;

                  while ((ret = System.in.read()) != -1) {
                     dest.write(ret);
                     dest.flush();
                  }
               } catch (IOException var2) {
               }
            }
         });
      }
   }

   public static class InputStreamHandler implements Runnable {
      private String PRE = null;
      private InputStream is;
      private boolean transferClose;
      private StreamIOUtil.StringHandler sh;

      public InputStreamHandler(InputStream is, String pre, boolean transferClose, StreamIOUtil.StringHandler sh) {
         this.is = is;
         this.PRE = pre;
         this.transferClose = transferClose;
         this.sh = sh;
         Thread t = new Thread(this);
         t.setDaemon(true);
         t.start();
      }

      @Override
      public void run() {
         BufferedReader in = new BufferedReader(new InputStreamReader(this.is));

         try {
            String line;
            try {
               while ((line = in.readLine()) != null) {
                  this.sh.handle(this.PRE + line);
               }
            } catch (Exception var11) {
               var11.printStackTrace();
            }
         } finally {
            if (this.transferClose) {
               try {
                  in.close();
               } catch (IOException var10) {
               }
            }
         }
      }
   }

   public static class MultiOutputStream {
      private InputStream src;
      private final CopyOnWriteArrayList<OutputStream> outStreams = new CopyOnWriteArrayList<>();
      private AtomicBoolean isOpen = new AtomicBoolean(false);
      private Thread readerThread;

      public MultiOutputStream(final InputStream src, OutputStream... out) {
         this.src = src;
         if (out != null) {
            this.outStreams.addAll(Arrays.asList(out));
         }

         this.readerThread = new Thread(new Runnable() {
            @Override
            public void run() {
               MultiOutputStream.this.isOpen.set(true);

               try {
                  byte[] buffer = new byte[1024];

                  for (int n = 0; n != -1; n = src.read(buffer)) {
                     for (OutputStream dest : MultiOutputStream.this.outStreams) {
                        dest.write(buffer, 0, n);
                        dest.flush();
                     }
                  }
               } catch (IOException var8) {
                  var8.printStackTrace();
               } finally {
                  MultiOutputStream.this.isOpen.set(false);
               }
            }
         }, "MultiOutputStream_ReaderThread");
         this.readerThread.setDaemon(true);
         this.readerThread.start();
      }

      public void addOutputStream(OutputStream os) throws IOException {
         if (!this.isOpen.get()) {
            throw new IOException("source inputstream is closed");
         } else {
            this.outStreams.add(os);
         }
      }

      public void removeOutputStream(OutputStream os) throws IOException {
         if (!this.isOpen.get()) {
            throw new IOException("source inputstream is closed");
         } else {
            this.outStreams.remove(os);
         }
      }

      public boolean isOpen() {
         return this.isOpen.get();
      }

      public void close() throws IOException {
         this.readerThread.interrupt();

         try {
            this.readerThread.join();
         } catch (InterruptedException var2) {
            var2.printStackTrace();
         }

         this.src.close();
      }
   }

   public interface StringHandler {
      void handle(String var1);
   }

   public static class StringHandlerOutputStream extends OutputStream {
      private PipedInputStream pin = new PipedInputStream();
      private PipedOutputStream pout = new PipedOutputStream();

      public StringHandlerOutputStream(String prefix, boolean transferClose, StreamIOUtil.StringHandler sh) throws IOException {
         this.pout.connect(this.pin);
         new StreamIOUtil.InputStreamHandler(this.pin, prefix, transferClose, sh);
      }

      @Override
      public void write(byte[] b, int off, int len) throws IOException {
         this.pout.write(b, off, len);
      }

      @Override
      public void write(int b) throws IOException {
         this.pout.write(b);
      }
   }
}
