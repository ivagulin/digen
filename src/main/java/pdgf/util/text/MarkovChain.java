package pdgf.util.text;

import com.thoughtworks.xstream.XStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.PushbackInputStream;
import java.io.Reader;
import java.io.Serializable;
import java.io.StreamTokenizer;
import java.io.StringReader;
import java.lang.reflect.Array;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.Map.Entry;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.Analyzer.TokenStreamComponents;
import org.apache.lucene.analysis.core.WhitespaceTokenizer;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.util.Version;
import pdgf.common.NumberUtils;
import pdgf.common.util.IntArrayList;
import pdgf.util.random.PdgfDefaultRandom;

public class MarkovChain implements Serializable {
   public static final long serialVersionUID = 10L;
   protected static final boolean useFastHashMap = false;
   private static final boolean USE_CUSTOM_SERIALZER = true;
   public static final String NONWORD = "##";
   public static final int NONWORD_DICT_IDX = 0;
   private transient Map<String, Integer> dictionaryIndexLookup;
   private List<String> dictionary;
   private Map<MarkovChain.PrefixIF, IntArrayList> statetab;
   private MarkovChain.PrefixIF prefix_start;
   protected int markovOrder;
   protected long minSampleLen = Long.MAX_VALUE;
   protected long maxSampleLen = 0L;
   protected long sampleCount;
   protected boolean weighted = false;
   public transient MarkovChain.Tokenizer analyzer;

   public MarkovChain(int M_order) {
      this.dictionaryIndexLookup = new HashMap<>();
      this.dictionary = new ArrayList<>();
      this.statetab = new HashMap<>();
      this.markovOrder = M_order;
      this.initPrefix(M_order);
   }

   protected MarkovChain() {
   }

   private void optimize() {
      LinkedHashSet<MarkovChain.PrefixIF> work = new LinkedHashSet<>();
      long time = System.currentTimeMillis();
      System.out.println("find preliminary nodes");
      Iterator<Entry<MarkovChain.PrefixIF, IntArrayList>> iter2 = this.statetab.entrySet().iterator();

      while (iter2.hasNext()) {
         Entry<MarkovChain.PrefixIF, IntArrayList> e = iter2.next();
         if (e.getValue().size() < 2 && e.getValue().get(0) != 0 && !this.containsNonWord(e.getKey())) {
            work.add(e.getKey());
            iter2.remove();
         }
      }

      System.out.println(NumberUtils.formatTime(System.currentTimeMillis() - time));
      time = System.currentTimeMillis();
      System.out.println("Recursive cleanup graph");

      while (!work.isEmpty()) {
         MarkovChain.PrefixIF toDelete = work.iterator().next();
         work.remove(toDelete);
         this.statetab.remove(toDelete);
         int idx = toDelete.get(toDelete.length() - 1);
         Iterator<Entry<MarkovChain.PrefixIF, IntArrayList>> iter = this.statetab.entrySet().iterator();

         while (iter.hasNext()) {
            Entry<MarkovChain.PrefixIF, IntArrayList> subpref = iter.next();
            IntArrayList subPref_Edges = subpref.getValue();
            if (this.subPrefixMatches(toDelete, subpref.getKey())) {
               int indexOfInt = subPref_Edges.indexOfInt(idx);
               if (indexOfInt >= 0) {
                  subPref_Edges.removeInt(indexOfInt);
               }
            }

            if (subPref_Edges.isEmpty() && !subpref.getKey().equals(this.prefix_start)
               || subPref_Edges.size() < 2 && subPref_Edges.get(0) != 0 && !this.containsNonWord(subpref.getKey())) {
               work.add(subpref.getKey());
               iter.remove();
            }
         }
      }

      System.out.println(NumberUtils.formatTime(System.currentTimeMillis() - time));
      time = System.currentTimeMillis();
      System.out.println("build new dictionary");
      System.out.println("stage1");
      BitSet bs = new BitSet(this.dictionary.size());

      for (Entry<MarkovChain.PrefixIF, IntArrayList> e : this.statetab.entrySet()) {
         MarkovChain.PrefixIF p = e.getKey();

         for (int i = 0; i < p.length(); i++) {
            bs.set(p.get(i));
         }

         IntArrayList val = e.getValue();

         for (int i = 0; i < val.size(); i++) {
            bs.set(val.getInt(i));
         }
      }

      System.out.println(NumberUtils.formatTime(System.currentTimeMillis() - time));
      time = System.currentTimeMillis();
      System.out.println("stage2");
      int[] oldNewDictMapping = new int[this.dictionary.size()];
      List<String> newDict = new ArrayList<>();
      int newDictPos = 0;

      for (int i = 0; i < oldNewDictMapping.length; i++) {
         if (bs.get(i)) {
            oldNewDictMapping[i] = newDictPos++;
            newDict.add(this.dictionary.get(i));
         } else {
            oldNewDictMapping[i] = -1;
         }
      }

      System.out.println(NumberUtils.formatTime(System.currentTimeMillis() - time));
      time = System.currentTimeMillis();
      System.out.println("build new statetab");
      Map<MarkovChain.PrefixIF, IntArrayList> newStatetab = new HashMap<>(this.statetab.size());

      for (Entry<MarkovChain.PrefixIF, IntArrayList> e : this.statetab.entrySet()) {
         newStatetab.put(this.translatePrefix(e.getKey(), oldNewDictMapping), this.translateIntArrayList(e.getValue(), oldNewDictMapping));
      }

      System.out.println(NumberUtils.formatTime(System.currentTimeMillis() - time));
      time = System.currentTimeMillis();
      this.dictionary = newDict;
      this.dictionaryIndexLookup = null;
      this.statetab = newStatetab;
      this.makeDictionaryIndexLookup();
   }

   private boolean containsNonWord(MarkovChain.PrefixIF key) {
      for (int i = 0; i < key.length(); i++) {
         if (key.get(i) == 0) {
            return true;
         }
      }

      return false;
   }

   private IntArrayList translateIntArrayList(IntArrayList value, int[] oldNewDictMapping) {
      for (int i = 0; i < value.size(); i++) {
         value.setInt(i, oldNewDictMapping[value.getInt(i)]);
      }

      return value;
   }

   private MarkovChain.PrefixIF translatePrefix(MarkovChain.PrefixIF key, int[] oldNewDictMapping) {
      int[] pref = new int[key.length()];

      for (int i = 0; i < pref.length; i++) {
         pref[i] = oldNewDictMapping[key.get(i)];
      }

      return MarkovChain.PrefixFactory.asImmutablePrefix(pref);
   }

   private boolean subPrefixMatches(MarkovChain.PrefixIF toBeRemoved, MarkovChain.PrefixIF other) {
      int len = toBeRemoved.length() - 1;

      for (int i = 0; i < len; i++) {
         if (toBeRemoved.get(i) != other.get(i + 1)) {
            return false;
         }
      }

      return true;
   }

   private void initPrefix(int M_order) {
      int index = this.getDictIndex("##");
      if (index != 0) {
         throw new IllegalStateException("Expected NONWORD='##' to be at dictionary index 0, but was as:" + index);
      } else {
         this.prefix_start = new MarkovChain.ImmutablePrefix(M_order, index);
      }
   }

   public MarkovChain setTokenizer(MarkovChain.Tokenizer a) {
      this.analyzer = a;
      return this;
   }

   private MarkovChain.Tokenizer getTokenizer() {
      return (MarkovChain.Tokenizer)(this.analyzer == null ? new MarkovChain.SimpleWhitespaceTokenizer() : this.analyzer);
   }

   public MarkovChain setWeighted(boolean enabled) {
      this.weighted = enabled;
      return this;
   }

   public void addSample(File fname) throws IOException {
      this.addSample(fname, Charset.forName("UTF-8"));
   }

   public void addSample(File fname, Charset c) throws IOException {
      if (fname != null) {
         this.addSample(new InputStreamReader(new FileInputStream(fname), c));
      }
   }

   public void addSample(String s) throws IOException {
      if (s != null && !s.isEmpty()) {
         this.addSample(new StringReader(s));
      }
   }

