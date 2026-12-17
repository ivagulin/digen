package pdgf.util.caching;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.SoftReference;
import java.lang.ref.WeakReference;
import java.util.AbstractCollection;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Set;

public class ReferenceMap extends AbstractMap {
   private static final long serialVersionUID = -3370601314380922368L;
   public static final int HARD = 0;
   public static final int SOFT = 1;
   public static final int WEAK = 2;
   private int keyType;
   private int valueType;
   private float loadFactor;
   private boolean purgeValues = false;
   private transient ReferenceQueue queue = new ReferenceQueue();
   private transient ReferenceMap.Entry[] table;
   private transient int size;
   private transient int threshold;
   private transient volatile int modCount;
   private transient Set keySet;
   private transient Set entrySet;
   private transient Collection values;

   public ReferenceMap() {
      this(0, 1);
   }

   public ReferenceMap(int keyType, int valueType, boolean purgeValues) {
      this(keyType, valueType);
      this.purgeValues = purgeValues;
   }

   public ReferenceMap(int keyType, int valueType) {
      this(keyType, valueType, 16, 0.75F);
   }

   public ReferenceMap(int keyType, int valueType, int capacity, float loadFactor, boolean purgeValues) {
      this(keyType, valueType, capacity, loadFactor);
      this.purgeValues = purgeValues;
   }

   public ReferenceMap(int keyType, int valueType, int capacity, float loadFactor) {
      verify("keyType", keyType);
      verify("valueType", valueType);
      if (capacity <= 0) {
         throw new IllegalArgumentException("capacity must be positive");
      } else if (!(loadFactor <= 0.0F) && !(loadFactor >= 1.0F)) {
         this.keyType = keyType;
         this.valueType = valueType;
         int v = 1;

         while (v < capacity) {
            v *= 2;
         }

         this.table = new ReferenceMap.Entry[v];
         this.loadFactor = loadFactor;
         this.threshold = (int)(v * loadFactor);
      } else {
         throw new IllegalArgumentException("Load factor must be greater than 0 and less than 1.");
      }
   }

   private static void verify(String name, int type) {
      if (type < 0 || type > 2) {
         throw new IllegalArgumentException(name + " must be HARD, SOFT, WEAK.");
      }
   }

   private void writeObject(ObjectOutputStream out) throws IOException {
      out.defaultWriteObject();
      out.writeInt(this.table.length);

      for (Object obj : this.entrySet()) {
         java.util.Map.Entry entry = (java.util.Map.Entry)obj;
         out.writeObject(entry.getKey());
         out.writeObject(entry.getValue());
      }

      out.writeObject(null);
   }

   private void readObject(ObjectInputStream inp) throws IOException, ClassNotFoundException {
      inp.defaultReadObject();
      this.table = new ReferenceMap.Entry[inp.readInt()];
      this.threshold = (int)(this.table.length * this.loadFactor);
      this.queue = new ReferenceQueue();

      for (Object key = inp.readObject(); key != null; key = inp.readObject()) {
         Object value = inp.readObject();
         this.put(key, value);
      }
   }

   private Object toReference(int type, Object referent, int hash) {
      switch (type) {
         case 0:
            return referent;
         case 1:
            return new ReferenceMap.SoftRef(hash, referent, this.queue);
         case 2:
            return new ReferenceMap.WeakRef(hash, referent, this.queue);
         default:
            throw new Error();
      }
   }

   private ReferenceMap.Entry getEntry(Object key) {
      if (key == null) {
         return null;
      } else {
         int hash = key.hashCode();
         int index = this.indexFor(hash);

         for (ReferenceMap.Entry entry = this.table[index]; entry != null; entry = entry.next) {
            if (entry.hash == hash && key.equals(entry.getKey())) {
               return entry;
            }
         }

         return null;
      }
   }

   private int indexFor(int hash) {
      hash += ~(hash << 15);
      hash ^= hash >>> 10;
      hash += hash << 3;
      hash ^= hash >>> 6;
      hash += ~(hash << 11);
      hash ^= hash >>> 16;
      return hash & this.table.length - 1;
   }

   private void resize() {
      ReferenceMap.Entry[] old = this.table;
      this.table = new ReferenceMap.Entry[old.length * 2];

      for (int i = 0; i < old.length; i++) {
         ReferenceMap.Entry next = old[i];

         while (next != null) {
            ReferenceMap.Entry entry = next;
            next = next.next;
            int index = this.indexFor(entry.hash);
            entry.next = this.table[index];
            this.table[index] = entry;
         }

         old[i] = null;
      }

      this.threshold = (int)(this.table.length * this.loadFactor);
   }

