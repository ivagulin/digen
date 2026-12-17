package pdgf.util.caching;

import java.nio.charset.Charset;
import pdgf.util.Constants;

public class EncodingCacheFactory {
   public static AppendableCache getAppendableCache(Charset cs) {
      return getAppendableCache(cs, null);
   }

   public static AppendableCache getAppendableCache(Charset cs, MemoryManager mm) {
      switch (Constants.APPENDABLE_CACHE_TYPE.getDefault()) {
         case CustomEncodingAppendableCache:
            return new CustomEncodingAppendableCache(cs, mm);
         case StringBuilderEncodingAppendableCache:
            return new StringBuilderEncodigAppendableCache(cs, mm);
         default:
            throw new RuntimeException("Developer exception missing switch case: '" + Constants.APPENDABLE_CACHE_TYPE.getDefault() + "'");
      }
   }
}