   public void addSample(Reader fname) throws IOException {
      this.sampleCount++;
      long sampleLen = 0L;
      Reader r = null;
      MarkovChain.Tokenizer tokenizer = null;

      try {
         r = new BufferedReader(fname);
         MarkovChain.PrefixIF slidingWindowPrefix = MarkovChain.PrefixFactory.getPrefix(this.prefix_start);
         tokenizer = this.getTokenizer();
         tokenizer.reset(r);

         while (tokenizer.incrementToken()) {
            this.addToDict(tokenizer.getToken(), slidingWindowPrefix);
            sampleLen++;
         }

         this.addToDict("##", slidingWindowPrefix);
      } catch (IOException var19) {
         var19.printStackTrace();
      } finally {
         try {
            if (r != null) {
               r.close();
            }
         } catch (IOException var18) {
            var18.printStackTrace();
         }

         try {
            if (tokenizer != null) {
               tokenizer.close();
            }
         } catch (IOException var17) {
            var17.printStackTrace();
         }
      }

      this.minSampleLen = Math.min(this.minSampleLen, sampleLen);
      this.maxSampleLen = Math.max(this.maxSampleLen, sampleLen);
   }

   private static boolean isTerminatorChar(char c) {
      switch (c) {
         case '!':
         case '"':
         case '\'':
         case ',':
         case '.':
         case ':':
         case ';':
         case '?':
            return true;
         default:
            return false;
      }
   }

   private void addToDict(String word, MarkovChain.PrefixIF slidingWindowPrefix) {
      int index = this.getDictIndex(word);
      IntArrayList suffixList = this.statetab.get(slidingWindowPrefix);
      if (suffixList == null) {
         suffixList = new IntArrayList(2);
         suffixList.addInt(index);
         MarkovChain.PrefixIF key = MarkovChain.PrefixFactory.asImmutablePrefix(slidingWindowPrefix);
         this.statetab.put(key, suffixList);
      } else if (this.weighted || !suffixList.containsInt(index)) {
         suffixList.addInt(index);
      }

      slidingWindowPrefix.shiftWindow(index);
   }

   private int getDictIndex(String word) {
      Integer index = this.dictionaryIndexLookup.get(word);
      return index == null ? this.addToDict(word) : index;
   }

   private String getDictWord(int index) {
      return this.dictionary.get(index);
   }

   private int addToDict(String newWord) {
      int index = this.dictionary.size();
      this.dictionary.add(newWord);
      this.dictionaryIndexLookup.put(newWord, index);
      return index;
   }

   public String generate(int nwords, Random rand) {
      StringBuilder buffer = new StringBuilder();
      this.generate(nwords, rand, buffer);
      return buffer.toString();
   }

