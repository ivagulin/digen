package pdgf.util.io.generator;

import java.io.UnsupportedEncodingException;
import java.util.ArrayList;
import java.util.Collection;

public class NamedArrayList<E> extends ArrayList<E> implements Writeable {
   private String name;
   private ArrayList<String> itemNames;

   public NamedArrayList(String name) {
      this.name = name;
      this.itemNames = new ArrayList<>();
   }

   public NamedArrayList(String name, int size) {
      super(size);
      this.name = name;
      this.itemNames = new ArrayList<>(size);
   }

   @Override
   public boolean add(E e) {
      boolean res = super.add(e);
      this.itemNames.add(null);
      this.check();
      return res;
   }

   private void check() {
      if (this.size() != this.itemNames.size()) {
         throw new IllegalStateException("size missmatch: " + this.size() + " names: " + this.itemNames.size());
      }
   }

   @Override
   public void add(int index, E element) {
      super.add(index, element);
      this.itemNames.add(index, null);
      this.check();
   }

   public void add(E element, String elementName) {
      super.add(element);
      this.itemNames.add(elementName);
      this.check();
   }

   @Override
   public boolean addAll(Collection<? extends E> c) {
      if (c instanceof NamedArrayList) {
         NamedArrayList<? extends E> nn = (NamedArrayList<? extends E>)c;
         this.itemNames.addAll(nn.itemNames);
      }

      return super.addAll(c);
   }

   public void setElementName(int idx, String elementName) {
      this.itemNames.ensureCapacity(idx + 1);
      this.itemNames.set(idx, elementName);
      this.check();
   }

   public String getElementName(int idx) {
      return this.itemNames.get(idx);
   }

   public NamedArrayList(String name, Collection<? extends E> col) {
      super(col);
      this.name = name;
   }

   public NamedArrayList(NamedArrayList<E> namedList) {
      this(namedList.name, namedList);
   }

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   @Override
   public Writeable clone() {
      NamedArrayList<E> copy = (NamedArrayList<E>)super.clone();
      copy.itemNames = (ArrayList<String>)this.itemNames.clone();
      return copy;
   }

   @Override
   public String toString() {
      return this.name + super.toString();
   }

   public static void main(String[] args) throws UnsupportedEncodingException {
      NamedArrayList<StringBuilder> foo = new NamedArrayList<>("foo");
      foo.add(new StringBuilder("a"));
      foo.add(new StringBuilder("b"));
      foo.add(new StringBuilder("c"));
      NamedArrayList<StringBuilder> bar = (NamedArrayList<StringBuilder>)foo.clone();
      System.out.println("foo: " + foo);
      System.out.println("bar: " + bar);
      System.out.println("do modification to foo. add");
      foo.add(new StringBuilder("d"));
      System.out.println("foo: " + foo);
      System.out.println("bar: " + bar);
      System.out.println("do modification to foo. mutate first");
      foo.get(0).append("aaa");
      System.out.println("foo: " + foo);
      System.out.println("bar: " + bar);
      System.out.println("do modification to bar. add");
      bar.add(new StringBuilder("zz"));
      System.out.println("foo: " + foo);
      System.out.println("bar: " + bar);
   }
}
