package pdgf.common.util;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.AbstractCollection;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Arrays;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

public class FastKeyNonNullApacheHarmonyHashMap<K, V> extends AbstractMap<K, V> implements Map<K, V>, Cloneable, Serializable {
   private static final long serialVersionUID = 362498820763181265L;
   transient int elementCount;
   transient FastKeyNonNullApacheHarmonyHashMap.Entry<K, V>[] elementData;
   transient int modCount = 0;
   private static final int DEFAULT_SIZE = 16;
   final float loadFactor;
   int threshold;
   private Set<K> keySet;
   private Collection<V> valuesCollection;

   FastKeyNonNullApacheHarmonyHashMap.Entry<K, V>[] newElementArray(int s) {
      return new FastKeyNonNullApacheHarmonyHashMap.Entry[s];
   }

   public FastKeyNonNullApacheHarmonyHashMap() {
      this(16);
   }

   public FastKeyNonNullApacheHarmonyHashMap(int capacity) {
      this(capacity, 0.75F);
   }

   private static final int calculateCapacity(int x) {
      if (x >= 1073741824) {
         return 1073741824;
      } else if (x == 0) {
         return 16;
      } else {
         x = --x | x >> 1;
         x |= x >> 2;
         x |= x >> 4;
         x |= x >> 8;
         x |= x >> 16;
         return x + 1;
      }
   }

   public FastKeyNonNullApacheHarmonyHashMap(int capacity, float loadFactor) {
      if (capacity >= 0 && loadFactor > 0.0F) {
         capacity = calculateCapacity(capacity);
         this.elementCount = 0;
         this.elementData = this.newElementArray(capacity);
         this.loadFactor = loadFactor;
         this.computeThreshold();
      } else {
         throw new IllegalArgumentException();
      }
   }

   public FastKeyNonNullApacheHarmonyHashMap(Map<? extends K, ? extends V> map) {
      this(calculateCapacity(map.size()));
      this.putAllImpl(map);
   }

   @Override
   public void clear() {
      if (this.elementCount > 0) {
         this.elementCount = 0;
         Arrays.fill(this.elementData, null);
         this.modCount++;
      }
   }

   @Override
   public Object clone() {
      try {
         FastKeyNonNullApacheHarmonyHashMap<K, V> map = (FastKeyNonNullApacheHarmonyHashMap<K, V>)super.clone();
         map.elementCount = 0;
         map.elementData = this.newElementArray(this.elementData.length);
         map.putAll(this);
         return map;
      } catch (CloneNotSupportedException var2) {
         return null;
      }
   }

   private void computeThreshold() {
      this.threshold = (int)(this.elementData.length * this.loadFactor);
   }

   @Override
   public boolean containsKey(Object key) {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> m = this.getEntry(key);
      return m != null;
   }