   public void generate(int nwords, Random rand, StringBuilder buffer) {
      MarkovChain.PrefixIF mutablePrefix = MarkovChain.PrefixFactory.getPrefix(this.prefix_start);
      List<String> dictionary = this.dictionary;
      Map<MarkovChain.PrefixIF, IntArrayList> statetab = this.statetab;

      for (int i = 0; i < nwords; i++) {
         IntArrayList suffixes = statetab.get(mutablePrefix);
         if (suffixes == null) {
            this.notStateError();
         } else {
            int r = suffixes.size();
            if (r == 0) {
               break;
            }

            r = rand.nextInt(suffixes.size());
            int word_DictIndex = suffixes.getInt(r);
            if (word_DictIndex == 0) {
               break;
            }

            String suf = dictionary.get(word_DictIndex);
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

   public int getMarkovOrder() {
      return this.markovOrder;
   }

   public long getMinSampleLen() {
      return this.minSampleLen;
   }

   public long getMaxSampleLen() {
      return this.maxSampleLen;
   }

   public long getSampleCount() {
      return this.sampleCount;
   }

   @Override
   public String toString() {
      long chars = 0L;

      for (String s : this.dictionary) {
         chars += s.length();
      }

      return this.getClass().getSimpleName()
         + "{markovOrder: "
         + this.markovOrder
         + " weighted: "
         + this.weighted
         + " samples(total/minLen/maxLem): "
         + this.sampleCount
         + "/"
         + this.minSampleLen
         + "/"
         + this.maxSampleLen
         + " dictionary(entrys/mean len/total Len): "
         + this.dictionary.size()
         + "/"
         + chars / this.dictionary.size()
         + "/"
         + chars
         + " Roots: "
         + this.statetab.get(this.prefix_start).size()
         + " states: "
         + this.statetab.size()
         + " edges(total,min,max,mean): "
         + Arrays.toString(this.stateTablelStatistics())
         + "}";
   }

   private long[] stateTablelStatistics() {
      long sum = 0L;
      long min = Long.MAX_VALUE;
      long max = Long.MIN_VALUE;

      for (Entry<MarkovChain.PrefixIF, IntArrayList> iterable_element : this.statetab.entrySet()) {
         long size = iterable_element.getValue().size();
         sum += size;
         min = Math.min(min, size);
         max = Math.max(max, size);
      }

      return new long[]{sum, min, max, sum / this.statetab.size()};
   }

   public String toXML() {
      XStream xstream = new XStream();
      return xstream.toXML(this);
   }

   public void toBytes(String outfile) throws IOException {
      this.toBytes(new File(outfile));
   }

   public void toBytes(File file) throws IOException {
      FileOutputStream fos = new FileOutputStream(file);
      this.toBytes(fos);
      fos.close();
   }

   public void toBytes(OutputStream out) throws IOException {
      GZIPOutputStream gzout = new GZIPOutputStream(out);
      DataOutputStream os = new DataOutputStream(new BufferedOutputStream(gzout));
      writeObject(os, this);
      os.flush();
      gzout.finish();
   }

   private static boolean isCompressed(byte[] bytes) throws IOException {
      return bytes != null && bytes.length >= 2 ? bytes[0] == 31 && bytes[1] == -117 : false;
   }

   protected static InputStream decompressStream(InputStream input) throws IOException {
      PushbackInputStream pb = new PushbackInputStream(input, 2);
      byte[] signature = new byte[2];
      pb.read(signature);
      pb.unread(signature);
      return (InputStream)(isCompressed(signature) ? new GZIPInputStream(pb) : pb);
   }

   public byte[] toBytes() throws IOException {
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      this.toBytes(bos);
      return bos.toByteArray();
   }

   public static MarkovChain fromBytes(InputStream is) throws IOException, ClassNotFoundException {
      is = decompressStream(is);
      DataInputStream ois = new DataInputStream(new BufferedInputStream(is));
      MarkovChain deserialized = readObject(ois);
      ois.close();
      return deserialized;
   }

   public static MarkovChain fromBytes(byte[] serializedJava) throws ClassNotFoundException, IOException {
      InputStream is = new ByteArrayInputStream(serializedJava);
      return fromBytes(is);
   }

   public static MarkovChain fromBytes(File f) throws IOException, ClassNotFoundException {
      InputStream is = new BufferedInputStream(new FileInputStream(f));
      MarkovChain c = fromBytes(is);
      is.close();
      return c;
   }

   public static MarkovChain fromBytes(String file) throws ClassNotFoundException, IOException {
      return fromBytes(new BufferedInputStream(new FileInputStream(file)));
   }

   private static MarkovChain readObject(DataInputStream s) throws IOException {
      MarkovChain c = new MarkovChain();
      long serialVersion = s.readLong();
      if (10L != serialVersion) {
         throw new IOException("Invalid binary format version '" + serialVersion + "' of MarkovChain. Expected:" + 10L);
      } else {
         int markovOrder = s.readInt();
         c.markovOrder = markovOrder;
         c.minSampleLen = s.readLong();
         c.maxSampleLen = s.readLong();
         c.sampleCount = s.readLong();
         c.weighted = s.readBoolean();
         int dictSize = s.readInt();
         ArrayList<String> dictionary = new ArrayList<>(dictSize);

         for (int i = 0; i < dictSize; i++) {
            dictionary.add(s.readUTF());
         }

         c.dictionary = dictionary;
         boolean useShort = dictSize < 32767;
         int hashmapSize = s.readInt();
         int capacity = hashmapSize + 1;
         Map<MarkovChain.PrefixIF, IntArrayList> map = new HashMap<>(capacity);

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
            IntArrayList tmpList = new IntArrayList(arrayListLen);

            for (int jx = 0; jx < arrayListLen; jx++) {
               int val;
               if (useShort) {
                  val = s.readShort();
               } else {
                  val = s.readInt();
               }

               tmpList.addInt(val);
            }

            map.put(key, tmpList);
         }

         c.statetab = map;
         c.makeDictionaryIndexLookup();
         c.initPrefix(markovOrder);
         return c;
      }
   }

   private static MarkovChain readObject(MarkovChain.VariablLengthIntegerDataInputStream s) throws IOException {
      MarkovChain c = new MarkovChain();
      long serialVersion = s.readVLong();
      if (10L != serialVersion) {
         throw new IOException("Invalid binary format version '" + serialVersion + "' of MarkovChain. Expected:" + 10L);
      } else {
         int markovOrder = s.readVInt();
         c.markovOrder = markovOrder;
         c.minSampleLen = s.readVLong();
         c.maxSampleLen = s.readVLong();
         c.sampleCount = s.readVLong();
         c.weighted = s.readBoolean();
         int dictSize = s.readVInt();
         ArrayList<String> dictionary = new ArrayList<>(dictSize);

         for (int i = 0; i < dictSize; i++) {
            dictionary.add(s.readUTF());
         }

         c.dictionary = dictionary;
         int hashmapSize = s.readVInt();
         int capacity = hashmapSize + 1;
         Map<MarkovChain.PrefixIF, IntArrayList> map = new HashMap<>(capacity);

         for (int i = 0; i < hashmapSize; i++) {
            int[] prefix = new int[markovOrder];

            for (int j = 0; j < prefix.length; j++) {
               prefix[j] = s.readVInt();
            }

            MarkovChain.PrefixIF key = MarkovChain.PrefixFactory.asImmutablePrefix(prefix);
            int arrayListLen = s.readInt();
            IntArrayList tmpList = new IntArrayList(arrayListLen);

            for (int j = 0; j < arrayListLen; j++) {
               int val = s.readVInt();
               tmpList.addInt(val);
            }

            map.put(key, tmpList);
         }

         c.statetab = map;
         c.makeDictionaryIndexLookup();
         c.initPrefix(markovOrder);
         return c;
      }
   }

   private void makeDictionaryIndexLookup() {
      int cap = (int)(this.dictionary.size() * 1 / 0.75);
      Map<String, Integer> dictionaryIndexLookup = new HashMap<>(cap);

      for (int i = 0; i < this.dictionary.size(); i++) {
         dictionaryIndexLookup.put(this.dictionary.get(i), i);
      }

      this.dictionaryIndexLookup = dictionaryIndexLookup;
   }

   private static synchronized void writeObject(MarkovChain.VariablLengthIntegerDataOutputStream s, MarkovChain c) throws IOException {
      s.writeVLong(10L);
      s.writeVInt(c.markovOrder);
      s.writeVLong(c.minSampleLen);
      s.writeVLong(c.maxSampleLen);
      s.writeVLong(c.sampleCount);
      s.writeBoolean(c.weighted);
      int dictSize = c.dictionary.size();
      s.writeVInt(dictSize);

      for (String e : c.dictionary) {
         s.writeUTF(e);
      }

      s.writeVInt(c.statetab.size());

      for (Entry<MarkovChain.PrefixIF, IntArrayList> e : c.statetab.entrySet()) {
         MarkovChain.PrefixIF p = e.getKey();

         for (int i = 0; i < c.markovOrder; i++) {
            s.writeVInt(p.get(i));
         }

         IntArrayList list = e.getValue();
         s.writeInt(list.size());

         for (int i = 0; i < list.size(); i++) {
            s.writeVInt(list.getInt(i));
         }
      }
   }

   private static synchronized void writeObject(DataOutputStream s, MarkovChain c) throws IOException {
      s.writeLong(10L);
      s.writeInt(c.markovOrder);
      s.writeLong(c.minSampleLen);
      s.writeLong(c.maxSampleLen);
      s.writeLong(c.sampleCount);
      s.writeBoolean(c.weighted);
      int dictSize = c.dictionary.size();
      s.writeInt(c.dictionary.size());

      for (String e : c.dictionary) {
         s.writeUTF(e);
      }

      boolean useShort = dictSize < 32767;
      s.writeInt(c.statetab.size());

      for (Entry<MarkovChain.PrefixIF, IntArrayList> e : c.statetab.entrySet()) {
         MarkovChain.PrefixIF p = e.getKey();

         for (int i = 0; i < c.markovOrder; i++) {
            if (useShort) {
               s.writeShort(p.get(i));
            } else {
               s.writeInt(p.get(i));
            }
         }

         IntArrayList list = e.getValue();
         s.writeInt(list.size());

         for (int ix = 0; ix < list.size(); ix++) {
            if (useShort) {
               s.writeShort(list.getInt(ix));
            } else {
               s.writeInt(list.getInt(ix));
            }
         }
      }
   }

   public List<String> getDictionary() {
      return Collections.unmodifiableList(this.dictionary);
   }

   public static void main(String[] args) throws Exception {
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      ObjectOutputStream os = new ObjectOutputStream(bos);
      ArrayList<Long> testdata = new ArrayList<>();
      long val = 1L;
      boolean useVlong = true;

      for (int i = 0; i < Long.toString(Long.MAX_VALUE).length(); i++) {
         System.out.println("write: " + val);
         if (useVlong) {
            MarkovChain.BinaryEncoding.writeVLong(os, val);
         } else {
            os.writeLong(val);
         }

         testdata.add(val);
         val *= 10L;
      }

      os.flush();
      os.close();
      byte[] bytes2 = bos.toByteArray();
      ByteArrayInputStream bin = new ByteArrayInputStream(bytes2);
      ObjectInputStream ois = new ObjectInputStream(bin);

      for (int i = 0; i < Long.toString(Long.MAX_VALUE).length(); i++) {
         long read;
         if (useVlong) {
            read = MarkovChain.BinaryEncoding.readVLong(ois);
         } else {
            read = ois.readLong();
         }

         System.out.println("equal: " + (read == testdata.get(i)) + " read: " + read + " expected:" + testdata.get(i));
      }

      System.out.println("bytes:" + bytes2.length);
      int samples = 2000;
      int markovOrder = 2;
      String file = "C:/Users/Michael/Desktop/stuff2/faust_utf8.txt";

      for (int x = 1; x <= 3; x++) {
         System.out.println("Markov order: " + x);
         MarkovChain myc = new MarkovChain(x);
         myc.addSample(new InputStreamReader(new FileInputStream(new File(file))));
         long prefixes = 0L;
         long min = Long.MAX_VALUE;
         long max = 0L;

         for (IntArrayList l : myc.statetab.values()) {
            int len = l.size();
            min = Math.min(min, (long)len);
            max = Math.max(max, (long)len);
            prefixes += len;
         }

         System.out.println("===================\n" + myc.toString() + "\n==================");
         System.out
            .println(
               "Weighted: " + myc.weighted + " States: " + myc.statetab.size() + " #suffixes: " + prefixes + " suffix list length min/max: " + min + "/" + max
            );
         System.out.println("Roots: " + myc.statetab.get(myc.prefix_start));
         System.out.println("Dict: " + myc.dictionary.size() + " dicttoInt: " + myc.dictionaryIndexLookup.size() + " intToDict: " + myc.dictionary.size());
         System.out.println(myc.dictionary);
         System.out.println(myc);
         System.out.println("OPTIMIZE");
         System.out.println(myc);
         byte[] bytes = myc.toBytes();
         System.out.println("SIZE: " + NumberUtils.formatBytes(bytes.length));
         MarkovChain var32 = null;
         var32 = fromBytes(bytes);
         bytes = null;
         Random rA = new PdgfDefaultRandom();
         new PdgfDefaultRandom(1234567L);
         FileWriter fw = null;

         for (int i = 0; i < 3; i++) {
            String a = var32.generate(samples, rA);
            if (fw != null) {
               fw.write(a);
               fw.write("\n");
            }

            System.out.println(a);
         }

         if (fw != null) {
            fw.close();
         }
      }

      for (int x = 0; x < 30; x++) {
         long myBuildTime = System.currentTimeMillis();
         MarkovChain mc = new MarkovChain(markovOrder);
         mc.addSample(new File(file));
         myBuildTime = System.currentTimeMillis() - myBuildTime;
         ImmutableMarkovChain imc = ImmutableMarkovChain.fromBytes(mc.toBytes());
         System.out.println(imc.getClass());
         long myGenerateTime = System.currentTimeMillis();
         Random r2 = new Random();
         long myLen = 0L;

         for (int i = 0; i < 100000; i++) {
            myLen += mc.generate(samples, r2).length();
         }

         myGenerateTime = System.currentTimeMillis() - myGenerateTime;
         long myGenerateTime2 = System.currentTimeMillis();
         long myLen2 = 0L;

         for (int i = 0; i < 100000; i++) {
            myLen2 += imc.generate(samples, r2).length();
         }

         myGenerateTime2 = System.currentTimeMillis() - myGenerateTime2;
         System.out
            .println(
               "build: "
                  + NumberUtils.formatTime(myBuildTime)
                  + "\nGenerate: mutable:"
                  + NumberUtils.formatTime(myGenerateTime)
                  + NumberUtils.formatBytesPerMillisecond(myGenerateTime, myLen)
                  + " immutable: "
                  + NumberUtils.formatTime(myGenerateTime2)
                  + " "
                  + NumberUtils.formatBytesPerMillisecond(myGenerateTime2, myLen2)
            );
      }
   }

   public static class BiGramPrefix implements MarkovChain.PrefixIF {
      private static final long serialVersionUID = 1118386066723694828L;
      int a;
      int b;

      public BiGramPrefix(int a, int b) {
         this.a = a;
         this.b = b;
      }

      public BiGramPrefix(MarkovChain.PrefixIF p) {
         if (p.length() != 2) {
            throw new IllegalArgumentException("Not a bigram, length '" + p.length() + "' was != 2");
         } else {
            this.a = p.get(0);
            this.b = p.get(1);
         }
      }

      private BiGramPrefix(int[] prefix) {
         this.a = prefix[0];
         this.b = prefix[1];
      }

      @Override
      public int length() {
         return 2;
      }

      @Override
      public int get(int i) {
         return i == 0 ? this.a : this.b;
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();
         this.toString(sb);
         return sb.toString();
      }

      @Override
      public void toString(StringBuilder buf) {
         buf.append(this.a).append(' ').append(this.b);
      }

      @Override
      public int hashCode() {
         return (31 + this.a) * 31 + this.b;
      }

      @Override
      public boolean equals(Object o) {
         if (!(o instanceof MarkovChain.PrefixIF)) {
            return false;
         } else if (o instanceof MarkovChain.BiGramPrefix) {
            MarkovChain.BiGramPrefix other = (MarkovChain.BiGramPrefix)o;
            return this.a == other.a && this.b == other.b;
         } else {
            MarkovChain.PrefixIF other = (MarkovChain.PrefixIF)o;
            return this.a == other.get(0) && this.b == other.get(1);
         }
      }

      @Override
      public void shiftWindow(int word) {
         this.a = this.b;
         this.b = word;
      }
   }

   public static class BinaryEncoding {
      public static final void writeVInt(OutputStream os, int i) throws IOException {
         while ((i & -128) != 0) {
            os.write((byte)(i & 127 | 128));
            i >>>= 7;
         }

         os.write((byte)i);
      }

      public static final void writeVLong(OutputStream os, long i) throws IOException {
         assert i >= 0L;

         while ((i & -128L) != 0L) {
            os.write((byte)(i & 127L | 128L));
            i >>>= 7;
         }

         os.write((byte)i);
      }

      public static int readVInt(InputStream is) throws IOException {
         byte b = (byte)is.read();
         if (b >= 0) {
            return b;
         } else {
            int i = b & 127;
            b = (byte)is.read();
            i |= (b & 127) << 7;
            if (b >= 0) {
               return i;
            } else {
               b = (byte)is.read();
               i |= (b & 127) << 14;
               if (b >= 0) {
                  return i;
               } else {
                  b = (byte)is.read();
                  i |= (b & 127) << 21;
                  if (b >= 0) {
                     return i;
                  } else {
                     b = (byte)is.read();
                     i |= (b & 15) << 28;
                     if ((b & 240) == 0) {
                        return i;
                     } else {
                        throw new IOException("Invalid vInt detected (too many bits)");
                     }
                  }
               }
            }
         }
      }

      public static long readVLong(InputStream is) throws IOException {
         byte b = (byte)is.read();
         if (b >= 0) {
            return b;
         } else {
            long i = b & 127L;
            b = (byte)is.read();
            i |= (b & 127L) << 7;
            if (b >= 0) {
               return i;
            } else {
               b = (byte)is.read();
               i |= (b & 127L) << 14;
               if (b >= 0) {
                  return i;
               } else {
                  b = (byte)is.read();
                  i |= (b & 127L) << 21;
                  if (b >= 0) {
                     return i;
                  } else {
                     b = (byte)is.read();
                     i |= (b & 127L) << 28;
                     if (b >= 0) {
                        return i;
                     } else {
                        b = (byte)is.read();
                        i |= (b & 127L) << 35;
                        if (b >= 0) {
                           return i;
                        } else {
                           b = (byte)is.read();
                           i |= (b & 127L) << 42;
                           if (b >= 0) {
                              return i;
                           } else {
                              b = (byte)is.read();
                              i |= (b & 127L) << 49;
                              if (b >= 0) {
                                 return i;
                              } else {
                                 b = (byte)is.read();
                                 i |= (b & 127L) << 56;
                                 if (b >= 0) {
                                    return i;
                                 } else {
                                    throw new IOException("Invalid vLong detected (negative values disallowed)");
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static class CircularArrayBuffer<E> implements List<E>, Cloneable, Serializable {
      Object[] items;
      int capacity;
      int takeIndex;
      int putIndex;
      int count;

      public CircularArrayBuffer(int capacity) {
         this.items = new Object[capacity];
         this.capacity = capacity;
      }

      public CircularArrayBuffer(MarkovChain.CircularArrayBuffer<E> src) {
         this.items = Arrays.copyOf(src.items, src.capacity);
         this.capacity = src.capacity;
         this.count = src.count;
         this.takeIndex = src.takeIndex;
         this.putIndex = src.putIndex;
      }

      final int inc(int i) {
         i++;
         return i == this.capacity ? 0 : i;
      }

      final int dec(int i) {
         return (i == 0 ? this.capacity : i) - 1;
      }

      final int pos(int pointer, int pos) {
         pointer += pos;
         return pointer >= this.capacity ? pointer - this.capacity : pointer;
      }

      final E itemAt(int i) {
         return (E)this.items[i];
      }

      private void checkNotNull(Object v) {
         if (v == null) {
            throw new NullPointerException();
         }
      }

      private void insert(E x) {
         this.items[this.putIndex] = x;
         this.putIndex = this.inc(this.putIndex);
         this.count++;
      }

      private E extract() {
         Object[] items = this.items;
         E x = (E)items[this.takeIndex];
         items[this.takeIndex] = null;
         this.takeIndex = this.inc(this.takeIndex);
         this.count--;
         return x;
      }

      void removeAt(int i) {
         Object[] items = this.items;
         if (i == this.takeIndex) {
            items[this.takeIndex] = null;
            this.takeIndex = this.inc(this.takeIndex);
         } else {
            while (true) {
               int nexti = this.inc(i);
               if (nexti == this.putIndex) {
                  items[i] = null;
                  this.putIndex = i;
                  break;
               }

               items[i] = items[nexti];
               i = nexti;
            }
         }

         this.count--;
      }

      @Override
      public int size() {
         return this.count;
      }

      public int remainingCapacity() {
         return this.items.length - this.count;
      }

      public void addRemove(E newItem) {
         Object[] items = this.items;
         E x = (E)items[this.takeIndex];
         items[this.takeIndex] = null;
         this.takeIndex = this.inc(this.takeIndex);
         this.count--;
      }

      @Override
      public boolean remove(Object o) {
         if (o == null) {
            return false;
         } else {
            Object[] items = this.items;
            int i = this.takeIndex;

            for (int k = this.count; k > 0; k--) {
               if (o.equals(items[i])) {
                  this.removeAt(i);
                  return true;
               }

               i = this.inc(i);
            }

            return false;
         }
      }

      @Override
      public boolean contains(Object o) {
         if (o == null) {
            return false;
         } else {
            Object[] items = this.items;
            int i = this.takeIndex;

            for (int k = this.count; k > 0; k--) {
               if (o.equals(items[i])) {
                  return true;
               }

               i = this.inc(i);
            }

            return false;
         }
      }

      @Override
      public Object[] toArray() {
         Object[] items = this.items;
         int count = this.count;
         Object[] a = new Object[count];
         int i = this.takeIndex;

         for (int k = 0; k < count; k++) {
            a[k] = items[i];
            i = this.inc(i);
         }

         return a;
      }

      public MarkovChain.CircularArrayBuffer<E> clone() {
         return new MarkovChain.CircularArrayBuffer<>(this);
      }

      @Override
      public <T> T[] toArray(T[] a) {
         Object[] items = this.items;
         int count = this.count;
         int len = a.length;
         if (len < count) {
            a = (T[])Array.newInstance(a.getClass().getComponentType(), count);
         }

         int i = this.takeIndex;

         for (int k = 0; k < count; k++) {
            a[k] = (T)items[i];
            i = this.inc(i);
         }

         if (len > count) {
            a[count] = null;
         }

         return a;
      }

      @Override
      public String toString() {
         int k = this.count;
         if (k == 0) {
            return "[]";
         } else {
            StringBuilder sb = new StringBuilder();
            sb.append('[');
            int i = this.takeIndex;

            while (true) {
               Object e = this.items[i];
               sb.append(e == this ? "(this Collection)" : e);
               if (--k == 0) {
                  return sb.append(']').toString();
               }

               sb.append(',').append(' ');
               i = this.inc(i);
            }
         }
      }

      @Override
      public void clear() {
         Object[] items = this.items;
         int i = this.takeIndex;

         for (int k = this.count; k > 0; k--) {
            items[i] = null;
            i = this.inc(i);
         }

         this.count = 0;
         this.putIndex = 0;
         this.takeIndex = 0;
      }

      @Override
      public boolean isEmpty() {
         return this.count == 0;
      }

      @Override
      public boolean add(E e) {
         this.insert(e);
         return true;
      }

      @Override
      public boolean containsAll(Collection<?> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public boolean addAll(Collection<? extends E> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public boolean addAll(int index, Collection<? extends E> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public boolean removeAll(Collection<?> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public boolean retainAll(Collection<?> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public E get(int index) {
         return (E)this.items[this.pos(this.takeIndex, index)];
      }

      @Override
      public E set(int index, E element) {
         this.items[this.pos(this.takeIndex, index)] = element;
         return null;
      }

      @Override
      public void add(int index, E element) {
         this.items[this.pos(this.takeIndex, index)] = element;
      }

      @Override
      public E remove(int index) {
         if (index == 0) {
            return this.extract();
         } else {
            throw new UnsupportedOperationException("index > 1: " + index);
         }
      }

      @Override
      public int indexOf(Object o) {
         throw new UnsupportedOperationException();
      }

      @Override
      public int lastIndexOf(Object o) {
         throw new UnsupportedOperationException();
      }

      @Override
      public List<E> subList(int fromIndex, int toIndex) {
         throw new UnsupportedOperationException();
      }

      @Override
      public Iterator<E> iterator() {
         return new MarkovChain.CircularArrayBuffer.Itr();
      }

      @Override
      public ListIterator<E> listIterator() {
         return (ListIterator<E>)this.iterator();
      }

      @Override
      public ListIterator<E> listIterator(int index) {
         throw new UnsupportedOperationException();
      }

      @Override
      public int hashCode() {
         int h = 1;

         for (int i = 0; i < this.items.length; i++) {
            h = (h << 5) - h + this.get(i).hashCode();
         }

         return h;
      }

      @Override
      public boolean equals(Object obj) {
         if (obj instanceof MarkovChain.CircularArrayBuffer) {
            MarkovChain.CircularArrayBuffer other = (MarkovChain.CircularArrayBuffer)obj;
            if (other.capacity == this.capacity) {
               for (int i = 0; i < this.capacity; i++) {
                  if (!other.get(i).equals(this.get(i))) {
                     return false;
                  }
               }

               return true;
            }
         }

         return false;
      }

      private class Itr implements Iterator<E> {
         private int remaining;
         private int nextIndex;
         private E nextItem;
         private E lastItem;
         private int lastRet = -1;

         Itr() {
            if ((this.remaining = CircularArrayBuffer.this.count) > 0) {
               this.nextItem = CircularArrayBuffer.this.itemAt(this.nextIndex = CircularArrayBuffer.this.takeIndex);
            }
         }

         @Override
         public boolean hasNext() {
            return this.remaining > 0;
         }

         @Override
         public E next() {
            if (this.remaining <= 0) {
               throw new NoSuchElementException();
            } else {
               this.lastRet = this.nextIndex;
               E x = CircularArrayBuffer.this.itemAt(this.nextIndex);
               if (x == null) {
                  x = this.nextItem;
                  this.lastItem = null;
               } else {
                  this.lastItem = x;
               }

               while (
                  --this.remaining > 0
                     && (this.nextItem = CircularArrayBuffer.this.itemAt(this.nextIndex = CircularArrayBuffer.this.inc(this.nextIndex))) == null
               ) {
               }

               return x;
            }
         }

         @Override
         public void remove() {
            int i = this.lastRet;
            if (i == -1) {
               throw new IllegalStateException();
            } else {
               this.lastRet = -1;
               E x = this.lastItem;
               this.lastItem = null;
               if (x != null && x == CircularArrayBuffer.this.items[i]) {
                  boolean removingHead = i == CircularArrayBuffer.this.takeIndex;
                  CircularArrayBuffer.this.removeAt(i);
                  if (!removingHead) {
                     this.nextIndex = CircularArrayBuffer.this.dec(this.nextIndex);
                  }
               }
            }
         }
      }
   }

   public static class CircularIntBuffer implements List<Integer>, Cloneable, Serializable {
      int[] items;
      int capacity;
      int takeIndex;
      int putIndex;
      int count;

      public CircularIntBuffer(int capacity) {
         this.items = new int[capacity];
         this.capacity = capacity;
      }

      public CircularIntBuffer(MarkovChain.CircularIntBuffer src) {
         this.items = Arrays.copyOf(src.items, src.capacity);
         this.capacity = src.capacity;
         this.count = src.count;
         this.takeIndex = src.takeIndex;
         this.putIndex = src.putIndex;
      }

      final int inc(int i) {
         i++;
         return i == this.capacity ? 0 : i;
      }

      final int dec(int i) {
         return (i == 0 ? this.capacity : i) - 1;
      }

      final int pos(int pointer, int pos) {
         pointer += pos;
         return pointer >= this.capacity ? pointer - this.capacity : pointer;
      }

      final int itemAt(int i) {
         return this.items[i];
      }

      private void checkNotNull(Object v) {
         if (v == null) {
            throw new NullPointerException();
         }
      }

      private void insert(int x) {
         this.items[this.putIndex] = x;
         this.putIndex = this.inc(this.putIndex);
         this.count++;
      }

      private int extract() {
         int[] items = this.items;
         int x = items[this.takeIndex];
         items[this.takeIndex] = 0;
         this.takeIndex = this.inc(this.takeIndex);
         this.count--;
         return x;
      }

      void removeAt(int i) {
         int[] items = this.items;
         if (i == this.takeIndex) {
            items[this.takeIndex] = 0;
            this.takeIndex = this.inc(this.takeIndex);
         } else {
            while (true) {
               int nexti = this.inc(i);
               if (nexti == this.putIndex) {
                  items[i] = 0;
                  this.putIndex = i;
                  break;
               }

               items[i] = items[nexti];
               i = nexti;
            }
         }

         this.count--;
      }

      @Override
      public int size() {
         return this.count;
      }

      public Integer get(int index) {
         return this.items[this.pos(this.takeIndex, index)];
      }

      public int getInt(int index) {
         return this.items[this.pos(this.takeIndex, index)];
      }

      public Integer set(int index, Integer element) {
         this.items[this.pos(this.takeIndex, index)] = element;
         return null;
      }

      public void setInt(int index, int element) {
         this.items[this.pos(this.takeIndex, index)] = element;
      }

      public boolean add(Integer e) {
         this.insert(e);
         return true;
      }

      public boolean addInt(int e) {
         this.insert(e);
         return true;
      }

      public void add(int index, Integer element) {
         this.items[this.pos(this.takeIndex, index)] = element;
      }

      public void addInt(int index, int element) {
         this.items[this.pos(this.takeIndex, index)] = element;
      }

      public int removeInt(int index) {
         if (index == 0) {
            return this.extract();
         } else {
            throw new UnsupportedOperationException("index > 1: " + index);
         }
      }

      public Integer remove(int index) {
         if (index == 0) {
            return this.extract();
         } else {
            throw new UnsupportedOperationException("index > 1: " + index);
         }
      }

      @Override
      public int indexOf(Object o) {
         throw new UnsupportedOperationException();
      }

      @Override
      public int lastIndexOf(Object o) {
         throw new UnsupportedOperationException();
      }

      public int remainingCapacity() {
         return this.items.length - this.count;
      }

      @Override
      public boolean remove(Object o) {
         if (o == null) {
            return false;
         } else {
            int[] items = this.items;
            int i = this.takeIndex;

            for (int k = this.count; k > 0; k--) {
               if (o.equals(items[i])) {
                  this.removeAt(i);
                  return true;
               }

               i = this.inc(i);
            }

            return false;
         }
      }

      @Override
      public boolean contains(Object o) {
         if (o == null) {
            return false;
         } else {
            int[] items = this.items;
            int i = this.takeIndex;

            for (int k = this.count; k > 0; k--) {
               if (o.equals(items[i])) {
                  return true;
               }

               i = this.inc(i);
            }

            return false;
         }
      }

      @Override
      public Object[] toArray() {
         int[] items = this.items;
         int count = this.count;
         Object[] a = new Object[count];
         int i = this.takeIndex;

         for (int k = 0; k < count; k++) {
            a[k] = items[i];
            i = this.inc(i);
         }

         return a;
      }

      @Override
      public String toString() {
         int k = this.count;
         if (k == 0) {
            return "[]";
         } else {
            StringBuilder sb = new StringBuilder();
            sb.append('[');
            int i = this.takeIndex;

            while (true) {
               Object e = this.items[i];
               sb.append(e == this ? "(this Collection)" : e);
               if (--k == 0) {
                  return sb.append(']').toString();
               }

               sb.append(',').append(' ');
               i = this.inc(i);
            }
         }
      }

      @Override
      public void clear() {
         int[] items = this.items;
         int i = this.takeIndex;

         for (int k = this.count; k > 0; k--) {
            items[i] = 0;
            i = this.inc(i);
         }

         this.count = 0;
         this.putIndex = 0;
         this.takeIndex = 0;
      }

      @Override
      public boolean isEmpty() {
         return this.count == 0;
      }

      @Override
      public boolean containsAll(Collection<?> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public boolean removeAll(Collection<?> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public boolean retainAll(Collection<?> c) {
         throw new UnsupportedOperationException();
      }

      @Override
      public List<Integer> subList(int fromIndex, int toIndex) {
         throw new UnsupportedOperationException();
      }

      @Override
      public Iterator<Integer> iterator() {
         return new MarkovChain.CircularIntBuffer.Itr();
      }

      @Override
      public ListIterator<Integer> listIterator() {
         return (ListIterator<Integer>)this.iterator();
      }

      @Override
      public ListIterator<Integer> listIterator(int index) {
         throw new UnsupportedOperationException();
      }

      @Override
      public int hashCode() {
         int h = 1;

         for (int i = 0; i < this.items.length; i++) {
            h = (h << 5) - h + this.getInt(i);
         }

         return h;
      }

      @Override
      public boolean equals(Object obj) {
         if (obj instanceof MarkovChain.CircularIntBuffer) {
            MarkovChain.CircularIntBuffer other = (MarkovChain.CircularIntBuffer)obj;
            if (other.capacity == this.capacity) {
               for (int i = 0; i < this.capacity; i++) {
                  if (other.getInt(i) != this.getInt(i)) {
                     return false;
                  }
               }

               return true;
            }
         }

         return false;
      }

      @Override
      public Object clone() {
         return new MarkovChain.CircularIntBuffer(this);
      }

      @Override
      public <T> T[] toArray(T[] a) {
         return null;
      }

      @Override
      public boolean addAll(Collection<? extends Integer> c) {
         return false;
      }

      @Override
      public boolean addAll(int index, Collection<? extends Integer> c) {
         return false;
      }

      private class Itr implements Iterator<Integer> {
         private int remaining;
         private int nextIndex;
         private Integer nextItem;
         private Integer lastItem;
         private int lastRet = -1;

         Itr() {
            if ((this.remaining = CircularIntBuffer.this.count) > 0) {
               this.nextItem = CircularIntBuffer.this.itemAt(this.nextIndex = CircularIntBuffer.this.takeIndex);
            }
         }

         @Override
         public boolean hasNext() {
            return this.remaining > 0;
         }

         public Integer next() {
            if (this.remaining <= 0) {
               throw new NoSuchElementException();
            } else {
               this.lastRet = this.nextIndex;
               Integer x = CircularIntBuffer.this.itemAt(this.nextIndex);
               if (x == null) {
                  x = this.nextItem;
                  this.lastItem = null;
               } else {
                  this.lastItem = x;
               }

               while (
                  --this.remaining > 0 && (this.nextItem = CircularIntBuffer.this.itemAt(this.nextIndex = CircularIntBuffer.this.inc(this.nextIndex))) == null
               ) {
               }

               return x;
            }
         }

         @Override
         public void remove() {
            int i = this.lastRet;
            if (i == -1) {
               throw new IllegalStateException();
            } else {
               this.lastRet = -1;
               Integer x = this.lastItem;
               this.lastItem = null;
               if (x != null && x == CircularIntBuffer.this.items[i]) {
                  boolean removingHead = i == CircularIntBuffer.this.takeIndex;
                  CircularIntBuffer.this.removeAt(i);
                  if (!removingHead) {
                     this.nextIndex = CircularIntBuffer.this.dec(this.nextIndex);
                  }
               }
            }
         }
      }
   }

   public static class CircularListWrapper<E> implements List<E>, Cloneable, Serializable {
      private List<E> l;
      private int capacity;

      public CircularListWrapper(List<E> source, int capacity) {
         this.l = source;
         this.capacity = capacity;
      }

      @Override
      public String toString() {
         return this.l.toString();
      }

      public List<E> getSource() {
         return this.l;
      }

      @Override
      public int size() {
         return this.l.size();
      }

      @Override
      public boolean isEmpty() {
         return this.l.isEmpty();
      }

      @Override
      public boolean contains(Object o) {
         return this.l.contains(o);
      }

      @Override
      public Iterator<E> iterator() {
         return this.l.iterator();
      }

      @Override
      public Object[] toArray() {
         return this.l.toArray();
      }

      @Override
      public <T> T[] toArray(T[] a) {
         return (T[])this.l.toArray(a);
      }

      @Override
      public boolean add(E e) {
         if (this.l.size() == this.capacity) {
            this.l.remove(0);
         }

         return this.l.add(e);
      }

      @Override
      public boolean remove(Object o) {
         return this.l.remove(o);
      }

      @Override
      public boolean containsAll(Collection<?> c) {
         return this.l.containsAll(c);
      }

      @Override
      public boolean addAll(Collection<? extends E> c) {
         int toadd = c.size();
         int toDelete = this.capacity - this.l.size();

         for (int i = 0; i < toDelete; i++) {
            this.l.remove(0);
         }

         return this.l.addAll(c);
      }

      @Override
      public boolean addAll(int index, Collection<? extends E> c) {
         return this.l.addAll(index, c);
      }

      @Override
      public boolean removeAll(Collection<?> c) {
         return this.l.removeAll(c);
      }

      @Override
      public boolean retainAll(Collection<?> c) {
         return this.l.retainAll(c);
      }

      @Override
      public void clear() {
         this.l.clear();
      }

      @Override
      public boolean equals(Object o) {
         return this.l.equals(o);
      }

      @Override
      public int hashCode() {
         return this.l.hashCode();
      }

      @Override
      public E get(int index) {
         return this.l.get(index);
      }

      @Override
      public E set(int index, E element) {
         return this.l.set(index, element);
      }

      @Override
      public void add(int index, E element) {
         this.l.add(index, element);
      }

      @Override
      public E remove(int index) {
         return this.l.remove(index);
      }

      @Override
      public int indexOf(Object o) {
         return this.l.indexOf(o);
      }

      @Override
      public int lastIndexOf(Object o) {
         return this.l.lastIndexOf(o);
      }

      @Override
      public ListIterator<E> listIterator() {
         return this.l.listIterator();
      }

      @Override
      public ListIterator<E> listIterator(int index) {
         return this.l.listIterator(index);
      }

      @Override
      public List<E> subList(int fromIndex, int toIndex) {
         return this.l.subList(fromIndex, toIndex);
      }

      @Override
      public Object clone() {
         return new MarkovChain.CircularListWrapper<>(this.l, this.capacity);
      }
   }

   public static class ImmutableBiGramPrefix extends MarkovChain.BiGramPrefix {
      private static final long serialVersionUID = 1118386066723694828L;

      public ImmutableBiGramPrefix(int a, int b) {
         super(a, b);
      }

      public ImmutableBiGramPrefix(MarkovChain.PrefixIF p) {
         super(p);
      }

      private ImmutableBiGramPrefix(int[] prefix) {
         super(prefix);
      }

      @Override
      public void shiftWindow(int word) {
         throw new UnsupportedOperationException("Immutable");
      }
   }

   public static class ImmutableBiGramShortPrefix implements MarkovChain.PrefixIF {
      private static final long serialVersionUID = 1118386066723694828L;
      short a;
      short b;

      public ImmutableBiGramShortPrefix(short a, short b) {
         this.a = a;
         this.b = b;
      }

      public ImmutableBiGramShortPrefix(MarkovChain.PrefixIF p) {
         this((short)p.get(0), (short)p.get(1));
      }

      private ImmutableBiGramShortPrefix(short[] prefix) {
         this(prefix[0], prefix[1]);
      }

      @Override
      public void shiftWindow(int word) {
         throw new UnsupportedOperationException("Immutable");
      }

      @Override
      public int length() {
         return 2;
      }

      @Override
      public int get(int i) {
         return i == 0 ? this.a : this.b;
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();
         this.toString(sb);
         return sb.toString();
      }

      @Override
      public void toString(StringBuilder buf) {
         buf.append(this.a).append(' ').append(this.b);
      }

      @Override
      public int hashCode() {
         return (31 + this.a) * 31 + this.b;
      }

      @Override
      public boolean equals(Object o) {
         if (!(o instanceof MarkovChain.PrefixIF)) {
            return false;
         } else {
            MarkovChain.PrefixIF other = (MarkovChain.PrefixIF)o;
            return this.a == other.get(0) && this.b == other.get(1);
         }
      }
   }

   public static class ImmutablePrefix implements MarkovChain.PrefixIF {
      private static final long serialVersionUID = 3216253003397653332L;
      private int[] v;

      private ImmutablePrefix() {
      }

      public ImmutablePrefix(MarkovChain.PrefixIF p) {
         int len = p.length();
         int[] tmp = new int[len];

         for (int i = 0; i < tmp.length; i++) {
            int s = p.get(i);
            tmp[i] = s;
         }

         this.v = tmp;
      }

      private static int calcHashcode(int[] v) {
         int hashCode = 1;

         for (int i = 0; i < v.length; i++) {
            hashCode = 31 * hashCode + v[i];
         }

         return hashCode;
      }

      public ImmutablePrefix(int nPREF, int nonword) {
         int[] tmp = new int[nPREF];

         for (int i = 0; i < tmp.length; i++) {
            tmp[i] = nonword;
         }

         this.v = tmp;
      }

      private ImmutablePrefix(int[] tmp) {
         this.v = tmp;
      }

      @Override
      public int length() {
         return this.v.length;
      }

      @Override
      public int get(int i) {
         return this.v[i];
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof MarkovChain.ImmutablePrefix) {
            MarkovChain.ImmutablePrefix p = (MarkovChain.ImmutablePrefix)o;
            return Arrays.equals(p.v, this.v);
         } else {
            if (o instanceof MarkovChain.PrefixIF) {
               MarkovChain.PrefixIF p = (MarkovChain.PrefixIF)o;
               int len = p.length();
               if (len == this.v.length) {
                  for (int i = 0; i < len; i++) {
                     if (p.get(i) != this.v[i]) {
                        return false;
                     }
                  }

                  return true;
               }
            }

            return false;
         }
      }

      @Override
      public int hashCode() {
         return calcHashcode(this.v);
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();
         this.toString(sb);
         return sb.toString();
      }

      @Override
      public void toString(StringBuilder buf) {
         int i_max = this.v.length - 1;
         int i = 0;

         while (true) {
            buf.append(this.v[i]);
            if (i == i_max) {
               return;
            }

            buf.append(' ');
            i++;
         }
      }

      @Override
      public void shiftWindow(int word) {
         throw new UnsupportedOperationException("Immutable");
      }

      private void readObject(ObjectInputStream s) throws ClassNotFoundException, IOException {
         int len = s.readInt();
         int[] tmp = new int[len];

         for (int i = 0; i < tmp.length; i++) {
            int e = s.readInt();
            tmp[i] = e;
         }

         this.v = tmp;
      }

      private static MarkovChain.ImmutablePrefix readObject(ObjectInputStream s, boolean useShort, int markovOrder) throws ClassNotFoundException, IOException {
         int[] tmp = new int[markovOrder];

         for (int i = 0; i < markovOrder; i++) {
            int e;
            if (useShort) {
               e = s.readShort();
            } else {
               e = s.readInt();
            }

            tmp[i] = e;
         }

         return new MarkovChain.ImmutablePrefix(tmp);
      }

      private synchronized void writeObject(ObjectOutputStream s) throws IOException {
         s.writeInt(this.v.length);
         this.writeObject(s, false, this.v.length);
      }

      private synchronized void writeObject(ObjectOutputStream s, boolean useShort, int markovOrder) throws IOException {
         for (int i = 0; i < markovOrder; i++) {
            if (useShort) {
               s.writeShort(this.v[i]);
            } else {
               s.writeInt(this.v[i]);
            }
         }
      }
   }

   public static class ImmutableShortPrefix implements MarkovChain.PrefixIF {
      private static final long serialVersionUID = 3216253003397653332L;
      private short[] v;

      private ImmutableShortPrefix() {
      }

      public ImmutableShortPrefix(MarkovChain.PrefixIF p) {
         int len = p.length();
         short[] tmp = new short[len];

         for (int i = 0; i < tmp.length; i++) {
            int s = p.get(i);
            tmp[i] = (short)s;
         }

         this.v = tmp;
      }

      private static int calcHashcode(short[] v) {
         int hashCode = 1;

         for (int i = 0; i < v.length; i++) {
            hashCode = 31 * hashCode + v[i];
         }

         return hashCode;
      }

      public ImmutableShortPrefix(int nPREF, int nonword) {
         short[] tmp = new short[nPREF];

         for (int i = 0; i < tmp.length; i++) {
            tmp[i] = (short)nonword;
         }

         this.v = tmp;
      }

      private ImmutableShortPrefix(short[] src) {
         short[] tmp = new short[src.length];

         for (int i = 0; i < tmp.length; i++) {
            tmp[i] = src[i];
         }

         this.v = tmp;
      }

      @Override
      public int length() {
         return this.v.length;
      }

      @Override
      public int get(int i) {
         return this.v[i];
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof MarkovChain.ImmutableShortPrefix) {
            MarkovChain.ImmutableShortPrefix p = (MarkovChain.ImmutableShortPrefix)o;
            return Arrays.equals(p.v, this.v);
         } else {
            if (o instanceof MarkovChain.PrefixIF) {
               MarkovChain.PrefixIF p = (MarkovChain.PrefixIF)o;
               int len = p.length();
               if (len == this.v.length) {
                  for (int i = 0; i < len; i++) {
                     if (p.get(i) != this.v[i]) {
                        return false;
                     }
                  }

                  return true;
               }
            }

            return false;
         }
      }

      @Override
      public int hashCode() {
         return calcHashcode(this.v);
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();
         this.toString(sb);
         return sb.toString();
      }

      @Override
      public void toString(StringBuilder buf) {
         int i_max = this.v.length - 1;
         int i = 0;

         while (true) {
            buf.append(this.v[i]);
            if (i == i_max) {
               return;
            }

            buf.append(' ');
            i++;
         }
      }

      @Override
      public void shiftWindow(int word) {
         throw new UnsupportedOperationException("Immutable");
      }
   }

   public static class LuceneWhitespaceTokenizer implements MarkovChain.Tokenizer {
      private TokenStream tokenStream;

      @Override
      public void reset(Reader r) throws IOException {
         this.tokenStream = MarkovChain.LuceneWhitespaceTokenizer.WhiteSpaceAnalyzer.INSTANCE.tokenStream(null, r);
      }

      @Override
      public boolean incrementToken() throws IOException {
         return this.tokenStream.incrementToken();
      }

      @Override
      public String getToken() {
         return ((CharTermAttribute)this.tokenStream.getAttribute(CharTermAttribute.class)).toString();
      }

      @Override
      public void close() throws IOException {
         this.tokenStream.close();
      }

      public static class WhiteSpaceAnalyzer extends Analyzer {
         public static final Analyzer INSTANCE = new MarkovChain.LuceneWhitespaceTokenizer.WhiteSpaceAnalyzer();

         protected TokenStreamComponents createComponents(String arg0, Reader arg1) {
            return new TokenStreamComponents(new WhitespaceTokenizer(Version.LUCENE_4_9, arg1));
         }
      }
   }

   public static class MuteablePrefix implements MarkovChain.PrefixIF {
      private static final long serialVersionUID = -3529614629477137856L;
      private MarkovChain.CircularArrayBuffer<Integer> pref;

      MuteablePrefix(MarkovChain.MuteablePrefix p) {
         this.pref = p.pref.clone();
      }

      MuteablePrefix(MarkovChain.PrefixIF p) {
         if (p instanceof MarkovChain.MuteablePrefix) {
            this.pref = ((MarkovChain.MuteablePrefix)p).pref.clone();
         } else {
            this.pref = new MarkovChain.CircularArrayBuffer<>(p.length());

            for (int i = 0; i < p.length(); i++) {
               this.pref.add(p.get(i));
            }
         }
      }

      MuteablePrefix(int n, Integer str) {
         this.pref = new MarkovChain.CircularArrayBuffer<>(n);

         for (int i = 0; i < n; i++) {
            this.pref.add(str);
         }
      }

      @Override
      public int get(int i) {
         return this.pref.get(i);
      }

      @Override
      public int hashCode() {
         return this.pref.hashCode();
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof MarkovChain.MuteablePrefix) {
            MarkovChain.MuteablePrefix p = (MarkovChain.MuteablePrefix)o;
            return this.pref.equals(p.pref);
         } else {
            if (o instanceof MarkovChain.PrefixIF) {
               MarkovChain.PrefixIF p = (MarkovChain.PrefixIF)o;
               int len = p.length();
               if (len == this.pref.size()) {
                  for (int i = 0; i < len; i++) {
                     if (p.get(i) != this.pref.get(i)) {
                        return false;
                     }
                  }

                  return true;
               }
            }

            return false;
         }
      }

      @Override
      public String toString() {
         StringBuilder out = new StringBuilder();
         this.toString(out);
         return out.toString();
      }

      @Override
      public void toString(StringBuilder buf) {
         int imax = this.pref.size() - 1;
         int i = 0;

         while (true) {
            buf.append(this.pref.get(i));
            if (i == imax) {
               return;
            }

            buf.append(' ');
            i++;
         }
      }

      @Override
      public int length() {
         return this.pref.size();
      }

      @Override
      public void shiftWindow(int word) {
         this.pref.remove(0);
         this.pref.add(word);
      }
   }

   public static class PrefixFactory {
      public static MarkovChain.PrefixIF getPrefix(int markovOrder, int nonWord) {
         return (MarkovChain.PrefixIF)(markovOrder == 2 ? new MarkovChain.BiGramPrefix(nonWord, nonWord) : new MarkovChain.MuteablePrefix(markovOrder, nonWord));
      }

      public static MarkovChain.PrefixIF getPrefix(MarkovChain.PrefixIF p) {
         return (MarkovChain.PrefixIF)(p.length() == 2 ? new MarkovChain.BiGramPrefix(p) : new MarkovChain.MuteablePrefix(p));
      }

      public static MarkovChain.PrefixIF asImmutablePrefix(int[] prefix) {
         return (MarkovChain.PrefixIF)(prefix.length == 2 ? new MarkovChain.ImmutableBiGramPrefix(prefix) : new MarkovChain.ImmutablePrefix(prefix));
      }

      public static MarkovChain.PrefixIF asImmutablePrefix(MarkovChain.PrefixIF p) {
         return (MarkovChain.PrefixIF)(p.length() == 2 ? new MarkovChain.ImmutableBiGramPrefix(p) : new MarkovChain.ImmutablePrefix(p));
      }

      public static MarkovChain.PrefixIF asImmutablePrefix(short[] p) {
         return (MarkovChain.PrefixIF)(p.length == 2 ? new MarkovChain.ImmutableBiGramShortPrefix(p) : new MarkovChain.ImmutableShortPrefix(p));
      }
   }

   public interface PrefixIF extends Serializable {
      int length();

      int get(int var1);

      @Override
      int hashCode();

      @Override
      boolean equals(Object var1);

      void toString(StringBuilder var1);

      void shiftWindow(int var1);
   }

   private static class SimpleWhitespaceAndPunctuationTokenizer implements MarkovChain.Tokenizer {
      private StreamTokenizer tokenizer;
      private boolean subToken = false;
      private String token;

      @Override
      public boolean incrementToken() throws IOException {
         if (this.subToken) {
            this.subToken = false;
            int len = this.tokenizer.sval.length();
            this.token = this.tokenizer.sval.substring(len - 1, len);
            return true;
         } else {
            boolean hasTokens = this.tokenizer.nextToken() != -1;
            if (hasTokens) {
               this.token = this.tokenizer.sval;
               if (this.hasSubTokens(this.token)) {
                  this.token = this.token.substring(0, this.token.length() - 1);
                  this.subToken = true;
               }
            }

            return hasTokens;
         }
      }

      private boolean hasSubTokens(String token) {
         int t = token.charAt(token.length() - 1);
         return t >= 33 && t <= 47;
      }

      @Override
      public String getToken() {
         return this.token;
      }

      @Override
      public void reset(Reader r) {
         StreamTokenizer tokenizer = new StreamTokenizer(r);
         tokenizer.resetSyntax();
         tokenizer.wordChars(0, 65535);
         tokenizer.whitespaceChars(0, 32);
         this.tokenizer = tokenizer;
      }

      @Override
      public void close() {
      }
   }

   private static class SimpleWhitespaceTokenizer implements MarkovChain.Tokenizer {
      private StreamTokenizer tokenizer;

      private SimpleWhitespaceTokenizer() {
      }

      @Override
      public boolean incrementToken() throws IOException {
         return this.tokenizer.nextToken() != -1;
      }

      @Override
      public String getToken() {
         return this.tokenizer.sval;
      }

      @Override
      public void reset(Reader r) {
         StreamTokenizer tokenizer = new StreamTokenizer(r);
         tokenizer.resetSyntax();
         tokenizer.wordChars(0, 65535);
         tokenizer.whitespaceChars(0, 32);
         this.tokenizer = tokenizer;
      }

      @Override
      public void close() {
      }
   }

   public interface Tokenizer {
      void reset(Reader var1) throws IOException;

      boolean incrementToken() throws IOException;

      String getToken();

      void close() throws IOException;
   }

   public static class VariablLengthIntegerDataInputStream extends DataInputStream {
      public VariablLengthIntegerDataInputStream(InputStream in) {
         super(in);
      }

      public int readVInt() throws IOException {
         byte b = this.readByte();
         if (b >= 0) {
            return b;
         } else {
            int i = b & 127;
            b = this.readByte();
            i |= (b & 127) << 7;
            if (b >= 0) {
               return i;
            } else {
               b = this.readByte();
               i |= (b & 127) << 14;
               if (b >= 0) {
                  return i;
               } else {
                  b = this.readByte();
                  i |= (b & 127) << 21;
                  if (b >= 0) {
                     return i;
                  } else {
                     b = this.readByte();
                     i |= (b & 15) << 28;
                     if ((b & 240) == 0) {
                        return i;
                     } else {
                        throw new IOException("Invalid vInt detected (too many bits)");
                     }
                  }
               }
            }
         }
      }

      public long readVLong() throws IOException {
         byte b = this.readByte();
         if (b >= 0) {
            return b;
         } else {
            long i = b & 127L;
            b = this.readByte();
            i |= (b & 127L) << 7;
            if (b >= 0) {
               return i;
            } else {
               b = this.readByte();
               i |= (b & 127L) << 14;
               if (b >= 0) {
                  return i;
               } else {
                  b = this.readByte();
                  i |= (b & 127L) << 21;
                  if (b >= 0) {
                     return i;
                  } else {
                     b = this.readByte();
                     i |= (b & 127L) << 28;
                     if (b >= 0) {
                        return i;
                     } else {
                        b = this.readByte();
                        i |= (b & 127L) << 35;
                        if (b >= 0) {
                           return i;
                        } else {
                           b = this.readByte();
                           i |= (b & 127L) << 42;
                           if (b >= 0) {
                              return i;
                           } else {
                              b = this.readByte();
                              i |= (b & 127L) << 49;
                              if (b >= 0) {
                                 return i;
                              } else {
                                 b = this.readByte();
                                 i |= (b & 127L) << 56;
                                 if (b >= 0) {
                                    return i;
                                 } else {
                                    throw new IOException("Invalid vLong detected (negative values disallowed)");
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static class VariablLengthIntegerDataOutputStream extends DataOutputStream {
      public VariablLengthIntegerDataOutputStream(OutputStream out) {
         super(out);
      }

      public final void writeVInt(int i) throws IOException {
         while ((i & -128) != 0) {
            this.writeByte((byte)(i & 127 | 128));
            i >>>= 7;
         }

         this.writeByte((byte)i);
      }

      public final void writeVLong(long i) throws IOException {
         assert i >= 0L;

         while ((i & -128L) != 0L) {
            this.writeByte((byte)(i & 127L | 128L));
            i >>>= 7;
         }

         this.writeByte((byte)i);
      }
   }
}
