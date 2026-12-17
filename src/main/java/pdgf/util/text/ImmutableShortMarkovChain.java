package pdgf.util.text;

import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;

public class ImmutableShortMarkovChain extends ImmutableMarkovChain {
   protected Map<MarkovChain.PrefixIF, short[]> statetab;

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
      Map<MarkovChain.PrefixIF, short[]> statetab = this.statetab;

      for (int i = 0; i < nwords; i++) {
         short[] suffixes = statetab.get(mutablePrefix);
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

      for (Entry<MarkovChain.PrefixIF, short[]> iterable_element : this.statetab.entrySet()) {
         sum += ((short[])iterable_element.getValue()).length;
      }

      return sum;
   }
}