   @Override
   public boolean containsValue(Object value) {
      if (value != null) {
         for (int i = 0; i < this.elementData.length; i++) {
            for (FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = this.elementData[i]; entry != null; entry = entry.next) {
               if (areEqualValues(value, entry.value)) {
                  return true;
               }
            }
         }
      } else {
         for (int i = 0; i < this.elementData.length; i++) {
            for (FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entryx = this.elementData[i]; entryx != null; entryx = entryx.next) {
               if (entryx.value == null) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   @Override
   public Set<java.util.Map.Entry<K, V>> entrySet() {
      return new FastKeyNonNullApacheHarmonyHashMap.FastApacheHarmonyHashMapEntrySet<>(this);
   }

   @Override
   public V get(Object key) {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = this.getEntry(key);
      return null == entry ? null : entry.getValue();
   }

   final FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> getEntry(Object key) {
      int hash = computeHashCode(key);

      for (FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> e = this.elementData[hash & this.elementData.length - 1]; e != null; e = e.next) {
         if (e.origKeyHash == hash) {
            Object k = e.key;
            if (e.key == key || key.equals(k)) {
               return e;
            }
         }
      }

      return null;
   }

   final FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> findNonNullKeyEntry(Object key, int index, int keyHash) {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> m = this.elementData[index];

      while (m != null && (m.origKeyHash != keyHash || !areEqualKeys(key, m.key))) {
         m = m.next;
      }

      return m;
   }

   final FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> findNullKeyEntry() {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> m = this.elementData[0];

      while (m != null && m.key != null) {
         m = m.next;
      }

      return m;
   }

   @Override
   public boolean isEmpty() {
      return this.elementCount == 0;
   }

   @Override
   public Set<K> keySet() {
      if (this.keySet == null) {
         this.keySet = new AbstractSet<K>() {
            @Override
            public boolean contains(Object object) {
               return FastKeyNonNullApacheHarmonyHashMap.this.containsKey(object);
            }

            @Override
            public int size() {
               return FastKeyNonNullApacheHarmonyHashMap.this.size();
            }

            @Override
            public void clear() {
               FastKeyNonNullApacheHarmonyHashMap.this.clear();
            }

            @Override
            public boolean remove(Object key) {
               FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = FastKeyNonNullApacheHarmonyHashMap.this.removeEntry(key);
               return entry != null;
            }

            @Override
            public Iterator<K> iterator() {
               return new FastKeyNonNullApacheHarmonyHashMap.KeyIterator<>(FastKeyNonNullApacheHarmonyHashMap.this);
            }
         };
      }

      return this.keySet;
   }

   @Override
   public V put(K key, V value) {
      return this.putImpl(key, value);
   }

   V putImpl(K key, V value) {
      if (key == null) {
         throw new IllegalArgumentException("nullkeys not allowed");
      } else {
         int hash = computeHashCode(key);
         int index = hash & this.elementData.length - 1;
         FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = this.findNonNullKeyEntry(key, index, hash);
         if (entry == null) {
            this.modCount++;
            entry = this.createHashedEntry(key, index, hash);
            if (++this.elementCount > this.threshold) {
               this.rehash();
            }
         }

         V result = entry.value;
         entry.value = value;
         return result;
      }
   }

   FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> createEntry(K key, int index, V value) {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = new FastKeyNonNullApacheHarmonyHashMap.Entry<>(key, value);
      entry.next = this.elementData[index];
      this.elementData[index] = entry;
      return entry;
   }

   FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> createHashedEntry(K key, int index, int hash) {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = new FastKeyNonNullApacheHarmonyHashMap.Entry<>(key, hash);
      entry.next = this.elementData[index];
      this.elementData[index] = entry;
      return entry;
   }

   @Override
   public void putAll(Map<? extends K, ? extends V> map) {
      if (!map.isEmpty()) {
         this.putAllImpl(map);
      }
   }

   private void putAllImpl(Map<? extends K, ? extends V> map) {
      int capacity = this.elementCount + map.size();
      if (capacity > this.threshold) {
         this.rehash(capacity);
      }

      for (java.util.Map.Entry<? extends K, ? extends V> entry : map.entrySet()) {
         this.putImpl((K)entry.getKey(), (V)entry.getValue());
      }
   }

   void rehash(int capacity) {
      int length = calculateCapacity(capacity == 0 ? 1 : capacity << 1);
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V>[] newData = this.newElementArray(length);

      for (int i = 0; i < this.elementData.length; i++) {
         FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = this.elementData[i];
         this.elementData[i] = null;

         while (entry != null) {
            int index = entry.origKeyHash & length - 1;
            FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> next = entry.next;
            entry.next = newData[index];
            newData[index] = entry;
            entry = next;
         }
      }

      this.elementData = newData;
      this.computeThreshold();
   }

   void rehash() {
      this.rehash(this.elementData.length);
   }

   @Override
   public V remove(Object key) {
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = this.removeEntry(key);
      return entry != null ? entry.value : null;
   }

   final void removeEntry(FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry) {
      int index = entry.origKeyHash & this.elementData.length - 1;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> m = this.elementData[index];
      if (m == entry) {
         this.elementData[index] = entry.next;
      } else {
         while (m.next != entry) {
            m = m.next;
         }

         m.next = entry.next;
      }

      this.modCount++;
      this.elementCount--;
   }

   final FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> removeEntry(Object key) {
      int index = 0;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> last = null;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry;
      if (key != null) {
         int hash = computeHashCode(key);
         index = hash & this.elementData.length - 1;

         for (entry = this.elementData[index]; entry != null && (entry.origKeyHash != hash || !areEqualKeys(key, entry.key)); entry = entry.next) {
            last = entry;
         }
      } else {
         for (entry = this.elementData[0]; entry != null && entry.key != null; entry = entry.next) {
            last = entry;
         }
      }

      if (entry == null) {
         return null;
      } else {
         if (last == null) {
            this.elementData[index] = entry.next;
         } else {
            last.next = entry.next;
         }

         this.modCount++;
         this.elementCount--;
         return entry;
      }
   }

   @Override
   public int size() {
      return this.elementCount;
   }

   @Override
   public Collection<V> values() {
      if (this.valuesCollection == null) {
         this.valuesCollection = new AbstractCollection<V>() {
            @Override
            public boolean contains(Object object) {
               return FastKeyNonNullApacheHarmonyHashMap.this.containsValue(object);
            }

            @Override
            public int size() {
               return FastKeyNonNullApacheHarmonyHashMap.this.size();
            }

            @Override
            public void clear() {
               FastKeyNonNullApacheHarmonyHashMap.this.clear();
            }

            @Override
            public Iterator<V> iterator() {
               return new FastKeyNonNullApacheHarmonyHashMap.ValueIterator<>(FastKeyNonNullApacheHarmonyHashMap.this);
            }
         };
      }

      return this.valuesCollection;
   }

   private void writeObject(ObjectOutputStream stream) throws IOException {
      stream.defaultWriteObject();
      stream.writeInt(this.elementData.length);
      stream.writeInt(this.elementCount);

      for (java.util.Map.Entry<K, V> mapEntry : this.entrySet()) {
         FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = (FastKeyNonNullApacheHarmonyHashMap.Entry<K, V>)mapEntry;
         stream.writeObject(entry.key);
         stream.writeObject(entry.value);
      }
   }

   private void readObject(ObjectInputStream stream) throws IOException, ClassNotFoundException {
      stream.defaultReadObject();
      int length = stream.readInt();
      this.elementData = this.newElementArray(length);
      this.elementCount = stream.readInt();
      int i = this.elementCount;

      while (--i >= 0) {
         K key = (K)stream.readObject();
         int index = null == key ? 0 : computeHashCode(key) & length - 1;
         this.createEntry(key, index, (V)stream.readObject());
      }
   }

   static int computeHashCode(Object key) {
      return key.hashCode();
   }

   static boolean areEqualKeys(Object key1, Object key2) {
      return key1 == key2 || key1.equals(key2);
   }

   static boolean areEqualValues(Object value1, Object value2) {
      return value1 == value2 || value1.equals(value2);
   }

   private static class AbstractMapIterator<K, V> {
      private int position = 0;
      int expectedModCount;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> futureEntry;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> currentEntry;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> prevEntry;
      final FastKeyNonNullApacheHarmonyHashMap<K, V> associatedMap;

      AbstractMapIterator(FastKeyNonNullApacheHarmonyHashMap<K, V> hm) {
         this.associatedMap = hm;
         this.expectedModCount = hm.modCount;
         this.futureEntry = null;
      }

      public boolean hasNext() {
         if (this.futureEntry != null) {
            return true;
         } else {
            while (this.position < this.associatedMap.elementData.length) {
               if (this.associatedMap.elementData[this.position] != null) {
                  return true;
               }

               this.position++;
            }

            return false;
         }
      }

      final void checkConcurrentMod() throws ConcurrentModificationException {
         if (this.expectedModCount != this.associatedMap.modCount) {
            throw new ConcurrentModificationException();
         }
      }

      final void makeNext() {
         this.checkConcurrentMod();
         if (!this.hasNext()) {
            throw new NoSuchElementException();
         } else {
            if (this.futureEntry == null) {
               this.currentEntry = this.associatedMap.elementData[this.position++];
               this.futureEntry = this.currentEntry.next;
               this.prevEntry = null;
            } else {
               if (this.currentEntry != null) {
                  this.prevEntry = this.currentEntry;
               }

               this.currentEntry = this.futureEntry;
               this.futureEntry = this.futureEntry.next;
            }
         }
      }

      public final void remove() {
         this.checkConcurrentMod();
         if (this.currentEntry == null) {
            throw new IllegalStateException();
         } else {
            if (this.prevEntry == null) {
               int index = this.currentEntry.origKeyHash & this.associatedMap.elementData.length - 1;
               this.associatedMap.elementData[index] = this.associatedMap.elementData[index].next;
            } else {
               this.prevEntry.next = this.currentEntry.next;
            }

            this.currentEntry = null;
            this.expectedModCount++;
            this.associatedMap.modCount++;
            this.associatedMap.elementCount--;
         }
      }
   }

   static class Entry<K, V> extends FastKeyNonNullApacheHarmonyHashMap.MapEntry<K, V> {
      final int origKeyHash;
      FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> next;

      Entry(K theKey, int hash) {
         super(theKey, null);
         this.origKeyHash = hash;
      }

      Entry(K theKey, V theValue) {
         super(theKey, theValue);
         this.origKeyHash = theKey == null ? 0 : FastKeyNonNullApacheHarmonyHashMap.computeHashCode(theKey);
      }

      @Override
      public Object clone() {
         FastKeyNonNullApacheHarmonyHashMap.Entry<K, V> entry = (FastKeyNonNullApacheHarmonyHashMap.Entry<K, V>)super.clone();
         if (this.next != null) {
            entry.next = (FastKeyNonNullApacheHarmonyHashMap.Entry<K, V>)this.next.clone();
         }

         return entry;
      }
   }

   private static class EntryIterator<K, V> extends FastKeyNonNullApacheHarmonyHashMap.AbstractMapIterator<K, V> implements Iterator<java.util.Map.Entry<K, V>> {
      EntryIterator(FastKeyNonNullApacheHarmonyHashMap<K, V> map) {
         super(map);
      }

      public java.util.Map.Entry<K, V> next() {
         this.makeNext();
         return this.currentEntry;
      }
   }

   static class FastApacheHarmonyHashMapEntrySet<KT, VT> extends AbstractSet<java.util.Map.Entry<KT, VT>> {
      private final FastKeyNonNullApacheHarmonyHashMap<KT, VT> associatedMap;

      public FastApacheHarmonyHashMapEntrySet(FastKeyNonNullApacheHarmonyHashMap<KT, VT> hm) {
         this.associatedMap = hm;
      }

      FastKeyNonNullApacheHarmonyHashMap<KT, VT> hashMap() {
         return this.associatedMap;
      }

      @Override
      public int size() {
         return this.associatedMap.elementCount;
      }

      @Override
      public void clear() {
         this.associatedMap.clear();
      }

      @Override
      public boolean remove(Object object) {
         if (object instanceof java.util.Map.Entry) {
            java.util.Map.Entry<?, ?> oEntry = (java.util.Map.Entry<?, ?>)object;
            FastKeyNonNullApacheHarmonyHashMap.Entry<KT, VT> entry = this.associatedMap.getEntry(oEntry.getKey());
            if (valuesEq(entry, oEntry)) {
               this.associatedMap.removeEntry(entry);
               return true;
            }
         }

         return false;
      }

      @Override
      public boolean contains(Object object) {
         if (object instanceof java.util.Map.Entry) {
            java.util.Map.Entry<?, ?> oEntry = (java.util.Map.Entry<?, ?>)object;
            FastKeyNonNullApacheHarmonyHashMap.Entry<KT, VT> entry = this.associatedMap.getEntry(oEntry.getKey());
            return valuesEq(entry, oEntry);
         } else {
            return false;
         }
      }

      private static boolean valuesEq(FastKeyNonNullApacheHarmonyHashMap.Entry entry, java.util.Map.Entry<?, ?> oEntry) {
         return entry != null
            && (entry.value == null ? oEntry.getValue() == null : FastKeyNonNullApacheHarmonyHashMap.areEqualValues(entry.value, oEntry.getValue()));
      }

      @Override
      public Iterator<java.util.Map.Entry<KT, VT>> iterator() {
         return new FastKeyNonNullApacheHarmonyHashMap.EntryIterator<>(this.associatedMap);
      }
   }

   private static class KeyIterator<K, V> extends FastKeyNonNullApacheHarmonyHashMap.AbstractMapIterator<K, V> implements Iterator<K> {
      KeyIterator(FastKeyNonNullApacheHarmonyHashMap<K, V> map) {
         super(map);
      }

      @Override
      public K next() {
         this.makeNext();
         return this.currentEntry.key;
      }
   }

   private static class MapEntry<K, V> implements java.util.Map.Entry<K, V>, Cloneable {
      K key;
      V value;

      MapEntry(K theKey) {
         this.key = theKey;
      }

      MapEntry(K theKey, V theValue) {
         this.key = theKey;
         this.value = theValue;
      }

      @Override
      public Object clone() {
         try {
            return super.clone();
         } catch (CloneNotSupportedException var2) {
            return null;
         }
      }

      @Override
      public boolean equals(Object object) {
         if (this == object) {
            return true;
         } else if (!(object instanceof java.util.Map.Entry)) {
            return false;
         } else {
            java.util.Map.Entry<?, ?> entry = (java.util.Map.Entry<?, ?>)object;
            return (this.key == null ? entry.getKey() == null : this.key.equals(entry.getKey()))
               && (this.value == null ? entry.getValue() == null : this.value.equals(entry.getValue()));
         }
      }

      @Override
      public K getKey() {
         return this.key;
      }

      @Override
      public V getValue() {
         return this.value;
      }

      @Override
      public int hashCode() {
         return (this.key == null ? 0 : this.key.hashCode()) ^ (this.value == null ? 0 : this.value.hashCode());
      }

      @Override
      public V setValue(V object) {
         V result = this.value;
         this.value = object;
         return result;
      }

      @Override
      public String toString() {
         return this.key + "=" + this.value;
      }

      interface Type<RT, KT, VT> {
         RT get(FastKeyNonNullApacheHarmonyHashMap.MapEntry<KT, VT> var1);
      }
   }

   private static class ValueIterator<K, V> extends FastKeyNonNullApacheHarmonyHashMap.AbstractMapIterator<K, V> implements Iterator<V> {
      ValueIterator(FastKeyNonNullApacheHarmonyHashMap<K, V> map) {
         super(map);
      }

      @Override
      public V next() {
         this.makeNext();
         return this.currentEntry.value;
      }
   }
}
