package pdgf.util.caching;

import java.util.List;

public interface MemoryManager {
   List<MemoryAllocatorIF> getMemoryAlloccators();

   boolean setRegisteringMemoryAllocatorsAllowed(boolean var1);

   void registerMemoryAllocator(MemoryAllocatorIF var1);
}
