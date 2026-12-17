package pdgf.util.caching.sort;

import java.io.IOException;
import pdgf.core.dataGenerator.beans.RowDataDTO;

public interface RDTOSortingCacheIF {
   void put(RowDataDTO var1, long var2) throws IOException;

   void open(long var1);

   void close();

   boolean isOpen();

   void flushByForce() throws IOException;

   void flushByForce(boolean var1) throws IOException;
}
