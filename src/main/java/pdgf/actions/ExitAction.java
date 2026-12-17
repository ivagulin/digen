package pdgf.actions;

import java.io.FileNotFoundException;
import java.io.IOException;
import javax.xml.parsers.ParserConfigurationException;
import org.xml.sax.SAXException;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;

public class ExitAction extends Action {
   public ExitAction() {
      super("exit", "q", "", "quits the shell, stops all workers and exits programm", 0, 0, 1);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ConfigurationException, ActionRunPreconditionException, FileNotFoundException, ParserConfigurationException, SAXException, IOException, ClassNotFoundException, InvalidElementException, InstantiationException, IllegalAccessException {
      Controller c = Controller.getInstance();
      if (c != null) {
         c.doQuitCMD(false);
      }
   }
}
