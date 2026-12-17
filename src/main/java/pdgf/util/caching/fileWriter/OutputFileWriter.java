package pdgf.util.caching.fileWriter;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.GatheringByteChannel;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.concurrent.locks.ReentrantLock;
import org.apache.log4j.Logger;
import pdgf.common.io.IOUtil;
import pdgf.output.FileOutputSkeleton;
import pdgf.util.Constants;
import pdgf.util.StaticHelper;
import pdgf.util.caching.AppendableCache;
import pdgf.util.caching.EncodingCacheFactory;
import pdgf.util.caching.MemoryManager;
import pdgf.util.caching.experimental.BucketSortOutputFileWriterIMPL;
import pdgf.util.io.resources.file.FakeWriteFileChannel;

public abstract class OutputFileWriter {
   private static final Logger log = Logger.getLogger(OutputFileWriter.class);
   protected File file_;
   protected GatheringByteChannel channel;
   protected OutputStream outStream_;
   protected AppendableCache[] perThreadOutputBuilderCache;
   protected long writtenBytes = 0L;
   protected String fileName;
   private HashMap<String, Object> properties = new HashMap<>();
   protected transient volatile boolean open;
   protected int workerCount;
   protected int bufferSize;
   private final Charset cs;
   private FileOutputSkeleton parent;
   private static OutputFileWriter.ChannelProvider fileChannelProvider;

   protected OutputFileWriter(
      FileOutputSkeleton parent, String fileName, boolean append, AppendableCache[] perThreadOutputBuilderCache, Charset cs, int bufferSize, int workerCount
   ) throws IOException {
      this.parent = parent;
      this.fileName = fileName;
      this.cs = cs;
      this.writtenBytes = 0L;
      this.perThreadOutputBuilderCache = perThreadOutputBuilderCache;
      this.bufferSize = bufferSize;
      this.channel = this.getChannel(fileName, append);
      this.open = true;
      this.workerCount = workerCount;
   }

   private GatheringByteChannel getChannel(String fileName, boolean append) throws IOException {
      GatheringByteChannel c = fileChannelProvider.getChannel(fileName, append);
      return this.applyFilterToChannel(c);
   }

   public OutputFileWriter.ChannelProvider getFileChannelProvider() {
      return fileChannelProvider;
   }

   public void setFileChannelProvider(OutputFileWriter.ChannelProvider fileChannelProvider) {
      OutputFileWriter.fileChannelProvider = fileChannelProvider;
   }

   public GatheringByteChannel applyFilterToChannel(GatheringByteChannel c) {
      GatheringByteChannel result = c;
      if (Constants.OUTPUT_FILE_SYSOUT) {
         final GatheringByteChannel tmp = c;
         result = new GatheringByteChannel() {
            GatheringByteChannel sub = tmp;
            Charset c = OutputFileWriter.this.cs;

            @Override
            public int write(ByteBuffer src) throws IOException {
               byte[] bytes = new byte[src.remaining()];
               src.get(bytes, 0, bytes.length);
               ((Buffer)src).rewind();
               String v = new String(bytes, this.c);
               System.out.println(v);
               return this.sub.write(src);
            }

            @Override
            public long write(ByteBuffer[] srcs, int offset, int length) throws IOException {
               long sum = 0L;

               for (int i = 0; i < length; i++) {
                  sum += this.write(srcs[offset + i]);
               }

               return sum;
            }

            @Override
            public long write(ByteBuffer[] srcs) throws IOException {
               long sum = 0L;

               for (int i = 0; i < srcs.length; i++) {
                  sum += this.write(srcs[i]);
               }

               return sum;
            }

            @Override
            public boolean isOpen() {
               return this.sub.isOpen();
            }

            @Override
            public void close() throws IOException {
               this.sub.close();
            }
         };
      }

      if (Constants.OUTPUT_FILE_CALCMD5) {
         MessageDigest hashAlg = null;

         try {
            hashAlg = MessageDigest.getInstance("MD5");
         } catch (NoSuchAlgorithmException var5) {
            var5.printStackTrace();
         }

         if (this instanceof SortedFileWriterIF) {
            result = new OutputFileWriter.MD5Channel(hashAlg, result);
         } else {
            result = new OutputFileWriter.SyncMD5Channel(hashAlg, result);
         }
      }

      return result;
   }

   public static OutputFileWriter newOutputFileWriter(
      FileOutputSkeleton parent, String fileName, boolean append, Charset charset, boolean doSorting, int bufferSize, int workerCount
   ) throws IOException, FileNotFoundException {
      if (Constants.BENCHMARK_OUTPUT_IO_DISABLED) {
         return new DefaultOutputFileWriterIMPL(parent, fileName, append, charset, bufferSize, workerCount);
      } else if (doSorting) {
         return (OutputFileWriter)(Constants.OUTPUT_USE_BUCKET_SORT
            ? new BucketSortOutputFileWriterIMPL(parent, fileName, append, charset, bufferSize, workerCount)
            : new SkipListSortOutputFileWriterIMPL(parent, fileName, append, charset, bufferSize, workerCount));
      } else {
         return new DefaultOutputFileWriterIMPL(parent, fileName, append, charset, bufferSize, workerCount);
      }
   }

   public Charset getCharset() {
      return this.cs;
   }

   protected static AppendableCache[] initThreadLineBuffers(Charset charset, int count, MemoryManager mm) {
      AppendableCache[] threadLineBuffers = new AppendableCache[count];

      for (int i = 0; i < threadLineBuffers.length; i++) {
         threadLineBuffers[i] = EncodingCacheFactory.getAppendableCache(charset, mm);
      }

      return threadLineBuffers;
   }

