package pdgf.util.caching;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.WritableByteChannel;
import pdgf.core.dataGenerator.beans.FieldValueDTO;

public interface AppendableCache {
   AppendableCache append(FieldValueDTO var1);

   AppendableCache append(Object var1);

   AppendableCache append(AppendableCache var1);

   AppendableCache append(String var1);

   AppendableCache append(StringBuffer var1);

   AppendableCache append(CharSequence var1);

   AppendableCache append(CharSequence var1, int var2, int var3);

   AppendableCache append(char[] var1);

   AppendableCache append(char[] var1, int var2, int var3);

   AppendableCache append(boolean var1);

   AppendableCache append(char var1);

   AppendableCache append(int var1);

   AppendableCache append(long var1);

   AppendableCache append(float var1);

   AppendableCache append(double var1);

   void copyTo(char[] var1, int var2, int var3);

   int length();

   int getCapacity();

   void clear();

   ByteBuffer flushToNewByteBuffer();

   int flushToChannel(WritableByteChannel var1) throws IOException;
}