   private void purge() {
      for (Reference ref = this.queue.poll(); ref != null; ref = this.queue.poll()) {
         this.purge(ref);
      }
   }

   private void purge(Reference ref) {
      int hash = ref.hashCode();
      int index = this.indexFor(hash);
      ReferenceMap.Entry previous = null;

      for (ReferenceMap.Entry entry = this.table[index]; entry != null; entry = entry.next) {
         if (entry.purge(ref)) {
            if (previous == null) {
               this.table[index] = entry.next;
            } else {
               previous.next = entry.next;
            }

            this.size--;
            return;
         }

         previous = entry;
      }
   }

   @Override
   public int size() {
      this.purge();
      return this.size;
   }

   @Override
   public boolean isEmpty() {
      this.purge();
      return this.size == 0;
   }

   @Override
   public boolean containsKey(Object key) {
      this.purge();
      ReferenceMap.Entry entry = this.getEntry(key);
      return entry == null ? false : entry.getValue() != null;
   }

   @Override
   public Object get(Object key) {
      this.purge();
      ReferenceMap.Entry entry = this.getEntry(key);
      return entry == null ? null : entry.getValue();
   }

   @Override
   public Object put(Object key, Object value) {
      if (key == null) {
         throw new NullPointerException("null keys not allowed");
      } else if (value == null) {
         throw new NullPointerException("null values not allowed");
      } else {
         this.purge();
         if (this.size + 1 > this.threshold) {
            this.resize();
         }

         int hash = key.hashCode();
         int index = this.indexFor(hash);

         for (ReferenceMap.Entry entry = this.table[index]; entry != null; entry = entry.next) {
            if (hash == entry.hash && key.equals(entry.getKey())) {
               Object result = entry.getValue();
               entry.setValue(value);
               return result;
            }
         }

         this.size++;
         this.modCount++;
         key = this.toReference(this.keyType, key, hash);
         value = this.toReference(this.valueType, value, hash);
         this.table[index] = new ReferenceMap.Entry(key, hash, value, this.table[index]);
         return null;
      }
   }

   @Override
   public Object remove(Object key) {
      if (key == null) {
         return null;
      } else {
         this.purge();
         int hash = key.hashCode();
         int index = this.indexFor(hash);
         ReferenceMap.Entry previous = null;

         for (ReferenceMap.Entry entry = this.table[index]; entry != null; entry = entry.next) {
            if (hash == entry.hash && key.equals(entry.getKey())) {
               if (previous == null) {
                  this.table[index] = entry.next;
               } else {
                  previous.next = entry.next;
               }

               this.size--;
               this.modCount++;
               return entry.getValue();
            }

            previous = entry;
         }

         return null;
      }
   }

   @Override
   public void clear() {
      Arrays.fill(this.table, null);
      this.size = 0;

      while (this.queue.poll() != null) {
      }
   }

   @Override
   public Set entrySet() {
      if (this.entrySet != null) {
         return this.entrySet;
      } else {
         this.entrySet = new AbstractSet() {
            @Override
            public int size() {
               return ReferenceMap.this.size();
            }

            @Override
            public void clear() {
               ReferenceMap.this.clear();
            }

            @Override
            public boolean contains(Object o) {
               if (o == null) {
                  return false;
               } else if (!(o instanceof java.util.Map.Entry)) {
                  return false;
               } else {
                  java.util.Map.Entry e = (java.util.Map.Entry)o;
                  ReferenceMap.Entry e2 = ReferenceMap.this.getEntry(e.getKey());
                  return e2 != null && e.equals(e2);
               }
            }

            @Override
            public boolean remove(Object o) {
               boolean r = this.contains(o);
               if (r) {
                  java.util.Map.Entry e = (java.util.Map.Entry)o;
                  ReferenceMap.this.remove(e.getKey());
               }

               return r;
            }

            @Override
            public Iterator iterator() {
               return ReferenceMap.this.new EntryIterator();
            }

            @Override
            public Object[] toArray() {
               return this.toArray(new Object[0]);
            }

            @Override
            public Object[] toArray(Object[] arr) {
               ArrayList list = new ArrayList();

               for (Object obj : this) {
                  ReferenceMap.Entry e = (ReferenceMap.Entry)obj;
                  list.add(ReferenceMap.this.new DefaultMapEntry(e.getKey(), e.getValue()));
               }

               return list.toArray(arr);
            }
         };
         return this.entrySet;
      }
   }

