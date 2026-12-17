package pdgf.distribution;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import pdgf.common.io.resources.ResourceManager;

public class WeightedListStore {
   private Map<String, List<WeightedList>> parsedFiles = new HashMap<>();
   private Map<String, WeightedList> cache = new HashMap<>();
   private static final WeightedListStore ME = new WeightedListStore();

   private WeightedListStore() {
   }

   public static WeightedListStore instance() {
      return ME;
   }

   public List<WeightedList> parse(String file) throws IOException {
      InputStreamReader reader = null;

      List var4;
      try {
         List<WeightedList> lists = this.parsedFiles.get(file);
         if (lists == null) {
            reader = new InputStreamReader(ResourceManager.instance().getResource(file));
            lists = WeightedListBuilder.parse(reader);
            this.addToStore(lists);
            this.parsedFiles.put(file, lists);
         }

         var4 = lists;
      } finally {
         if (reader != null) {
            try {
               reader.close();
            } catch (IOException var11) {
               var11.printStackTrace();
            }
         }
      }

      return var4;
   }

   public WeightedList getWeightedList(String name) {
      return name == null ? null : this.cache.get(name);
   }

   public void addToStore(List<WeightedList> lists) throws IOException {
      for (WeightedList weightedList : lists) {
         if (!this.cache.containsKey(weightedList.getName())) {
            this.cache.put(weightedList.getName(), weightedList);
         } else {
            this.throwDupplicateCacheEntryError(weightedList);
         }
      }
   }

   private void throwDupplicateCacheEntryError(WeightedList weightedList) throws IOException {
      File f = this.getSourceFileForWLKey(weightedList.getName());
      throw new IOException(
         "Duplicate cache entry. there is already a weighted list with name '" + weightedList + "' loaded from file: " + f + " in the cache."
      );
   }

   public File getSourceFileForWLKey(String weightedList) {
      Map<File, List<WeightedList>> parsedFiles = new HashMap<>();

      for (Entry<File, List<WeightedList>> e : parsedFiles.entrySet()) {
         for (WeightedList storedWL : e.getValue()) {
            if (storedWL.getName().equals(weightedList)) {
               return e.getKey();
            }
         }
      }

      return null;
   }
}
