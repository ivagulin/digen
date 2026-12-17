package pdgf.core.parser;

import java.util.HashMap;
import org.apache.log4j.Logger;
import org.w3c.dom.Node;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.output.DummyOutput;
import pdgf.plugin.Output;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;

public class OutputNodeParser<Parent extends Element> extends AbstractParser<Parent> {
   private static final Logger log = Logger.getLogger(OutputNodeParser.class);
   private static final HashMap<Node, Output> outputCache = new HashMap<>();
   private Output lastParsedOutput = null;

   public OutputNodeParser(boolean required, boolean used, String name, String desc, Parent parent) throws ConfigurationException {
      super(required, used, name, parent, desc, Output.class);
   }

   @Override
   public void parse(Node node) throws XmlException, ConfigurationException {
      if (!this.getParserParent().getProject().isClone() && (this.lastParsedOutput = outputCache.get(node)) == null) {
         this.lastParsedOutput = getNewOutput(node, this.getParserParent());
         outputCache.put(node, this.lastParsedOutput);
      }
   }

   public Output getOutput() {
      if (!this.lastParsedOutput.isActive()) {
         return null;
      } else {
         if (Constants.BENCHMARK_OUTPUT_DUMMY) {
            try {
               return new DummyOutput();
            } catch (ConfigurationException var2) {
               log.fatal("" + StaticHelper.d("ENW4/vX3JdVd1mxcGs51yxAC1EIzkp/3YEIy") + "", var2);
            }
         }

         return this.lastParsedOutput;
      }
   }

   public static Output getNewOutput(Node node, Element parent) throws XmlException, ConfigurationException {
      return ElementFactory.instance().getElementInstance(node, Output.class, parent, Element.CONFIG_FILE_GENERATION);
   }

   public void setOutput(Object object) {
      this.lastParsedOutput = null;
   }
}