   @Override
   public Set keySet() {
      if (this.keySet != null) {
         return this.keySet;
      } else {
         this.keySet = new AbstractSet() {
            @Override
            public int size() {
               return ReferenceMap.this.size();
            }

            @Override
            public Iterator iterator() {
               return ReferenceMap.this.new KeyIterator();
            }

            @Override
            public boolean contains(Object o) {
               return ReferenceMap.this.containsKey(o);
            }

            @Override
            public boolean remove(Object o) {
               Object r = ReferenceMap.this.remove(o);
               return r != null;
            }

            @Override
            public void clear() {
               ReferenceMap.this.clear();
            }

            @Override
            public Object[] toArray() {
               return this.toArray(new Object[0]);
            }

            @Override
            public Object[] toArray(Object[] array) {
               Collection c = new ArrayList(this.size());
               Iterator it = this.iterator();

               while (it.hasNext()) {
                  c.add(it.next());
               }

               return c.toArray(array);
            }
         };
         return this.keySet;
      }
   }

   @Override
   public Collection values() {
      if (this.values != null) {
         return this.values;
      } else {
         this.values = new AbstractCollection() {
            @Override
            public int size() {
               return ReferenceMap.this.size();
            }

            @Override
            public void clear() {
               ReferenceMap.this.clear();
            }

            @Override
            public Iterator iterator() {
               return ReferenceMap.this.new ValueIterator();
            }

            @Override
            public Object[] toArray() {
               return this.toArray(new Object[0]);
            }

            @Override
            public Object[] toArray(Object[] array) {
               Collection c = new ArrayList(this.size());
               Iterator it = this.iterator();

               while (it.hasNext()) {
                  c.add(it.next());
               }

               return c.toArray(array);
            }
         };
         return this.values;
      }
   }

   public abstract class AbstractKeyValue implements ReferenceMap.KeyValue {
      protected Object key;
      protected Object value;

      protected AbstractKeyValue(Object key, Object value) {
         this.key = key;
         this.value = value;
      }

      @Override
      public Object getKey() {
         return this.key;
      }

      @Override
      public Object getValue() {
         return this.value;
      }

      @Override
      public String toString() {
         return "" + this.getKey() + '=' + this.getValue();
      }
   }

   public abstract class AbstractMapEntry extends ReferenceMap.AbstractKeyValue implements java.util.Map.Entry {
      protected AbstractMapEntry(Object key, Object value) {
         super(key, value);
      }

      @Override
      public Object setValue(Object value) {
         Object answer = this.value;
         this.value = value;
         return answer;
      }

      @Override
      public boolean equals(Object obj) {
         if (obj == this) {
            return true;
         } else if (!(obj instanceof java.util.Map.Entry)) {
            return false;
         } else {
            java.util.Map.Entry other = (java.util.Map.Entry)obj;
            return (this.getKey() == null ? other.getKey() == null : this.getKey().equals(other.getKey()))
               && (this.getValue() == null ? other.getValue() == null : this.getValue().equals(other.getValue()));
         }
      }

      @Override
      public int hashCode() {
         return (this.getKey() == null ? 0 : this.getKey().hashCode()) ^ (this.getValue() == null ? 0 : this.getValue().hashCode());
      }
   }

   public final class DefaultMapEntry extends ReferenceMap.AbstractMapEntry {
      public DefaultMapEntry(Object key, Object value) {
         super(key, value);
      }

      public DefaultMapEntry(ReferenceMap.KeyValue pair) {
         super(pair.getKey(), pair.getValue());
      }

      public DefaultMapEntry(java.util.Map.Entry entry) {
         super(entry.getKey(), entry.getValue());
      }
   }

   private class Entry implements java.util.Map.Entry, ReferenceMap.KeyValue {
      Object key;
      Object value;
      int hash;
      ReferenceMap.Entry next;

      public Entry(Object key, int hash, Object value, ReferenceMap.Entry next) {
         this.key = key;
         this.hash = hash;
         this.value = value;
         this.next = next;
      }

      @Override
      public Object getKey() {
         return ReferenceMap.this.keyType > 0 ? ((Reference)this.key).get() : this.key;
      }

      @Override
      public Object getValue() {
         return ReferenceMap.this.valueType > 0 ? ((Reference)this.value).get() : this.value;
      }

