package pdgf.generator;

import java.io.File;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLDecoder;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import org.apache.log4j.Logger;
import pdgf.common.NumberUtils;
import pdgf.common.io.resources.ResourceManager;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.text.MarkovChain;

public class BigBenchReviewGenerator extends Generator {
   private static final Logger log = Logger.getLogger(BigBenchReviewGenerator.class);
   private static final boolean parallelLoading = false;
   private static final boolean DEBUG = false;
   private String markovChainsPath;
   private HashMap<String, MarkovChain[]> cache = new HashMap<>();
   private StringBuilder stringBuffer = new StringBuilder();

   public BigBenchReviewGenerator() throws ConfigurationException {
      super("generates reviews");
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
      if (this.getProject().isClone()) {
         this.cache = ((BigBenchReviewGenerator)this.getCloneSource()).cache;
      } else {
         long time = System.currentTimeMillis();
         log.info("Initializing review generation system. This could take some time...");
         HashMap<String, MarkovChain[]> tmpCache = new HashMap<>();

         List<ResourceManager.Resource> markovFiles;
         try {
            markovFiles = ResourceManager.instance().getResources(this.markovChainsPath, new FilenameFilter() {
               @Override
               public boolean accept(File dir, String name) {
                  return name.endsWith(".bin");
               }
            });
         } catch (IOException var21) {
            throw new ConfigurationException("Could not find path to '" + this.markovChainsPath + "' ", var21);
         }

         if (markovFiles != null && !markovFiles.isEmpty()) {
            for (ResourceManager.Resource markovResource : markovFiles) {
               String urlAsString = "";

               try {
                  urlAsString = URLDecoder.decode(markovResource.getURL().toString(), "UTF-8");
               } catch (UnsupportedEncodingException var20) {
                  var20.printStackTrace();
               }

               int delimPos = Math.max(0, urlAsString.lastIndexOf(47) + 1);
               String name = urlAsString.substring(delimPos, urlAsString.lastIndexOf(46));
               delimPos = name.lastIndexOf(95);
               if (delimPos >= 0) {
                  String key = name.substring(0, delimPos);
                  String num = name.substring(delimPos + 1);

                  int arrayPos;
                  try {
                     arrayPos = Integer.parseInt(num) - 1;
                  } catch (NumberFormatException var22) {
                     continue;
                  }

                  MarkovChain[] tmp = tmpCache.get(key);
                  if (tmp == null) {
                     tmp = new MarkovChain[5];
                     tmpCache.put(key, tmp);
                  }

                  MarkovChain[] value = tmp;

                  try {
                     MarkovChain chain = MarkovChainGenerator.MarkovChainInstanceCache.instance().addAndGet(key, markovResource.getInputStream());
                     value[arrayPos] = chain;
                  } catch (ClassNotFoundException var18) {
                  } catch (IOException var19) {
                  }
               }
            }

            this.cache = tmpCache;
            log.info("Initializing review generation system. DONE " + NumberUtils.formatTime(System.currentTimeMillis() - time));

            for (String key : this.cache.keySet()) {
               log.debug("'" + key + "'");
            }
         } else {
            throw new ConfigurationException("Could not find path to '" + this.markovChainsPath + "'");
         }
      }
   }

   private void printClasspath() {
      log.debug("URLClassLoader");

      for (URL u : ((URLClassLoader)ResourceManager.instance().getClassLoader()).getURLs()) {
         log.debug(u);
      }

      String path = this.markovChainsPath;
      log.debug("ENUMERATE CLASSPATH: " + path);

      try {
         Enumeration<URL> urls = ResourceManager.instance().getClassLoader().getResources(path);

         while (urls.hasMoreElements()) {
            log.debug(urls.nextElement());
         }
      } catch (IOException var8) {
         var8.printStackTrace();
      }

      path = this.markovChainsPath + "/";
      log.debug("ENUMERATE CLASSPATH: " + path);

      try {
         Enumeration<URL> var14 = ResourceManager.instance().getClassLoader().getResources(path);

         while (var14.hasMoreElements()) {
            log.debug(var14.nextElement());
         }
      } catch (IOException var7) {
         var7.printStackTrace();
      }

      path = "/" + this.markovChainsPath;
      log.debug("ENUMERATE CLASSPATH: " + path);

      try {
         Enumeration<URL> var15 = ResourceManager.instance().getClassLoader().getResources(path);

         while (var15.hasMoreElements()) {
            log.debug(var15.nextElement());
         }
      } catch (IOException var6) {
         var6.printStackTrace();
      }

      path = "/" + this.markovChainsPath + "/";
      log.debug("ENUMERATE CLASSPATH: " + path);

      try {
         Enumeration<URL> var16 = ResourceManager.instance().getClassLoader().getResources(path);

         while (var16.hasMoreElements()) {
            log.debug(var16.nextElement());
         }
      } catch (IOException var5) {
         var5.printStackTrace();
      }
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext gc, FieldValueDTO fvdto) throws Exception {
      HashMap<String, MarkovChain[]> chains = this.cache;
      this.runSubGenerator(0, rng, gc, fvdto);
      int rating = ((WeightedListGenerator.WeightedListWriteable)fvdto.getValue()).getChoice() + 1;
      this.runSubGenerator(1, rng, gc, fvdto);
      Object o = fvdto.getValue();
      if (o instanceof WeightedListGenerator.WeightedListWriteable) {
         WeightedListGenerator.WeightedListWriteable wlw = (WeightedListGenerator.WeightedListWriteable)o;
         if (wlw.getWl() == null) {
            throw new Exception("WeightedList missing");
         }

         int choice = wlw.getChoice();
         Object major_minor_cat = wlw.getWl().getValue(4, choice);
         if (major_minor_cat == null) {
            throw new Exception("WeightedList returnd null for choice:" + choice);
         }

         MarkovChain[] ratingChains = chains.get(major_minor_cat);
         if (ratingChains == null) {
            throw new Exception("No markov chains found for key: '" + major_minor_cat + "' " + major_minor_cat.getClass().getName() + " \n\t" + chains);
         }

         MarkovChain c = ratingChains[rating - 1];
         if (c == null) {
            throw new Exception("No markov chain at id" + rating);
         }

         this.stringBuffer.setLength(0);
         c.generate(this.getRandomSample(10, 1000, rng), rng, this.stringBuffer);
         fvdto.setValue(this.stringBuffer.toString());
      } else {
         this.runSubGenerator(2, rng, gc, fvdto);
      }
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(2, 3);
      this.addNodeParser(new StringParser(true, true, "markovChainsPath", "directory containing markov chains in format: <minor>_<major>_<rating>.bin", this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            BigBenchReviewGenerator.this.markovChainsPath = value;
         }
      });
   }
}
