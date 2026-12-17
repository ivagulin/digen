package pdgf.output;

import org.w3c.dom.Node;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Output;

@Deprecated
public class OutputFactory {
   private static final OutputFactory of = new OutputFactory();
   private static final String superClass = Output.class.getName();

   private OutputFactory() {
   }

   public Output getOutput(Node node, Element p) throws XmlException, ConfigurationException {
      Output ro = null;

      try {
         ro = this.getOutput(XMLUtil.getXmlNodeNameAttr(node));
      } catch (ClassNotFoundException var5) {
         throw new XmlException(XMLUtil.getXmlNodePath(node) + var5.getMessage());
      }

      ro.setParent(p);
      ro.initStage1_parseConfig(node);
      return ro;
   }

   public Output getOutput(String className) throws ClassNotFoundException {
      if (className == null | className.isEmpty()) {
         throw new ClassNotFoundException(" OutputFactory can not load class because class name was empty");
      } else {
         ClassLoader classLoader = OutputFactory.class.getClassLoader();
         Class<?> aclass = null;

         try {
            aclass = classLoader.loadClass(className);
         } catch (ClassNotFoundException var10) {
            if (!className.contains(".")) {
               return this.getOutput(this.getClass().getPackage().getName() + '.' + className);
            }

            throw new ClassNotFoundException(" Output Class: " + className + " was not found.");
         }

         boolean isSubClass = false;

         for (Class superclass = aclass.getSuperclass(); superclass != null; superclass = superclass.getSuperclass()) {
            if (superclass.getName().equals(superClass)) {
               isSubClass = true;
               break;
            }
         }

         if (!isSubClass) {
            throw new ClassNotFoundException(" Output class " + aclass + "  must be a sub class of " + superClass);
         } else {
            try {
               return (Output)aclass.newInstance();
            } catch (InstantiationException var8) {
               throw new ClassNotFoundException(" Output class " + aclass + " could not be instantiated. " + var8.getMessage());
            } catch (IllegalAccessException var9) {
               throw new ClassNotFoundException(" Output class " + aclass + " caused an IllegalAccessException. " + var9.getMessage());
            }
         }
      }
   }

   public static OutputFactory instance2() {
      return of;
   }
}
