package pdgf.util.text.suggest;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import pdgf.core.dbSchema.Element;

public class MySpellChecker {
   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, String[] words) throws IOException {
      if (suggestionsNumber <= 0) {
         return null;
      } else {
         try {
            return Checker.suggest(wordForSuggestions, suggestionsNumber, words);
         } catch (Throwable var4) {
            return null;
         }
      }
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Element[] elements) throws IOException {
      if (suggestionsNumber <= 0) {
         return null;
      } else {
         try {
            return Checker.suggest(wordForSuggestions, suggestionsNumber, elements);
         } catch (Throwable var4) {
            return null;
         }
      }
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Object[] elements) throws IOException {
      if (suggestionsNumber <= 0) {
         return null;
      } else {
         try {
            return Checker.suggest(wordForSuggestions, suggestionsNumber, elements);
         } catch (Throwable var4) {
            return null;
         }
      }
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, Map<String, ?> wordSrc) {
      if (suggestionsNumber <= 0) {
         return null;
      } else {
         try {
            return Checker.suggest(wordForSuggestions, suggestionsNumber, wordSrc);
         } catch (Throwable var4) {
            return null;
         }
      }
   }

   public static String[] suggest(String wordForSuggestions, int suggestionsNumber, List<Class> wordSrc) {
      if (suggestionsNumber <= 0) {
         return null;
      } else {
         try {
            return Checker.suggest(wordForSuggestions, suggestionsNumber, wordSrc);
         } catch (Throwable var4) {
            return null;
         }
      }
   }
}
