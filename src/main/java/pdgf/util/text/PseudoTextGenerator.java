package pdgf.util.text;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Properties;
import pdgf.common.io.resources.ResourceManager;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.util.io.resources.file.FileHandler;
import pdgf.util.io.resources.file.LineAccessFile;
import pdgf.util.random.PdgfDefaultRandom;

public class PseudoTextGenerator {
   private static PseudoTextGenerator ptg = null;
   private static Properties props;
   private static final String PROPERTIES_FILE = "config/PseudoTextGenerator.properties";
   private static LineAccessFile adjectives;
   private static LineAccessFile adverbs;
   private static LineAccessFile auxiliaries;
   private static LineAccessFile nouns;
   private static LineAccessFile prepositions;
   private static LineAccessFile terminators;
   private static LineAccessFile verbs;
   private static final char[] THE = "the ".toCharArray();

   private PseudoTextGenerator() {
   }

   public static synchronized PseudoTextGenerator instance() throws IOException {
      if (ptg == null) {
         ptg = new PseudoTextGenerator();
         initialize();
      }

      return ptg;
   }

   public static void main(String[] args) throws IOException {
      PseudoTextGenerator pt = instance();
      StringBuilder str = new StringBuilder();
      AbstractPDGFRandom rnd = new PdgfDefaultRandom();
      InputStreamReader in = new InputStreamReader(System.in);

      int foo;
      do {
         str.setLength(0);
         pt.newSentence(str, rnd);
         System.out.println(str.toString());
         foo = in.read();
      } while (foo != 113);
   }

   private static void initialize() throws IOException {
      props = new Properties();
      InputStream is = null;
      if (is == null) {
         is = ResourceManager.instance().getResource("config/PseudoTextGenerator.properties");
      }

      if (is == null) {
         is = PseudoTextGenerator.class.getClassLoader().getResourceAsStream("config/PseudoTextGenerator.properties");
      }

      if (is == null) {
         File f = new File("config/PseudoTextGenerator.properties");
         if (f.exists()) {
            try {
               is = new FileInputStream("config/PseudoTextGenerator.properties");
            } catch (Exception var3) {
            }
         }
      }

      props.load(is);
      adjectives = getLineAccessFile("PseudoTextGenerator.adjectives");
      adverbs = getLineAccessFile("PseudoTextGenerator.adverbs");
      auxiliaries = getLineAccessFile("PseudoTextGenerator.auxiliaries");
      nouns = getLineAccessFile("PseudoTextGenerator.nouns");
      prepositions = getLineAccessFile("PseudoTextGenerator.prepositions");
      terminators = getLineAccessFile("PseudoTextGenerator.terminators");
      verbs = getLineAccessFile("PseudoTextGenerator.verbs");
   }

   private static LineAccessFile getLineAccessFile(String name) throws IOException {
      return FileHandler.instance().getLineAccessFile(props.getProperty(name));
   }

   public void newSentence(StringBuilder str, AbstractPDGFRandom r) {
      int choose = r.nextInt(5);
      switch (choose) {
         case 0:
            this.nounPhrase(str, r);
            this.verbPhrase(str, r);
            break;
         case 1:
            this.nounPhrase(str, r);
            this.verbPhrase(str, r);
            this.prepositionalPhrase(str, r);
            break;
         case 2:
            this.nounPhrase(str, r);
            this.verbPhrase(str, r);
            this.nounPhrase(str, r);
            break;
         case 3:
            this.nounPhrase(str, r);
            this.prepositionalPhrase(str, r);
            this.verbPhrase(str, r);
            this.nounPhrase(str, r);
            break;
         case 4:
            this.nounPhrase(str, r);
            this.prepositionalPhrase(str, r);
            this.verbPhrase(str, r);
            this.prepositionalPhrase(str, r);
      }

      this.getTerminator(str, r);
   }

   private void getWord(StringBuilder str, LineAccessFile file, AbstractPDGFRandom r) {
      str.append(file.nextRandomLine(r));
      str.append(' ');
   }

   void verbPhrase(StringBuilder str, AbstractPDGFRandom r) {
      int choose = r.nextInt(4);
      switch (choose) {
         case 0:
            this.getWord(str, verbs, r);
            break;
         case 1:
            this.getWord(str, auxiliaries, r);
            this.getWord(str, verbs, r);
            break;
         case 2:
            this.getWord(str, verbs, r);
            this.getWord(str, adverbs, r);
            break;
         case 3:
            this.getWord(str, auxiliaries, r);
            this.getWord(str, verbs, r);
            this.getWord(str, adverbs, r);
      }
   }

   void nounPhrase(StringBuilder str, AbstractPDGFRandom r) {
      int choose = r.nextInt(4);
      switch (choose) {
         case 0:
            this.getWord(str, nouns, r);
            break;
         case 1:
            this.getWord(str, adjectives, r);
            this.getWord(str, nouns, r);
            break;
         case 2:
            this.getWord(str, adjectives, r);
            this.getWord(str, adjectives, r);
            this.getWord(str, nouns, r);
            break;
         case 3:
            this.getWord(str, adverbs, r);
            this.getWord(str, adjectives, r);
            this.getWord(str, nouns, r);
      }
   }

   void prepositionalPhrase(StringBuilder str, AbstractPDGFRandom r) {
      this.getWord(str, prepositions, r);
      str.append(THE);
      this.nounPhrase(str, r);
   }

   private void getTerminator(StringBuilder str, AbstractPDGFRandom r) {
      str.setLength(str.length() - 1);
      this.getWord(str, terminators, r);
   }
}