   public Object getProperty(String key) {
      return this.properties.get(key);
   }

   public Object setProperty(String key, Object value) {
      return this.properties.put(key, value);
   }

   public AppendableCache getOutputBuilderCache(long rowID, int threadID) {
      return this.perThreadOutputBuilderCache[threadID];
   }

   public String getFileName() {
      return this.fileName;
   }

   public boolean isOpen() {
      return this.open;
   }

   public void close(Object footer) throws IOException {
      if (this.open) {
         if (footer != null) {
            this.directWrite(footer);
         }

         this.channel.close();
         this.perThreadOutputBuilderCache = null;
         this.open = false;
         if (Constants.OUTPUT_FILE_CALCMD5) {
            byte[] digest = ((OutputFileWriter.MD5Channel)this.channel).digest();
            FileOutputSkeleton.digests.put(this.fileName, StaticHelper.toHexString(digest));
         }
      }
   }

   public void directWrite(Object o) throws IOException {
      if (this.open) {
         ByteBuffer buf = this.cs.encode(String.valueOf(o));
         if (buf != null) {
            while (buf.hasRemaining()) {
               this.writtenBytes = this.writtenBytes + this.channel.write(buf);
            }
         }
      }
   }

   public abstract void notifyEntryFinished(int var1, long var2) throws IOException;

   public abstract long getWrittenBytes();

   public abstract OutputFileWriter setFirstRow(long var1) throws IOException;

   public abstract void flush();

   public String getAbsolutePath() throws IOException {
      return fileChannelProvider.getAbsolutePath(this.getFileName());
   }

   static {
      OutputFileWriter.ChannelProvider cp = null;
      String tmp = System.getProperty("FileChannelProvider");
      if (tmp != null && !tmp.isEmpty()) {
         try {
            Class c = Class.forName(tmp);
            Object o = c.newInstance();
            if (o instanceof OutputFileWriter.ChannelProvider) {
               cp = (OutputFileWriter.ChannelProvider)o;
               fileChannelProvider = cp;
            }
         } catch (ClassNotFoundException var4) {
            var4.printStackTrace();
         } catch (InstantiationException var5) {
            var5.printStackTrace();
         } catch (IllegalAccessException var6) {
            var6.printStackTrace();
         }
      }

      if (cp == null) {
         cp = OutputFileWriter.DefaultFileChannelProvider.INSTANCE;
      }

      log.info("FileChannelProvider is: " + cp.getClass().getName());
      fileChannelProvider = cp;
   }

   public interface ChannelProvider {
      GatheringByteChannel getChannel(String var1, boolean var2) throws FileNotFoundException, IOException;

      String getAbsolutePath(String var1) throws IOException;
   }

   public static class DefaultFileChannelProvider implements OutputFileWriter.ChannelProvider {
      public static final OutputFileWriter.DefaultFileChannelProvider INSTANCE = new OutputFileWriter.DefaultFileChannelProvider();

      public FileChannel getChannel(String fileName, boolean append) throws FileNotFoundException {
         return !Constants.BENCHMARK_OUTPUT_SORTINGCACHE_IO_DISABLED && !Constants.BENCHMARK_OUTPUT_IO_DISABLED
            ? this.getFileSystemChannel(fileName, append)
            : this.getFakeChannel();
      }

      private FileChannel getFakeChannel() {
         return new FakeWriteFileChannel();
      }

      private FileChannel getFileSystemChannel(String fileName, boolean append) throws FileNotFoundException {
         File file;
         try {
            file = IOUtil.newFile(fileName);
         } catch (IOException var6) {
            throw new FileNotFoundException(var6.getMessage());
         }

         FileOutputStream fos = new FileOutputStream(file, append);
         return fos.getChannel();
      }

      @Override
      public String getAbsolutePath(String fileName) throws IOException {
         return IOUtil.newFile(fileName).getAbsolutePath();
      }
   }

   public class MD5Channel implements GatheringByteChannel {
      GatheringByteChannel sub;
      MessageDigest md;

      public MD5Channel(MessageDigest md, GatheringByteChannel sub) {
         this.md = md;
         this.sub = sub;
      }

      public byte[] digest() {
         return this.md.digest();
      }

      void updateMD5(ByteBuffer src) {
         if (src.hasRemaining()) {
            this.md.update(src);
            ((Buffer)src).rewind();
         }
      }

      @Override
      public int write(ByteBuffer src) throws IOException {
         this.updateMD5(src);
         return this.sub.write(src);
      }

      @Override
      public long write(ByteBuffer[] srcs, int offset, int length) throws IOException {
         long sum = 0L;

         for (int i = 0; i < length; i++) {
            sum += this.write(srcs[offset + i]);
         }

         return sum;
      }

      @Override
      public long write(ByteBuffer[] srcs) throws IOException {
         long sum = 0L;

         for (int i = 0; i < srcs.length; i++) {
            sum += this.write(srcs[i]);
         }

         return sum;
      }

      @Override
      public boolean isOpen() {
         return this.sub.isOpen();
      }

      @Override
      public void close() throws IOException {
         this.sub.close();
      }
   }

   public class SyncMD5Channel extends OutputFileWriter.MD5Channel {
      private ReentrantLock lock = new ReentrantLock();

      public SyncMD5Channel(MessageDigest md, GatheringByteChannel sub) {
         super(md, sub);
      }

      @Override
      void updateMD5(ByteBuffer src) {
         if (src.hasRemaining()) {
            this.lock.lock();

            try {
               this.md.update(src);
            } finally {
               this.lock.unlock();
            }

            ((Buffer)src).rewind();
         }
      }
   }
}
