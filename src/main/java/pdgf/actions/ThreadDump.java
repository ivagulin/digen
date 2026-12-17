package pdgf.actions;

import java.io.FileNotFoundException;
import java.io.IOException;
import javax.xml.parsers.ParserConfigurationException;
import org.xml.sax.SAXException;
import pdgf.common.jmx.PDGFDebugger;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;

public class ThreadDump extends Action {
   public ThreadDump() {
      super("dump", "d", "", "creates a thread dump", 0, 0);
   }

   @Override
   public void execute(String[] tokens) throws XmlException, ConfigurationException, ActionRunPreconditionException, FileNotFoundException, ParserConfigurationException, SAXException, IOException, ClassNotFoundException, InvalidElementException, ActionRunPreconditionException, InstantiationException, IllegalAccessException {
      this.log.warn(PDGFDebugger.getThreadDump());
      this.log.warn("Saved a full debug dump to logfile. Enable verbosity mode with command 'v' to see the full dump in the console.");
      this.log.debug(PDGFDebugger.fullDump());
   }
}
