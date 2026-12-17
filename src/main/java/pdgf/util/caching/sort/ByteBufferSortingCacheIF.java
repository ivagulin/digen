package pdgf.util.caching.sort;

import java.io.IOException;
import java.nio.ByteBuffer;

public interface ByteBufferSortingCacheIF {
   void put(ByteBuffer[] var1, long var2, long var4) throws IOException;

   void put(ByteBuffer var1, long var2, long var4) throws IOException;

   void open(long var1);

   boolean isOpen();

   void flush();

   long getWrittenBytes();

   void close(boolean var1) throws IOException;

   void reSetFirstKey(long var1) throws IOException;
}
