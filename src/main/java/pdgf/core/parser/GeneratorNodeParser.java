package pdgf.core.parser;

import java.util.LinkedList;
import java.util.List;
import org.w3c.dom.Node;
import pdgf.Controller;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Generator;
import pdgf.util.ElementFactory;
import pdgf.util.StaticHelper;

public abstract class GeneratorNodeParser<Parent extends Element> extends AbstractParser<Parent> {
   private LinkedList<Generator> generators;
   private Generator currentGenerator;

   public GeneratorNodeParser(int minRequiredExecutions, int maxRequiredExecutions, boolean used, Parent parent) throws ConfigurationException {
      super(
         minRequiredExecutions,
         maxRequiredExecutions,
         used,
         "gen",
         parent,
         "" + StaticHelper.d("Iq3yVwnht5ElFki+iuykixEEvrx0Do1MdAcHJvSV1ouUTOto/Fo=") + "",
         Generator.class
      );
   }

   @Override
   protected void parse(Node node) throws XmlException, ConfigurationException {
      if (this.generators == null) {
         this.generators = new LinkedList<>();
      }

      Generator generator = ElementFactory.instance().getElementInstance(node, Generator.class, this.getParserParent());
      this.currentGenerator = generator;
      this.generators.add(generator);
   }

   public Generator getLatestParsedGenerator() {
      return this.currentGenerator;
   }

   private Generator[] toArray() {
      return this.generators.size() < 1 ? null : this.generators.toArray(new Generator[1]);
   }

   @Override
   public String[] getAllowedValues() {
      List<Class> list = Controller.getInstance().getPlugins(this.getChildType());
      String[] values = new String[list.size()];
      int i = 0;

      for (Class<?> clazz : list) {
         values[i++] = clazz.getName();
      }

      return values;
   }

   @Override
   public void retrieveParsedValues() throws XmlException, ConfigurationException {
      this.retrieveGenerators(this.toArray());
   }

   public abstract void retrieveGenerators(Generator[] var1) throws XmlException;
}
