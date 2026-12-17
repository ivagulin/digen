package pdgf.util.text;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;

public class ImmutableMarkovChain extends MarkovChain {
   protected String[] dictionary;
   private Map<MarkovChain.PrefixIF, int[]> statetab;
   protected MarkovChain.ImmutablePrefix prefix_start;

   private ImmutableMarkovChain(int M_order) {
      super(M_order);
   }

   public ImmutableMarkovChain() {
   }

   private void initPrefix(int markovOrder) {
      if (!this.dictionary[0].equals("##")) {
         throw new IllegalStateException("First word in dictionary is not the NONWORD '##'." + this.dictionary[0]);
      } else {
         this.prefix_start = new MarkovChain.ImmutablePrefix(markovOrder, 0);
      }
   }

   @Override
   public String generate(int nwords, Random rand) {
      StringBuilder buffer = new StringBuilder();
      this.generate(nwords, rand, buffer);
      return buffer.toString();
   }

   @Override
   public void generate(int nwords, Random rand, StringBuilder buffer) {
      MarkovChain.PrefixIF mutablePrefix = MarkovChain.PrefixFactory.getPrefix(this.prefix_start);
      String[] dictionary = this.dictionary;
      Map<MarkovChain.PrefixIF, int[]> statetab = this.statetab;

      for (int i = 0; i < nwords; i++) {
         int[] suffixes = statetab.get(mutablePrefix);
         if (suffixes == null) {
            this.notStateError();
         } else {
            int r = rand.nextInt(suffixes.length);
            int word_DictIndex = suffixes[r];
            if (word_DictIndex == 0) {
               break;
            }

            String suf = dictionary[word_DictIndex];
            if (suf.length() > 1) {
               buffer.append(suf).append(' ');
            }

            mutablePrefix.shiftWindow(word_DictIndex);
         }
      }

      if (buffer.length() > 0) {
         buffer.setLength(buffer.length() - 1);
      }
   }

   private void notStateError() {
      System.err.println("Markov: internal error: no state");
   }

   public static ImmutableMarkovChain fromBytes(InputStream is) throws IOException, ClassNotFoundException {
      is = decompressStream(is);
      DataInputStream ois = new DataInputStream(new BufferedInputStream(is));
      ImmutableMarkovChain deserialized = readObject(ois);
      ois.close();
      return deserialized;
   }

   public static ImmutableMarkovChain fromBytes(byte[] serializedJava) throws ClassNotFoundException, IOException {
      InputStream is = new ByteArrayInputStream(serializedJava);
      return fromBytes(is);
   }

   public static ImmutableMarkovChain fromBytes(File f) throws IOException, ClassNotFoundException {
      InputStream is = new BufferedInputStream(new FileInputStream(f));
      ImmutableMarkovChain c = fromBytes(is);
      is.close();
      return c;
   }

   public static ImmutableMarkovChain fromBytes(String file) throws ClassNotFoundException, IOException {
      return fromBytes(new BufferedInputStream(new FileInputStream(file)));
   }

   private static ImmutableMarkovChain readObject(DataInputStream s) throws IOException {
      long serialVersion = s.readLong();
      if (10L != serialVersion) {
         throw new IOException("Invalid binary format version '" + serialVersion + "' of MarkovChain. Expected:" + 10L);
      } else {
         int markovOrder = s.readInt();
         long minSampleLen = s.readLong();
         long maxSampleLen = s.readLong();
         long sampleCount = s.readLong();
         boolean weighted = s.readBoolean();
         int dictSize = s.readInt();
         String[] dictionary = new String[dictSize];

         for (int i = 0; i < dictSize; i++) {
            dictionary[i] = s.readUTF();
         }

         boolean useShort = dictSize < 32767;
         int hashmapSize = s.readInt();
         int capacity = hashmapSize + 1;
         ImmutableMarkovChain c;
         if (useShort) {
            ImmutableShortMarkovChain tmpChain = new ImmutableShortMarkovChain();
            Map<MarkovChain.PrefixIF, short[]> map = new HashMap<>(capacity);

            for (int i = 0; i < hashmapSize; i++) {
               short[] prefix = new short[markovOrder];

               for (int j = 0; j < prefix.length; j++) {
                  prefix[j] = s.readShort();
               }

               MarkovChain.PrefixIF key = MarkovChain.PrefixFactory.asImmutablePrefix(prefix);
               int arrayListLen = s.readInt();
               short[] tmpList = new short[arrayListLen];

               for (int j = 0; j < arrayListLen; j++) {
                  short val = s.readShort();
                  tmpList[j] = val;
               }

               map.put(key, tmpList);
            }

            tmpChain.statetab = map;
            c = tmpChain;
         } else {
            ImmutableMarkovChain tmpChain = new ImmutableMarkovChain();
            Map<MarkovChain.PrefixIF, int[]> map = new HashMap<>(capacity);

            for (int i = 0; i < hashmapSize; i++) {
               int[] prefix = new int[markovOrder];

               for (int j = 0; j < prefix.length; j++) {
                  if (useShort) {
                     prefix[j] = s.readShort();
                  } else {
                     prefix[j] = s.readInt();
                  }
               }

               MarkovChain.PrefixIF key = MarkovChain.PrefixFactory.asImmutablePrefix(prefix);
               int arrayListLen = s.readInt();
               int[] tmpList = new int[arrayListLen];

               for (int jx = 0; jx < arrayListLen; jx++) {
                  if (useShort) {
                     tmpList[jx] = s.readShort();
                  } else {
                     tmpList[jx] = s.readInt();
                  }
               }

               map.put(key, tmpList);
            }

            tmpChain.statetab = map;
            c = tmpChain;
         }

         c.dictionary = dictionary;
         c.markovOrder = markovOrder;
         c.minSampleLen = minSampleLen;
         c.maxSampleLen = maxSampleLen;
         c.sampleCount = sampleCount;
         c.weighted = weighted;
         c.initPrefix(markovOrder);
         return c;
      }
   }

   @Override
   public String toString() {
      return this.getClass().getSimpleName()
         + "{markovOrder: "
         + this.markovOrder
         + " weighted: "
         + this.weighted
         + " samples(total:minLen:maxLem): "
         + this.sampleCount
         + ":"
         + this.minSampleLen
         + ":"
         + this.maxSampleLen
         + " dictSize: "
         + this.dictionary.length
         + " states: "
         + this.statetab.size()
         + " Roots: "
         + this.statetab.get(this.prefix_start).length
         + " edges: "
         + this.sumEdges()
         + "}";
   }

   private long sumEdges() {
      long sum = 0L;

      for (Entry<MarkovChain.PrefixIF, int[]> iterable_element : this.statetab.entrySet()) {
         sum += ((int[])iterable_element.getValue()).length;
      }

      return sum;
   }
}
