package pdgf.actions;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;
import pdgf.Controller;
import pdgf.common.util.xml.PositionalDOMReader;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;

public class ReLoadConfigAction extends Action {
   public ReLoadConfigAction() {
      super(
         "reload",
         "r",
         "",
         "read and parse a XML configuration file (schema or project config).\nNOTE: Replaces previously imported configuration without asking.",
         0,
         0,
         199
      );
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ConfigurationException, ActionRunPreconditionException, ActionRunPreconditionException, SAXException, IOException {
      this.checkParamQuantity(tokens);
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (!dataGen.isStarted()) {
         this.reloadConfigFilesPrompt();
      } else {
         throw new ActionRunPreconditionException("Cannot load config file while data generation proccess is running");
      }
   }

   public void reloadConfigFilesPrompt() throws XmlException, ConfigurationException, ActionRunPreconditionException, SAXException {
      this.log.warn("All config files will be reloaded!\nPress <enter> to continue or any other key to abort...");

      try {
         String input = Controller.getInstance().getConsoleInputStream().readLine();
         if (input == null || input.isEmpty()) {
            reloadConfigFiles();
         }
      } catch (IOException var2) {
         this.log.fatal(var2);
      }
   }

   public static void reloadConfigFiles() throws XmlException, ConfigurationException, ActionRunPreconditionException, SAXException, IOException {
      Project p = Controller.getInstance().getProject();
      LoadConfigAction.loadXML(p.getSchemaConfigFileBytes());
      LoadConfigAction.loadXML(p.getGenerationConfigFileBytes());
   }

   private void parseXmlFile(File xmlFile) throws XmlException, ParserConfigurationException, SAXException, IOException, ConfigurationException, ActionRunPreconditionException, TransformerException {
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (!dataGen.isStarted()) {
         this.log.warn("\nLoading cfg file: " + xmlFile.getAbsolutePath());
         FileInputStream is = new FileInputStream(xmlFile);
         PositionalDOMReader domParser = new PositionalDOMReader(true);
         Document doc = domParser.parse(is);
         is.close();
         Controller.getInstance().getProject().initStage1_parseConfig(doc.getFirstChild());
         this.log.warn("Load SUCCESSFUL: (" + xmlFile.getName() + ")");
      } else {
         throw new ActionRunPreconditionException("Cannot load config file while data generation proccess is running");
      }
   }

   private boolean checkFile(File f) {
      return f != null && f.exists() && f.isFile() && f.canRead();
   }
}
