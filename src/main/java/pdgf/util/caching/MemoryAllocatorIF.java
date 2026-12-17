package pdgf.util.caching;

import pdgf.core.dbSchema.Table;

public interface MemoryAllocatorIF {
   Table getParentTable();

   long getMemorySize();
}
