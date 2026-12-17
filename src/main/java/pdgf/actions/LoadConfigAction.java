package pdgf.actions;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import org.apache.log4j.Logger;
import org.xml.sax.SAXException;
import pdgf.Controller;
import pdgf.common.io.IOUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.Constants;

public class LoadConfigAction extends Action {
   private static Logger log = Logger.getLogger(LoadConfigAction.class);

   public LoadConfigAction() {
      super(
         "load",
         "l",
         "<Filename>",
         "read and parse a XML configuration file (schema or project config).\nNOTE: Replaces previously imported configuration without asking.",
         1,
         1,
         100
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ConfigurationException, ActionRunPreconditionException, ActionRunPreconditionException, IOException {
      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (!dataGen.isStarted()) {
         if (tokens != null && tokens.length == 2) {
            InputStream is = null;
            log.warn("\n Searching for cfg file: " + tokens[1]);
            is = this.findResouce(tokens[1]);
            if (is == null) {
               log.debug("Config file \"" + tokens[1] + "\" not found. Searching for file in standard config file dir: " + Constants.CONFIG_FILE_DIR + "/");
               is = this.findResouce(Constants.CONFIG_FILE_DIR + "/" + tokens[1]);
            }

            if (is == null) {
               throw new ActionRunPreconditionException("Config file \"" + tokens[1] + "\" not found. ");
            } else {
               loadXML(is);
            }
         } else {
            throw new ActionRunPreconditionException("Number of arguments is wrong");
         }
      } else {
         throw new ActionRunPreconditionException("Cannot load config file while data generation proccess is running");
      }
   }

   public InputStream findResouce(String resource) throws ActionRunPreconditionException {
      try {
         InputStream is = Controller.getInstance().getResourceManager().getResource(resource);

         try {
            URL u = Controller.getInstance().getResourceManager().getResourceAsURL(resource);
            if (is != null) {
               if (u != null) {
                  log.warn("Found config file: " + u);
               } else {
                  log.debug("Config file URL is missing! :" + resource);
               }
            }
         } catch (Exception var4) {
            log.debug(var4);
         }

         return is;
      } catch (Exception var5) {
         log.debug(var5);
         return null;
      }
   }

   public static void loadXML(InputStream xmlConfigFile) throws XmlException, ConfigurationException, ActionRunPreconditionException {
      Exception exc = null;

      try {
         parseXmlFile(xmlConfigFile);
      } catch (SAXException var13) {
         exc = var13;
      } catch (IOException var14) {
         exc = var14;
      } finally {
         try {
            xmlConfigFile.close();
         } catch (IOException var12) {
         }
      }

      if (exc != null) {
         throw new XmlException(exc);
      } else {
         Controller.getInstance()
            .getDataGenerator()
            .configChanged(Controller.getInstance().getProject().isGenerationConfigLoaded(), Controller.getInstance().getProject().isSchemaConfigLoaded());
      }
   }

   private static void parseXmlFile(InputStream is) throws IOException, SAXException, XmlException, ConfigurationException, ActionRunPreconditionException {
      byte[] data = IOUtil.toByteArray(is);
      loadXML(data);
   }

   public boolean checkFile(File f) {
      return f != null && f.exists() && f.isFile() && f.canRead();
   }

   public static void loadXML(byte[] schemaConfigFileBytes) throws SAXException, XmlException, ConfigurationException, IOException {
      Controller.getInstance().getProject().initStage1_parseByteConfig(schemaConfigFileBytes);
   }
}
