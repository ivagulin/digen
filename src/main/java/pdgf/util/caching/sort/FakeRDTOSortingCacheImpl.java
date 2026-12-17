package pdgf.util.caching.sort;

import java.io.IOException;
import pdgf.core.dataGenerator.beans.RowDataDTO;
import pdgf.plugin.Output;

public class FakeRDTOSortingCacheImpl implements RDTOSortingCacheIF {
   private static final int THREAD_ID = 0;
   private Output output;
   private Output parentOutput;

   public FakeRDTOSortingCacheImpl(Output o, Output parent) {
      this.output = o;
      this.parentOutput = parent;
   }

   @Override
   public void put(RowDataDTO rdto, long sortingID) throws IOException {
      this.output.append(rdto, sortingID, 0);
   }

   @Override
   public void open(long firstRowID) {
   }

   @Override
   public void close() {
   }

   @Override
   public boolean isOpen() {
      return true;
   }

   @Override
   public void flushByForce() throws IOException {
   }

   @Override
   public void flushByForce(boolean close) throws IOException {
   }
}
