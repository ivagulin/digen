package pdgf.actions;

import java.io.IOException;
import org.xml.sax.SAXException;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dataGenerator.DataGenerator;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;

public class SetPropertyAction extends Action {
   public SetPropertyAction() {
      super("setProperty", "sp", "<name> <doubleValue>", "set or override a <" + Project.NODE_PARSER_property + ">.", 2, 2, 99);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ActionRunPreconditionException, ConfigurationException, ActionRunPreconditionException, SAXException {
      this.checkParamQuantity(tokens);
      Project project = Controller.getInstance().getProject();
      DataGenerator dataGen = Controller.getInstance().getDataGenerator();
      if (dataGen.isStarted()) {
         throw new ActionRunPreconditionException("Cannot get sample while data generation proccess is running");
      } else {
         if (!project.isSchemaConfigLoaded()) {
            this.setPropertie(tokens);
         } else {
            this.log.warn("All config files must be reloaded to apply changes!\nPress <enter> to continue or any other key to abort...");

            try {
               String input = Controller.getInstance().getConsoleInputStream().readLine();
               if (input == null || input.isEmpty()) {
                  this.setPropertie(tokens);
                  ReLoadConfigAction.reloadConfigFiles();
               }
            } catch (IOException var5) {
               this.log.fatal(var5);
            }
         }
      }
   }

   protected void setPropertie(String[] tokens) throws ActionRunPreconditionException {
      double number = Double.NaN;

      try {
         String propName = tokens[1];
         String propTermToParse = tokens[2];
         number = StaticHelper.parsePropertiesTerm(propTermToParse, null, Controller.getInstance().getSystemProperties());
         Double oldVal = Controller.getInstance().getProject().getXMLPropertyObject(propName);
         Controller.getInstance().setSystemProperty(propName, number);
         this.log.warn("set " + Project.NODE_PARSER_property + " name=\"" + propName + " from " + (oldVal != null ? " from " + oldVal : "") + " to: " + number);
      } catch (Exception var7) {
         throw new ActionRunPreconditionException(" The <" + Project.NODE_PARSER_property + " name=\"" + tokens[1] + "\"> = " + tokens[2] + " is not a number.");
      }
   }
}
