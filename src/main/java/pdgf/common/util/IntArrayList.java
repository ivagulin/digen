package pdgf.common.util;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.NoSuchElementException;

public class IntArrayList implements List<Integer>, Cloneable, Serializable {
   private int[] items;
   private int size;
   private int modCount;
   private static final int MAX_ARRAY_SIZE = 2147483639;

   public IntArrayList(int capacity) {
      this.items = new int[capacity];
   }

   public IntArrayList(IntArrayList source) {
      this.items = Arrays.copyOf(source.items, source.items.length);
      this.size = source.size;
   }

   @Override
   public int size() {
      return this.size;
   }

   public Integer get(int index) {
      return this.items[index];
   }

   public int getInt(int index) {
      return this.items[index];
   }

   public Integer set(int index, Integer element) {
      this.items[index] = element;
      return null;
   }

   public void setInt(int index, int element) {
      this.items[index] = element;
   }

   public boolean add(Integer e) {
      return this.add(e);
   }

   public boolean addInt(int e) {
      this.checkCapacity(this.size + 1);
      this.items[this.size++] = e;
      return true;
   }

   public void add(int index, Integer element) {
      this.add(index, element);
   }

   public void addInt(int index, int element) {
      this.checkCapacity(this.size + 1);
      System.arraycopy(this.items, index, this.items, index + 1, this.size - index);
      this.items[index] = element;
      this.size++;
   }

   public void removeInt(int index) {
      this.modCount++;
      int numMoved = this.size - index - 1;
      if (numMoved > 0) {
         System.arraycopy(this.items, index + 1, this.items, index, numMoved);
      }

      this.items[--this.size] = 0;
   }

   public Integer remove(int index) {
      int oldValue = this.getInt(index);
      this.removeInt(index);
      return oldValue;
   }

   public int indexOfInt(int o) {
      int[] items = this.items;

      for (int i = 0; i < this.size; i++) {
         if (o == items[i]) {
            return i;
         }
      }

      return -1;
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
      return this.items.length - this.size;
   }

   @Override
   public boolean remove(Object o) {
      if (o != null) {
         for (int index = 0; index < this.size; index++) {
            if (o.equals(this.items[index])) {
               this.remove(index);
               return true;
            }
         }
      }

      return false;
   }

   public boolean containsInt(int o) {
      int[] items = this.items;

      for (int i = 0; i < this.size; i++) {
         if (o == items[i]) {
            return true;
         }
      }

      return false;
   }

   @Override
   public boolean contains(Object o) {
      if (o == null) {
         return false;
      } else {
         int[] items = this.items;

         for (int i = 0; i < this.size; i++) {
            if (o.equals(items[i])) {
               return true;
            }
         }

         return false;
      }
   }

   @Override
   public Object[] toArray() {
      int[] items = this.items;
      int count = this.size;
      Object[] a = new Object[count];

      for (int i = 0; i < count; i++) {
         a[i] = items[i];
      }

      return a;
   }

   @Override
   public String toString() {
      int k = this.size;
      if (k == 0) {
         return "[]";
      } else {
         StringBuilder sb = new StringBuilder();
         sb.append('[');
         int i = 0;

         while (true) {
            Object e = this.items[i];
            sb.append(e == this ? "(this Collection)" : e);
            if (i == this.size - 1) {
               return sb.append(']').toString();
            }

            sb.append(',').append(' ');
            i++;
         }
      }
   }

   @Override
   public void clear() {
      this.size = 0;
   }

   @Override
   public boolean isEmpty() {
      return this.size == 0;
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
      return new IntArrayList.Itr(0);
   }

   @Override
   public ListIterator<Integer> listIterator() {
      return new IntArrayList.Itr(0);
   }

   @Override
   public ListIterator<Integer> listIterator(int index) {
      return new IntArrayList.Itr(index);
   }

   @Override
   public int hashCode() {
      int h = 1;

      for (int i = 0; i < this.items.length; i++) {
         h = (h << 5) - h + this.getInt(i);
      }

      return h;
   }

