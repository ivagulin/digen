package pdgf.util.caching.fileWriter;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.Channels;
import java.nio.channels.GatheringByteChannel;
import java.nio.channels.WritableByteChannel;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FSDataOutputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.log4j.Logger;

public class HDFSChannelProvider implements OutputFileWriter.ChannelProvider {
   protected static final Logger log = Logger.getLogger(HDFSChannelProvider.class);
   private FileSystem fs;

   public HDFSChannelProvider() throws IOException {
      Configuration conf = new Configuration();
      this.addSystemResource("core-site.xml", conf);
      this.addSystemResource("hdfs-site.xml", conf);
      if (log.isInfoEnabled()) {
         log.info("-Djava.library.path=" + System.getProperty("java.library.path"));
      }

      this.fs = FileSystem.get(conf);
      log.warn(
         HDFSChannelProvider.HDFSChanelAdapter.class.getSimpleName()
            + "\n\tdefault path:"
            + FileSystem.getDefaultUri(conf)
            + "\n\tworking dir: "
            + this.fs.getWorkingDirectory()
      );
      if (FileSystem.getDefaultUri(conf).toString().startsWith("file")) {
         log.error(
            "ERROR! Hadoop hdfs configuration not loaded! FileSystem is set to local file system: "
               + FileSystem.getDefaultUri(conf)
               + "\n Please add the folder containing your hadoop configuration files (e.g. core-site.xml, hdfs-site.xml,...) to the java class path with:\" java -classpath .:/path/to/hdfs-site.xml:/path/to/core-site.xml \" or specify the files with: java -Dcore-site.xml=/path/to/core-site.xml -Dhdfs-site.xml=/path/to/hdfs-site.xml"
         );
      }
   }

   private Path addSystemResource(String key, Configuration c) throws IOException {
      String prop = System.getProperty(key);
      if (prop != null && !prop.isEmpty()) {
         Path p = new Path(prop);
         c.addResource(p);
         return p;
      } else {
         return null;
      }
   }

   @Override
   public GatheringByteChannel getChannel(String fileName, boolean append) throws IOException {
      return new HDFSChannelProvider.HDFSChanelAdapter(this.fs, fileName, append);
   }

   @Override
   public String getAbsolutePath(String fileName) throws IOException {
      return this.fs.getFileStatus(new Path(fileName)).getPath().toString();
   }

   public static class HDFSChanelAdapter implements GatheringByteChannel {
      private static final String DFS_REPLICATION_OVERRIDE = "dfs.replication.override";
      private static final String IO_FILE_BUFFER_SIZE = "io.file.buffer.size";
      private FSDataOutputStream out;
      private WritableByteChannel channel;
      private FileSystem fs;
      private static final short replicationOverride = (short)getStringProp("dfs.replication.override", 1);

      public HDFSChanelAdapter(FileSystem fs, String fileName, boolean append) throws IOException {
         this.fs = fs;
         Path filePath = new Path(fileName);
         long blocksize = fs.getDefaultBlockSize(filePath);
         short replication = replicationOverride > 0 ? replicationOverride : fs.getDefaultReplication(filePath);
         int buffersize = fs.getConf().getInt("io.file.buffer.size", 4096);
         this.out = fs.create(filePath, !append, buffersize, replication, blocksize);
         this.channel = Channels.newChannel(this.out.getWrappedStream());
         if (HDFSChannelProvider.log.isDebugEnabled()) {
            HDFSChannelProvider.log
               .debug(
                  HDFSChannelProvider.HDFSChanelAdapter.class.getSimpleName()
                     + (append ? " append to " : " overwrite ")
                     + fs.getFileStatus(filePath)
                     + " replication: "
                     + replication
                     + " blocksize: "
                     + blocksize
               );
         }
      }

      private static int getStringProp(String key, int defaultval) {
         String prop = System.getProperty(key);
         if (prop != null && !prop.isEmpty()) {
            try {
               return Integer.parseInt(prop);
            } catch (NumberFormatException var5) {
            }
         }

         return defaultval;
      }

      @Override
      public int write(ByteBuffer src) throws IOException {
         return this.channel.write(src);
      }

      @Override
      public boolean isOpen() {
         return this.channel.isOpen();
      }

      @Override
      public void close() throws IOException {
         if (this.channel != null) {
            this.channel.close();
         }

         if (this.out != null) {
            this.out.close();
         }
      }

      @Override
      public long write(ByteBuffer[] srcs, int offset, int length) throws IOException {
         long bytes = 0L;

         for (int i = 0; i < length; i++) {
            bytes += this.channel.write(srcs[offset + i]);
         }

         return bytes;
      }

      @Override
      public long write(ByteBuffer[] srcs) throws IOException {
         long bytes = 0L;

         for (int i = 0; i < srcs.length; i++) {
            bytes += this.channel.write(srcs[i]);
         }

         return bytes;
      }
   }
}
