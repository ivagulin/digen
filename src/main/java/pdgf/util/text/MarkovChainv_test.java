package pdgf.util.text;

import com.thoughtworks.xstream.XStream;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Serializable;
import java.io.StreamTokenizer;
import java.io.StringReader;
import java.lang.reflect.Array;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;
import java.util.Random;
import pdgf.common.NumberUtils;
import pdgf.util.random.PdgfDefaultRandom;
import test.ObjectSizeAgent;

public class MarkovChainv_test implements Serializable {
   private static final long serialVersionUID = 4422989395565426695L;
   private static final String NONWORD = "##";
   private transient HashMap<String, Integer> dictToInt = new HashMap<>();
   private ArrayList<String> intToDict = new ArrayList<>();
   private HashMap<MarkovChainv_test.PrefixIF, MarkovChainv_test.IntList> statetab = new HashMap<>();
   private MarkovChainv_test.PrefixIF prefix_start;
   private int markovOrder;
   private long minSampleLen = Long.MAX_VALUE;
   private long maxSampleLen = 0L;
   private long sampleCount;
   private boolean weighted = false;
   private static final boolean SPLIT_TERMINATOR_CHARS = false;

   public MarkovChainv_test(int M_order) {
      this.markovOrder = M_order;
      Integer index = this.getDictIndex("##");
      this.prefix_start = new MarkovChainv_test.Prefix(M_order, index);
   }

