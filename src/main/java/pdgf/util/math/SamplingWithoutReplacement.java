package pdgf.util.math;

import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;

public class SamplingWithoutReplacement {
   private int[] urn = null;
   private int currentMax = 0;

   public SamplingWithoutReplacement(int startSize) {
      this.reset(startSize);
   }

   public void resetRemaining() {
      this.currentMax = this.urn.length - 1;
   }

   public void reset(int startSize) {
      if (this.urn == null || this.urn.length != startSize) {
         this.urn = new int[startSize];
      }

      int i = 0;

      while (i < this.urn.length) {
         this.urn[i] = i++;
      }

      this.currentMax = this.urn.length - 1;
   }

   public int nextSample(Random r) {
      if (this.currentMax < 0) {
         throw new NoSuchElementException(this.currentMax + "");
      } else {
         if (this.currentMax > 0) {
            swap(this.urn, r.nextInt(this.currentMax), this.currentMax);
         }

         return this.urn[this.currentMax--];
      }
   }

   public <E> E nextSample(List<E> l, Random r) {
      return l.get(this.nextSample(r));
   }

   public boolean hasNext() {
      return this.currentMax >= 0;
   }

   public int getRemainingSamples() {
      return this.currentMax;
   }

   private static void swap(int[] array, int i, int j) {
      int tmp = array[i];
      array[i] = array[j];
      array[j] = tmp;
   }

   public int getStartSize() {
      return this.urn.length;
   }

   public int getRemainingSize() {
      return this.currentMax;
   }

   public static void main(String[] args) {
      String[] samples = new String[]{"foo", "bar", "alice", "bob"};
      List<String> list = Arrays.asList(samples);
      Random r = new Random();
      SamplingWithoutReplacement urn = new SamplingWithoutReplacement(samples.length);

      while (urn.hasNext()) {
         int randomIndex = urn.nextSample(r);
         String randElement = list.get(randomIndex);
         String randElement2 = samples[randomIndex];
         System.out.println(randElement + " " + randElement2);
      }

      urn.resetRemaining();

      while (urn.hasNext()) {
         String randElement = urn.nextSample(list, r);
         System.out.println(randElement);
      }
   }
}
