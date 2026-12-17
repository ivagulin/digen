package pdgf.util.text.suggest;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.search.spell.Dictionary;
import org.apache.lucene.search.spell.PlainTextDictionary;
import org.apache.lucene.search.spell.SpellChecker;
import org.apache.lucene.search.suggest.InputIterator;
import org.apache.lucene.store.RAMDirectory;
import org.apache.lucene.util.Version;
import pdgf.common.io.FastByteArrayOutputStream;
import pdgf.core.dbSchema.Element;

class Checker {
   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Object[] words) throws IOException {
      Dictionary dict = Checker.LuceneDictionaryBuilder.toLucenePlainTextDictionary(words);
      return suggest(wordForSuggestions, suggestionsNumber, dict);
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Element[] elements) throws IOException {
      Dictionary dict = Checker.LuceneDictionaryBuilder.toLucenePlainTextDictionary(elements);
      return suggest(wordForSuggestions, suggestionsNumber, dict);
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, String[] words) throws IOException {
      Dictionary dict = Checker.LuceneDictionaryBuilder.toLucenePlainTextDictionary(words);
      return suggest(wordForSuggestions, suggestionsNumber, dict);
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Map<String, ?> wordSrc) {
      Dictionary dict = Checker.LuceneDictionaryBuilder.toLucenePlainTextDictionary(wordSrc);
      return suggest(wordForSuggestions, suggestionsNumber, dict);
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, List<Class> wordSrc) {
      Dictionary dict = Checker.LuceneDictionaryBuilder.toLucenePlainTextDictionary(wordSrc);
      return suggest(wordForSuggestions, suggestionsNumber, dict);
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Dictionary dict) {
      try {
         InputIterator iter = dict.getEntryIterator();
         SpellChecker spellchecker = new SpellChecker(new RAMDirectory());
         IndexWriterConfig iwc = new IndexWriterConfig(Version.LUCENE_4_9, new StandardAnalyzer(Version.LUCENE_4_9));
         spellchecker.indexDictionary(dict, iwc, false);
         String[] suggestions = spellchecker.suggestSimilar(wordForSuggestions, 100);
         suggestions = Arrays.copyOf(suggestions, Math.min(suggestionsNumber, suggestions.length));
         spellchecker.close();
         return suggestions;
      } catch (Throwable var7) {
         var7.printStackTrace();
         return null;
      }
   }

   public static class LuceneDictionaryBuilder {
      FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
      OutputStreamWriter osw = new OutputStreamWriter(this.fbos);

      public void append(String str) {
         try {
            this.osw.write(str);
            this.osw.write(10);
         } catch (IOException var3) {
            var3.printStackTrace();
         }
      }

      public static Dictionary toLucenePlainTextDictionary(Object[] words) {
         FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
         OutputStreamWriter osw = new OutputStreamWriter(fbos);

         try {
            for (Object word : words) {
               osw.write(word.toString());
               osw.write(10);
            }

            osw.close();
         } catch (IOException var7) {
            var7.printStackTrace();
         }

         return new PlainTextDictionary(fbos.getInputStream());
      }

      public static Dictionary toLucenePlainTextDictionary(Element[] elements) {
         FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
         OutputStreamWriter osw = new OutputStreamWriter(fbos);

         try {
            for (Element e : elements) {
               osw.write(e.getName());
               osw.write(10);
            }

            osw.close();
         } catch (IOException var7) {
            var7.printStackTrace();
         }

         return new PlainTextDictionary(fbos.getInputStream());
      }

      public static Dictionary toLucenePlainTextDictionary(List<Class> wordSrc) {
         FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
         OutputStreamWriter osw = new OutputStreamWriter(fbos);

         try {
            for (Class clazz : wordSrc) {
               osw.write(clazz.getName());
               osw.write(10);
               if (clazz.getName().startsWith("pdgf.")) {
                  osw.write(clazz.getSimpleName());
                  osw.write(10);
               }
            }

            osw.close();
         } catch (IOException var5) {
            var5.printStackTrace();
         }

         return new PlainTextDictionary(fbos.getInputStream());
      }

      public static Dictionary toLucenePlainTextDictionary(Map<String, ?> wordSrc) {
         FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
         OutputStreamWriter osw = new OutputStreamWriter(fbos);

         try {
            for (String string : wordSrc.keySet()) {
               osw.write(string);
               osw.write(10);
            }

            osw.close();
         } catch (IOException var5) {
            var5.printStackTrace();
         }

         return new PlainTextDictionary(fbos.getInputStream());
      }

      private static PlainTextDictionary toLucenePlainTextDictionary(String[] words) {
         FastByteArrayOutputStream fbos = new FastByteArrayOutputStream();
         OutputStreamWriter osw = new OutputStreamWriter(fbos);

         try {
            for (String string : words) {
               osw.write(string);
               osw.write(10);
            }

            osw.close();
         } catch (IOException var7) {
            var7.printStackTrace();
         }

         return new PlainTextDictionary(fbos.getInputStream());
      }

      private PlainTextDictionary toLucenePlainTextDictionary() {
         try {
            this.osw.close();
         } catch (IOException var2) {
            var2.printStackTrace();
         }

         return new PlainTextDictionary(this.fbos.getInputStream());
      }
   }
}