   public MarkovChainv_test weighted(boolean enabled) {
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

      try {
         r = new BufferedReader(fname);
         MarkovChainv_test.PrefixIF slidingWindowPrefix = MarkovChainv_test.PrefixFactory.getPrefix(this.prefix_start);
         StreamTokenizer st = new StreamTokenizer(r);
         st.resetSyntax();
         st.wordChars(0, 65535);
         st.whitespaceChars(0, 32);

         while (st.nextToken() != -1) {
            sampleLen++;
            String token = st.sval;
            this.addToDict(token, slidingWindowPrefix);
         }

         this.addToDict("##", slidingWindowPrefix);
      } catch (IOException var16) {
         var16.printStackTrace();
      } finally {
         try {
            if (r != null) {
               r.close();
            }
         } catch (IOException var15) {
            var15.printStackTrace();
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

   private void addToDict(String word, MarkovChainv_test.PrefixIF slidingWindowPrefix) {
      MarkovChainv_test.IntList suffixList = this.statetab.get(slidingWindowPrefix);
      Integer index = this.getDictIndex(word);
      int indexInt = index;
      if (suffixList == null) {
         this.statetab.put(MarkovChainv_test.PrefixFactory.asImmutablePrefix(slidingWindowPrefix), new MarkovChainv_test.IntList(indexInt));
      } else if (this.weighted || !suffixList.contains(indexInt)) {
         suffixList.add(indexInt);
      }

      slidingWindowPrefix.shiftWindow(indexInt);
   }

   private Integer getDictIndex(String word) {
      Integer index = this.dictToInt.get(word);
      if (index == null) {
         index = this._addToDict(word);
      }

      return index;
   }

   private String getDictWord(int index) {
      return this.intToDict.get(index);
   }

   private int _addToDict(String newWord) {
      int index = this.intToDict.size();
      this.intToDict.add(newWord);
      this.dictToInt.put(newWord, index);
      return index;
   }

   public String generate(int nwords, Random rand) {
      StringBuilder buffer = new StringBuilder();
      this.generate(nwords, rand, buffer);
      return buffer.toString();
   }

   public void generate(int nwords, Random rand, StringBuilder buffer) {
      MarkovChainv_test.PrefixIF prefix = MarkovChainv_test.PrefixFactory.getPrefix(this.prefix_start);

      for (int i = 0; i < nwords; i++) {
         MarkovChainv_test.IntList s = this.statetab.get(prefix);
         if (s == null) {
            System.err.println("Markov: internal error: no state");
            System.exit(1);
         }

         int r = rand.nextInt(s.size());
         int index = s.get(r);
         String suf = this.getDictWord(index);
         if (suf.equals("##")) {
            break;
         }

         buffer.append(suf).append(' ');
         prefix.shiftWindow(index);
      }

      if (buffer.length() > 0) {
         buffer.setLength(buffer.length() - 1);
      }
   }

   public String toXML() {
      XStream xstream = new XStream();
      return xstream.toXML(this);
   }

   public void toBytes(OutputStream out) throws IOException {
      ObjectOutputStream os = new ObjectOutputStream(out);
      os.writeObject(this);
      os.flush();
   }

   public byte[] toBytes() throws IOException {
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      this.toBytes(bos);
      return bos.toByteArray();
   }

   public static MarkovChainv_test fromBytes(byte[] serializedJava) throws ClassNotFoundException, IOException {
      ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(serializedJava));
      return (MarkovChainv_test)ois.readObject();
   }

   public static MarkovChainv_test fromBytes(String file) throws ClassNotFoundException, IOException {
      ObjectInputStream ois = new ObjectInputStream(new BufferedInputStream(new FileInputStream(file)));
      MarkovChainv_test deserialized = (MarkovChainv_test)ois.readObject();
      ois.close();
      return deserialized;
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

   private void readObject(ObjectInputStream ois) throws ClassNotFoundException, IOException {
      ois.defaultReadObject();
      this.dictToInt = new HashMap<>();

      for (int i = 0; i < this.intToDict.size(); i++) {
         this.dictToInt.put(this.intToDict.get(i), i);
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
         + this.intToDict.size()
         + " states: "
         + this.statetab.size()
         + " Roots: "
         + this.statetab.get(this.prefix_start).size()
         + "}";
   }

   public static void main(String[] args) throws IOException, ClassNotFoundException {
      int samples = 1000;
      int markovOrder = 2;
      String file = "C:/Users/Michael/Desktop/pg1661.txt";

      for (int x = 1; x < 5; x++) {
         System.out.println("Markov order: " + x);
         MarkovChainv_test myc = new MarkovChainv_test(x);
         myc.addSample(new File(file));
         long prefixes = 0L;
         long min = Long.MAX_VALUE;
         long max = 0L;

         for (MarkovChainv_test.IntList l : myc.statetab.values()) {
            int len = l.size();
            min = Math.min(min, (long)len);
            max = Math.max(max, (long)len);
            prefixes += len;
         }

         System.out
            .println(
               "Weighted: " + myc.weighted + " States: " + myc.statetab.size() + " #suffixes: " + prefixes + " suffix list length min/max: " + min + "/" + max
            );
         System.out.println("Roots: " + myc.statetab.get(myc.prefix_start));
         System.out.println("Dict: " + myc.intToDict.size() + " dicttoInt: " + myc.dictToInt.size() + " intToDict: " + myc.intToDict.size());
         System.out.println(myc.intToDict);
         byte[] bytes = myc.toBytes();
         System.out.println("SIZE: " + NumberUtils.formatBytes(bytes.length));
         myc = fromBytes(bytes);
         bytes = null;
         Random rA = new PdgfDefaultRandom(1234567L);
         new PdgfDefaultRandom(1234567L);

         for (int i = 0; i < 5; i++) {
            String a = myc.generate(samples, rA);
            System.out.println(a);
         }
      }

      System.exit(0);

      for (int x = 0; x < 30; x++) {
         long myBuildTime = System.currentTimeMillis();
         MarkovChainv_test mc = new MarkovChainv_test(markovOrder);
         mc.addSample(new File(file));
         myBuildTime = System.currentTimeMillis() - myBuildTime;
         long myGenerateTime = System.currentTimeMillis();
         Random r = new Random();
         long myLen = 0L;

         for (int i = 0; i < 100000; i++) {
            myLen += mc.generate(samples, r).length();
         }

         myGenerateTime = System.currentTimeMillis() - myGenerateTime;
         System.out
            .println(
               "build: "
                  + NumberUtils.formatTime(myBuildTime)
                  + "\nGenerate: "
                  + NumberUtils.formatTime(myGenerateTime)
                  + " "
                  + NumberUtils.formatBytesPerMillisecond(myGenerateTime, myLen)
                  + " mem:"
                  + NumberUtils.formatBytes(ObjectSizeAgent.deepSizeOf(mc))
            );
      }
   }

   public static class BiGram implements MarkovChainv_test.PrefixIF {
      private static final long serialVersionUID = 1118386066723694828L;
      int a;
      int b;

      public BiGram(int a, int b) {
         this.a = a;
         this.b = b;
      }

      public BiGram(MarkovChainv_test.PrefixIF p) {
         if (p.length() != 2) {
            throw new IllegalArgumentException("Not a bigram, length '" + p.length() + "' was != 2");
         } else {
            this.a = p.get(0);
            this.b = p.get(1);
         }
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
         if (o instanceof MarkovChainv_test.PrefixIF) {
            MarkovChainv_test.PrefixIF other = (MarkovChainv_test.PrefixIF)o;
            int len = this.length();
            if (len == other.length()) {
               for (int i = 0; i < len; i++) {
                  if (this.get(i) != other.get(i)) {
                     return false;
                  }
               }

               return true;
            }
         }

         return false;
      }

      @Override
      public void shiftWindow(int word) {
         this.a = this.b;
         this.b = word;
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

      public CircularArrayBuffer(MarkovChainv_test.CircularArrayBuffer<E> src) {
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

      public MarkovChainv_test.CircularArrayBuffer<E> clone() {
         return new MarkovChainv_test.CircularArrayBuffer<>(this);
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
         return new MarkovChainv_test.CircularArrayBuffer.Itr();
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
         "".hashCode();
         int h = 1;

         for (int i = 0; i < this.items.length; i++) {
            h = (h << 5) - h + this.get(i).hashCode();
         }

         return h;
      }

      @Override
      public boolean equals(Object obj) {
         if (obj instanceof MarkovChainv_test.CircularArrayBuffer) {
            MarkovChainv_test.CircularArrayBuffer other = (MarkovChainv_test.CircularArrayBuffer)obj;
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

      public CircularIntBuffer(MarkovChainv_test.CircularIntBuffer src) {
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
         return new MarkovChainv_test.CircularIntBuffer.Itr();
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
         if (obj instanceof MarkovChainv_test.CircularIntBuffer) {
            MarkovChainv_test.CircularIntBuffer other = (MarkovChainv_test.CircularIntBuffer)obj;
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
         return new MarkovChainv_test.CircularIntBuffer(this);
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
         return new MarkovChainv_test.CircularListWrapper<>(this.l, this.capacity);
      }
   }

   public static class IntList implements Serializable {
      private static final long serialVersionUID = 1052683195169556627L;
      private int[] store;
      private int size;
      private static final int DEFAULT_CAPACITY = 10;
      private static final int[] EMPTY = new int[0];
      private static final int MAX_ARRAY_SIZE = 2147483639;

      public IntList() {
         this.store = EMPTY;
         this.size = 0;
      }

      public IntList(int firstElement) {
         this.store = new int[]{firstElement};
         this.size = 1;
      }

      public int get(int index) {
         this.rangeCheck(index);
         return this.store[index];
      }

      public boolean add(int e) {
         this.checkCapacity(this.size + 1);
         this.store[this.size++] = e;
         return true;
      }

      public void add(int index, int element) {
         this.rangeCheckForAdd(index);
         this.checkCapacity(this.size + 1);
         System.arraycopy(this.store, index, this.store, index + 1, this.size - index);
         this.store[index] = element;
         this.size++;
      }

      public int remove(int index) {
         this.rangeCheck(index);
         int oldValue = this.store[index];
         int numMoved = this.size - index - 1;
         if (numMoved > 0) {
            System.arraycopy(this.store, index + 1, this.store, index, numMoved);
         }

         this.store[--this.size] = 0;
         return oldValue;
      }

      private void rangeCheck(int index) {
         if (index >= this.size) {
            throw new IndexOutOfBoundsException(this.indexErrMsg(index));
         }
      }

      private String indexErrMsg(int index) {
         return "Index: " + index + ", Size: " + this.size;
      }

      private void rangeCheckForAdd(int index) {
         if (index > this.size || index < 0) {
            throw new IndexOutOfBoundsException(this.indexErrMsg(index));
         }
      }

      private void checkCapacity(int minCapacity) {
         if (this.store == EMPTY) {
            minCapacity = Math.max(10, minCapacity);
         }

         this.tryGrow(minCapacity);
      }

      private void tryGrow(int minCapacity) {
         if (minCapacity - this.store.length > 0) {
            this.grow(minCapacity);
         }
      }

      private void grow(int minCapacity) {
         int oldCapacity = this.store.length;
         int newCapacity = oldCapacity + (oldCapacity >> 1);
         if (newCapacity - minCapacity < 0) {
            newCapacity = minCapacity;
         }

         if (newCapacity - 2147483639 > 0) {
            newCapacity = hugeCapacity(minCapacity);
         }

         this.store = Arrays.copyOf(this.store, newCapacity);
      }

      private static int hugeCapacity(int minCapacity) {
         if (minCapacity < 0) {
            throw new OutOfMemoryError();
         } else {
            return minCapacity > 2147483639 ? Integer.MAX_VALUE : 2147483639;
         }
      }

      public boolean contains(int value) {
         return this.indexOf(value) >= 0;
      }

      public int indexOf(int value) {
         for (int i = 0; i < this.size; i++) {
            if (this.store[i] == value) {
               return i;
            }
         }

         return -1;
      }

      public int size() {
         return this.size;
      }
   }

   public static class MuteablePrefix implements MarkovChainv_test.PrefixIF {
      private static final long serialVersionUID = -3529614629477137856L;
      private MarkovChainv_test.CircularIntBuffer pref;

      MuteablePrefix(MarkovChainv_test.MuteablePrefix p) {
         this.pref = (MarkovChainv_test.CircularIntBuffer)p.pref.clone();
      }

      MuteablePrefix(MarkovChainv_test.PrefixIF p) {
         if (p instanceof MarkovChainv_test.MuteablePrefix) {
            this.pref = (MarkovChainv_test.CircularIntBuffer)((MarkovChainv_test.MuteablePrefix)p).pref.clone();
         } else {
            this.pref = new MarkovChainv_test.CircularIntBuffer(p.length());

            for (int i = 0; i < p.length(); i++) {
               this.pref.add(p.get(i));
            }
         }
      }

      MuteablePrefix(int n, Integer str) {
         this.pref = new MarkovChainv_test.CircularIntBuffer(n);

         for (int i = 0; i < n; i++) {
            this.pref.add(str);
         }
      }

      @Override
      public int get(int i) {
         return this.pref.getInt(i);
      }

      @Override
      public int hashCode() {
         return this.pref.hashCode();
      }

      @Override
      public boolean equals(Object o) {
         if (o instanceof MarkovChainv_test.MuteablePrefix) {
            MarkovChainv_test.MuteablePrefix p = (MarkovChainv_test.MuteablePrefix)o;
            return this.pref.equals(p.pref);
         } else {
            if (o instanceof MarkovChainv_test.PrefixIF) {
               MarkovChainv_test.PrefixIF p = (MarkovChainv_test.PrefixIF)o;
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
         this.pref.removeInt(0);
         this.pref.addInt(word);
      }
   }

   public static class Prefix implements MarkovChainv_test.PrefixIF {
      private static final long serialVersionUID = 3216253003397653332L;
      private final int[] v;
      private final int hashCode;

      public Prefix(MarkovChainv_test.PrefixIF p) {
         int hashCode = 1;
         int len = p.length();
         int[] tmp = new int[len];

         for (int i = 0; i < tmp.length; i++) {
            int s = p.get(i);
            tmp[i] = s;
            hashCode = 31 * hashCode + s;
         }

         this.hashCode = hashCode;
         this.v = tmp;
      }

      public Prefix(int nPREF, Integer nonword) {
         int nonWordHash = nonword.hashCode();
         int[] tmp = new int[nPREF];
         int hashCode = 1;

         for (int i = 0; i < tmp.length; i++) {
            tmp[i] = nonword;
            hashCode = 31 * hashCode + nonWordHash;
         }

         this.hashCode = hashCode;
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
         if (o instanceof MarkovChainv_test.Prefix) {
            MarkovChainv_test.Prefix p = (MarkovChainv_test.Prefix)o;
            return Arrays.equals(p.v, this.v);
         } else {
            if (o instanceof MarkovChainv_test.PrefixIF) {
               MarkovChainv_test.PrefixIF p = (MarkovChainv_test.PrefixIF)o;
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
         return this.hashCode;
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

   public static class PrefixFactory {
      public static MarkovChainv_test.PrefixIF getPrefix(int markovOrder, int nonWord) {
         return (MarkovChainv_test.PrefixIF)(markovOrder == 2
            ? new MarkovChainv_test.BiGram(nonWord, nonWord)
            : new MarkovChainv_test.MuteablePrefix(markovOrder, nonWord));
      }

      public static MarkovChainv_test.PrefixIF getPrefix(MarkovChainv_test.PrefixIF p) {
         return (MarkovChainv_test.PrefixIF)(p.length() == 2 ? new MarkovChainv_test.BiGram(p) : new MarkovChainv_test.MuteablePrefix(p));
      }

      public static MarkovChainv_test.PrefixIF asImmutablePrefix(MarkovChainv_test.PrefixIF p) {
         return new MarkovChainv_test.Prefix(p);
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
}
