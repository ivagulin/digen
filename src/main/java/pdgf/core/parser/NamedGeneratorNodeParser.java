package pdgf.core.parser;

import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Generator;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;

public abstract class NamedGeneratorNodeParser<Parent extends Generator> extends AbstractParser<Parent> {
   private Generator parsedGen;

   public NamedGeneratorNodeParser(boolean required, boolean used, String xmlTagName, String description, Parent parent) throws ConfigurationException {
      super(required, used, xmlTagName, parent, description, Generator.class);
   }

   @Override
   public void retrieveParsedValues() throws XmlException, ConfigurationException {
      this.retrieveParsedValue(this.parsedGen);
   }

   public abstract void retrieveParsedValue(Generator var1);

   @Override
   protected void parse(Node node) throws XmlException, ConfigurationException {
      NodeList childNodes = node.getChildNodes();
      Node child = null;
      String childName = "" + StaticHelper.d("X+/sjopqmSc=") + "";

      for (int i = 0; i < childNodes.getLength(); i++) {
         child = childNodes.item(i);
         childName = child.getNodeName();
         if (childName.startsWith("gen")) {
            this.parsedGen = ElementFactory.instance().getElementInstance(child, Generator.class, this.getParserParent());
            return;
         }
      }

      this.error("" + StaticHelper.d("v8Gj3YikycjxfE5v") + "" + "gen" + "" + StaticHelper.d("p/ZHVNK9/nFf4+Kiwq/YihtyskoLyONrWuHtXskSFRBYuv/uLw==") + "");
   }
}
