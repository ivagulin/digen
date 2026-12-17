package pdgf.generator;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import pdgf.common.io.resources.ResourceManager;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.LongParser;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.text.ImmutableMarkovChain;
import pdgf.util.text.MarkovChain;

public class MarkovChainGenerator extends Generator {
   private int min;
   private int max;
   private String filename;
   private MarkovChain chain;
   private int maxFieldSize;
   private StringBuilder reuseableBuffer = new StringBuilder();

   public MarkovChainGenerator() throws ConfigurationException {
      super("generates samples based on an loaded chain");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.getProject().isClone()) {
         this.chain = ((MarkovChainGenerator)this.getCloneSource()).chain;
      } else {
         try {
            this.chain = MarkovChainGenerator.MarkovChainInstanceCache.instance()
               .addAndGet(this.filename, ResourceManager.instance().getResource(this.filename));
            if (this.chain == null) {
               this.error("File: " + this.filename + " not found");
            }
         } catch (ClassNotFoundException var3) {
            throw new ConfigurationException(var3);
         } catch (IOException var4) {
            throw new ConfigurationException(var4);
         }
      }

      this.maxFieldSize = this.getParentField().getSize();
      if (this.maxFieldSize <= 0) {
         this.maxFieldSize = Integer.MAX_VALUE;
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      StringBuilder buffer = this.reuseableBuffer;
      buffer.setLength(0);
      this.chain.generate(this.getRandomSample(this.min, this.max, rng), rng, buffer);
      if (buffer.length() > this.maxFieldSize) {
         buffer.setLength(this.maxFieldSize);
      }

      currentFieldValue.setValue(buffer.toString());
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "min", "min sample length", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            MarkovChainGenerator.this.min = (int)theParsedValue;
         }
      });
      this.addNodeParser(new LongParser(0L, 2147483647L, true, true, "max", "max sample length", this) {
         @Override
         public void retrieveParsedValues(long theParsedValue) throws XmlException, ConfigurationException {
            MarkovChainGenerator.this.max = (int)theParsedValue;
         }
      });
      this.addNodeParser(new StringParser(true, true, "file", "", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            MarkovChainGenerator.this.filename = value;
         }
      });
   }

   public static class MarkovChainInstanceCache {
      private Map<Object, MarkovChain> cache = new HashMap<>();
      private static final MarkovChainGenerator.MarkovChainInstanceCache ME = new MarkovChainGenerator.MarkovChainInstanceCache();

      private MarkovChainInstanceCache() {
      }

      public static MarkovChainGenerator.MarkovChainInstanceCache instance() {
         return ME;
      }

      public MarkovChain get(Object key) {
         return this.cache.get(key);
      }

      public Map<Object, MarkovChain> getAll(Object key) {
         return Collections.unmodifiableMap(this.cache);
      }

      public synchronized MarkovChain addAndGet(Object key, InputStream file) throws IOException, ClassNotFoundException {
         MarkovChain chain = this.get(key);
         if (chain == null) {
            chain = ImmutableMarkovChain.fromBytes(file);
            this.cache.put(key, chain);
         }

         return chain;
      }
   }
}