   private void checkCapacity(int minCapacity) {
      this.modCount++;
      if (minCapacity - this.items.length > 0) {
         this.grow(minCapacity);
      }
   }

   private void grow(int minCapacity) {
      int oldCapacity = this.items.length;
      int newCapacity = oldCapacity + (oldCapacity >> 1);
      if (newCapacity - minCapacity < 0) {
         newCapacity = minCapacity;
      }

      if (newCapacity - 2147483639 > 0) {
         newCapacity = hugeCapacity(minCapacity);
      }

      this.items = Arrays.copyOf(this.items, newCapacity);
   }

   private static int hugeCapacity(int minCapacity) {
      if (minCapacity < 0) {
         throw new OutOfMemoryError();
      } else {
         return minCapacity > 2147483639 ? Integer.MAX_VALUE : 2147483639;
      }
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj instanceof IntArrayList) {
         IntArrayList other = (IntArrayList)obj;
         if (other.size == this.size) {
            for (int i = 0; i < this.size; i++) {
               if (other.items[i] != this.items[i]) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return obj.equals(this);
      }
   }

   @Override
   public Object clone() {
      return new IntArrayList(this);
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

   public int capacity() {
      return this.items.length;
   }

   private class Itr implements ListIterator<Integer> {
      int cursor;
      int lastRet = -1;
      int expectedModCount = IntArrayList.this.modCount;

      Itr(int index) {
         this.cursor = index;
      }

      @Override
      public boolean hasNext() {
         return this.cursor != IntArrayList.this.size;
      }

      public Integer next() {
         this.checkForComodification();
         int i = this.cursor;
         if (i >= IntArrayList.this.size) {
            throw new NoSuchElementException();
         } else {
            int[] elementData = IntArrayList.this.items;
            if (i >= elementData.length) {
               throw new ConcurrentModificationException();
            } else {
               this.cursor = i + 1;
               return elementData[this.lastRet = i];
            }
         }
      }

      @Override
      public void remove() {
         if (this.lastRet < 0) {
            throw new IllegalStateException();
         } else {
            this.checkForComodification();

            try {
               IntArrayList.this.remove(this.lastRet);
               this.cursor = this.lastRet;
               this.lastRet = -1;
               this.expectedModCount = IntArrayList.this.modCount;
            } catch (IndexOutOfBoundsException var2) {
               throw new ConcurrentModificationException();
            }
         }
      }

      final void checkForComodification() {
         if (IntArrayList.this.modCount != this.expectedModCount) {
            throw new ConcurrentModificationException();
         }
      }

      @Override
      public boolean hasPrevious() {
         return this.cursor != 0;
      }

      @Override
      public int nextIndex() {
         return this.cursor;
      }

      @Override
      public int previousIndex() {
         return this.cursor - 1;
      }

      public Integer previous() {
         this.checkForComodification();
         int i = this.cursor - 1;
         if (i < 0) {
            throw new NoSuchElementException();
         } else {
            int[] elementData = IntArrayList.this.items;
            if (i >= elementData.length) {
               throw new ConcurrentModificationException();
            } else {
               this.cursor = i;
               return elementData[this.lastRet = i];
            }
         }
      }

      public void set(Integer e) {
         if (this.lastRet < 0) {
            throw new IllegalStateException();
         } else {
            this.checkForComodification();

            try {
               IntArrayList.this.set(this.lastRet, e);
            } catch (IndexOutOfBoundsException var3) {
               throw new ConcurrentModificationException();
            }
         }
      }

      public void add(Integer e) {
         this.checkForComodification();

         try {
            int i = this.cursor;
            IntArrayList.this.add(i, e);
            this.cursor = i + 1;
            this.lastRet = -1;
            this.expectedModCount = IntArrayList.this.modCount;
         } catch (IndexOutOfBoundsException var3) {
            throw new ConcurrentModificationException();
         }
      }
   }
}
