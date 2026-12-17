package pdgf.generator;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.Provider;
import java.security.Security;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.beans.FieldValueDTO;
import pdgf.core.dataGenerator.beans.GenerationContext;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.parser.StringParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Generator;
import pdgf.util.StaticHelper;

public class HashGenerator extends Generator {
   private static final String[] DIGEST_ALGS = getCryptoImpls("MessageDigest");
   public static final String NODE_PARSER_DIGEST = "digest";
   public static final String NODE_PARSER_DIGEST_desc = "Select the message digest algorithm. Available: " + Arrays.toString((Object[])DIGEST_ALGS);
   private MessageDigest hash;
   private char[] hexDigestBuffer;

   public HashGenerator() throws ConfigurationException {
      super("Calculates the hashcode of a value computed by a subgenerator");
   }

   private static String[] getCryptoImpls(String serviceType) {
      Set<String> result = new HashSet<String>();
      Provider[] providers = Security.getProviders();

      for (int i = 0; i < providers.length; i++) {
         for (Object keyObj : providers[i].keySet()) {
            String key = ((String)keyObj).split(" ")[0];
            if (key.startsWith(serviceType + ".")) {
               result.add(key.substring(serviceType.length() + 1));
            } else if (key.startsWith("Alg.Alias." + serviceType + ".")) {
               result.add(key.substring(serviceType.length() + 11));
            }
         }
      }

      return result.toArray(new String[result.size()]);
   }

   private void setDigest(String name) throws NoSuchAlgorithmException {
      this.hash = MessageDigest.getInstance(name);
      this.hexDigestBuffer = new char[this.hash.getDigestLength() * 2];
   }

   @Override
   public void nextValue(AbstractPDGFRandom rng, GenerationContext generationContext, FieldValueDTO currentFieldValue) throws Exception {
      this.runSubGeneratorIfPresent(0, rng, generationContext, currentFieldValue);
      byte[] digest = this.hash.digest(currentFieldValue.toString().getBytes());
      StaticHelper.byteArrayToHexChars(digest, this.hexDigestBuffer, 0);
      String asString = new String(this.hexDigestBuffer);
      currentFieldValue.setValue(asString);
   }

   @Override
   protected void initStage0_configParsers() throws ConfigurationException {
      this.setSubGeneratorsUsed(0, 1);
      this.addNodeParser(new StringParser(true, true, "digest", NODE_PARSER_DIGEST_desc, this) {
         @Override
         public void retrieveParsedValues(String value) throws XmlException, ConfigurationException {
            try {
               HashGenerator.this.setDigest(value);
            } catch (NoSuchAlgorithmException var3) {
               this.error(var3);
            }
         }

         @Override
         public String[] getAllowedValues() {
            return HashGenerator.DIGEST_ALGS;
         }
      });
   }

   @Override
   public void initialize(int workers) throws ConfigurationException, XmlException {
   }
}