      @Override
      public Object setValue(Object object) {
         Object old = this.getValue();
         if (ReferenceMap.this.valueType > 0) {
            ((Reference)this.value).clear();
         }

         this.value = ReferenceMap.this.toReference(ReferenceMap.this.valueType, object, this.hash);
         return old;
      }

      @Override
      public boolean equals(Object o) {
         if (o == null) {
            return false;
         } else if (o == this) {
            return true;
         } else if (!(o instanceof java.util.Map.Entry)) {
            return false;
         } else {
            java.util.Map.Entry entry = (java.util.Map.Entry)o;
            Object key = entry.getKey();
            Object value = entry.getValue();
            return key != null && value != null ? key.equals(this.getKey()) && value.equals(this.getValue()) : false;
         }
      }

      @Override
      public int hashCode() {
         Object v = this.getValue();
         return this.hash ^ (v == null ? 0 : v.hashCode());
      }

      @Override
      public String toString() {
         return this.getKey() + "=" + this.getValue();
      }

      boolean purge(Reference ref) {
         boolean r = ReferenceMap.this.keyType > 0 && this.key == ref;
         r = r || ReferenceMap.this.valueType > 0 && this.value == ref;
         if (r) {
            if (ReferenceMap.this.keyType > 0) {
               ((Reference)this.key).clear();
            }

            if (ReferenceMap.this.valueType > 0) {
               ((Reference)this.value).clear();
            } else if (ReferenceMap.this.purgeValues) {
               this.value = null;
            }
         }

         return r;
      }
   }

   private class EntryIterator implements Iterator {
      int index = ReferenceMap.this.size() != 0 ? ReferenceMap.this.table.length : 0;
      ReferenceMap.Entry entry;
      ReferenceMap.Entry previous;
      Object nextKey;
      Object nextValue;
      Object currentKey;
      Object currentValue;
      int expectedModCount = ReferenceMap.this.modCount;

      public EntryIterator() {
      }

      @Override
      public boolean hasNext() {
         this.checkMod();

         while (this.nextNull()) {
            ReferenceMap.Entry e = this.entry;
            int i = this.index;

            while (e == null && i > 0) {
               e = ReferenceMap.this.table[--i];
            }

            this.entry = e;
            this.index = i;
            if (e == null) {
               this.currentKey = null;
               this.currentValue = null;
               return false;
            }

            this.nextKey = e.getKey();
            this.nextValue = e.getValue();
            if (this.nextNull()) {
               this.entry = this.entry.next;
            }
         }

         return true;
      }

      private void checkMod() {
         if (ReferenceMap.this.modCount != this.expectedModCount) {
            throw new ConcurrentModificationException();
         }
      }

      private boolean nextNull() {
         return this.nextKey == null || this.nextValue == null;
      }

      protected ReferenceMap.Entry nextEntry() {
         this.checkMod();
         if (this.nextNull() && !this.hasNext()) {
            throw new NoSuchElementException();
         } else {
            this.previous = this.entry;
            this.entry = this.entry.next;
            this.currentKey = this.nextKey;
            this.currentValue = this.nextValue;
            this.nextKey = null;
            this.nextValue = null;
            return this.previous;
         }
      }

      @Override
      public Object next() {
         return this.nextEntry();
      }

      @Override
      public void remove() {
         this.checkMod();
         if (this.previous == null) {
            throw new IllegalStateException();
         } else {
            ReferenceMap.this.remove(this.currentKey);
            this.previous = null;
            this.currentKey = null;
            this.currentValue = null;
            this.expectedModCount = ReferenceMap.this.modCount;
         }
      }
   }

   private class KeyIterator extends ReferenceMap.EntryIterator {
      private KeyIterator() {
      }

      @Override
      public Object next() {
         return this.nextEntry().getKey();
      }
   }

   public interface KeyValue {
      Object getKey();

      Object getValue();
   }

   private static class SoftRef extends SoftReference {
      private int hash;

      public SoftRef(int hash, Object r, ReferenceQueue q) {
         super(r, q);
         this.hash = hash;
      }

      @Override
      public int hashCode() {
         return this.hash;
      }
   }

   private class ValueIterator extends ReferenceMap.EntryIterator {
      private ValueIterator() {
      }

      @Override
      public Object next() {
         return this.nextEntry().getValue();
      }
   }

   private static class WeakRef extends WeakReference {
      private int hash;

      public WeakRef(int hash, Object r, ReferenceQueue q) {
         super(r, q);
         this.hash = hash;
      }

      @Override
      public int hashCode() {
         return this.hash;
      }
   }
}
