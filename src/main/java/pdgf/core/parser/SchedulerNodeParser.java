package pdgf.core.parser;

import java.util.HashMap;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Project;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Scheduler;
import pdgf.util.ElementFactory;

public class SchedulerNodeParser extends AbstractParser<Project> {
   private static final HashMap<Node, Scheduler> cache = new HashMap<>();
   private Scheduler tmpSched;
   private Node tmpNode;

   public SchedulerNodeParser(boolean required, boolean used, String name, String desc, Project parent) throws ConfigurationException {
      super(required, used, name, parent, desc, Scheduler.class);
   }

   @Override
   public void parse(Node node) throws XmlException, ConfigurationException {
      if ((this.tmpSched = cache.get(node)) == null) {
         this.tmpSched = getNewScheduler(node);
         this.tmpNode = node;
         cache.put(node, this.tmpSched);
      }
   }

   public static Scheduler getNewScheduler(Node node) throws XmlException, ConfigurationException {
      return ElementFactory.instance().getElementInstance(node, Scheduler.class, null, Element.CONFIG_FILE_GENERATION);
   }

   public Scheduler getScheduler() {
      return this.tmpSched;
   }

   public void setScheduler(Scheduler s) {
      this.tmpSched = null;
   }
}
