package pdgf.util;

import java.util.ArrayList;
import java.util.HashMap;
import org.w3c.dom.Node;
import pdgf.actions.ListPluginsAction;
import pdgf.common.io.resources.ResourceManager;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.Distribution;
import pdgf.plugin.Generator;
import pdgf.plugin.Output;
import pdgf.plugin.Scheduler;
import pdgf.util.random.PackageLocator;
import pdgf.util.text.suggest.MySpellChecker;

public class ElementFactory {
   private static final ElementFactory ef = new ElementFactory();
   private static final ResourceManager classLoader = ResourceManager.instance();
   private static final HashMap<String, Class<?>> knownClasses = new HashMap<>();
   private static final HashMap<Class, String> superClassDefaultPackages = new HashMap<>();
   private static final ArrayList<Class> supportedSuperClasses = new ArrayList<>();

   private ElementFactory() {
   }

   public static ElementFactory instance() {
      return ef;
   }

   public <T> T getElementInstance(Node node, Class<T> superClass, Element parentElement) throws XmlException, ConfigurationException {
      return this.getElementInstance(StaticHelper.getPluginClassName(node), node, superClass, parentElement);
   }

   public <T> T getElementInstance(String clazzName, Node node, Class<T> superClass, Element parentElement) throws XmlException, ConfigurationException {
      return this.getElementInstance(
         clazzName, node, superClass, parentElement, parentElement != null ? parentElement.getDefaultConfigFile() : Element.CONFIG_FILE_DEFAULT
      );
   }

   public <T> T getElementInstance(String clazzName, Node node, Class<T> superClass, Element parentElement, String configFileID) throws XmlException, ConfigurationException {
      if (StaticHelper.isSubClassOf(superClass, Element.class)) {
         Element element = null;

         try {
            element = (Element)this.getElementInstance(clazzName, superClass);
         } catch (ClassNotFoundException var9) {
            throw new XmlException(XMLUtil.getXmlNodePath(node) + var9.getMessage());
         }

         if (parentElement != null) {
            try {
               parentElement.addChild(element);
            } catch (InvalidElementException var8) {
               throw new ConfigurationException(XMLUtil.getXmlNodePath(node) + " " + var8.getMessage());
            }
         }

         element.initStage1_parseConfig(node, element.getNodeTagName(), configFileID);
         return (T)element;
      } else {
         throw new ConfigurationException(
            XMLUtil.getXmlNodePath(node)
               + "Wrong use of ElementFactory.getElementInstance(Node,Class,Element,String). Provided superclass '"
               + superClass
               + "' is not instance of "
               + Element.class
               + ". Only "
               + Element.class.getSimpleName()
               + " classes can automatically parse xml node objects."
         );
      }
   }

   public <T> T getElementInstance(Node node, Class<T> superClass, Element parentElement, String configFileID) throws XmlException, ConfigurationException {
      return this.getElementInstance(StaticHelper.getPluginClassName(node), node, superClass, parentElement, configFileID);
   }

   public Object getElementInstance(String className) throws ClassNotFoundException {
      return this.getElementInstance(className, null);
   }

   public <T> T getElementInstance(String className, Class<T> superclass) throws ClassNotFoundException {
      Class<T> aclass = this.getElementClass(className, superclass);
      return this.getElementInstanceUncheckd(aclass);
   }

   public <T> T getElementInstance(Class<?> aclass, Class<T> superclass) throws ClassNotFoundException {
      this.checkSuperClass(aclass, superclass);
      return this.getElementInstanceUncheckd((Class<T>)aclass);
   }

   public <T> Class<T> getElementClass(String className, Class<T> superclass) throws ClassNotFoundException {
      if (className == null | className.isEmpty()) {
         throw new ClassNotFoundException(" ElementFactory can not load class because class name was empty");
      } else {
         if (superclass == null) {
            superclass = (Class<T>)Element.class;
         }

         String superClassPackage = null;
         Class<?> clazz = knownClasses.get(className);
         if (clazz == null && !className.contains(".")) {
            superClassPackage = superClassDefaultPackages.get(superclass);
            if (superClassPackage != null) {
               clazz = knownClasses.get(superClassPackage + className);
            }
         }

         if (clazz == null) {
            try {
               clazz = classLoader.loadClass(className);
            } catch (ClassNotFoundException var10) {
            } catch (NoClassDefFoundError var11) {
            }

            if (clazz == null
               && !className.contains(".")
               && (superClassPackage = superClassDefaultPackages.get(superclass)) != null
               && !superClassPackage.isEmpty()) {
               try {
                  clazz = classLoader.loadClass(superClassPackage + className);
               } catch (ClassNotFoundException var8) {
               } catch (NoClassDefFoundError var9) {
               }
            }
         }

         if (clazz != null) {
            knownClasses.put(className, clazz);
            this.checkSuperClass(clazz, superclass);
            return (Class<T>)clazz;
         } else {
            StringBuilder message = new StringBuilder();
            message.append("\nClass: '");
            message.append(className);
            message.append("' was not found. ");
            String[] suggestions = MySpellChecker.suggest(className, 3, ListPluginsAction.getPlugins());
            if (suggestions != null && suggestions.length > 0) {
               message.append("\n Suggestions: ");

               for (int i = 0; i < suggestions.length; i++) {
                  message.append("\n\t").append(suggestions[i]);
               }
            }

            message.append("\n\nFor a full list of all available superclasses enter the command:\n");
            message.append(new ListPluginsAction().getCommandName());
            throw new ClassNotFoundException(message.toString());
         }
      }
   }

   private void checkSuperClass(Class aclass, Class superclass) throws ClassNotFoundException {
      if (superclass != null) {
         if (!StaticHelper.isSubClassOf(aclass, superclass)) {
            StringBuilder sb = new StringBuilder();
            sb.append(aclass);
            sb.append("  must be a sub class of: " + superclass);
         }
      } else {
         boolean isSubClass = false;

         for (int i = 0; i < supportedSuperClasses.size() && !isSubClass; i++) {
            isSubClass = StaticHelper.isSubClassOf(aclass, supportedSuperClasses.get(i));
         }

         if (!isSubClass) {
            StringBuilder sb = new StringBuilder();
            sb.append(aclass);
            sb.append("  must be a sub class of one of the following super classes: ");

            for (int i = 0; i < supportedSuperClasses.size(); i++) {
               sb.append(supportedSuperClasses.get(i));
               if (i != supportedSuperClasses.size() - 1) {
                  sb.append(" or ");
               }
            }

            throw new ClassNotFoundException(sb.toString());
         }
      }
   }

   private <T> T getElementInstanceUncheckd(Class<T> aclass) throws ClassNotFoundException {
      try {
         return aclass.newInstance();
      } catch (InstantiationException var3) {
         throw new ClassNotFoundException(" Class " + aclass + " could not be instantiated. " + var3.getMessage());
      } catch (IllegalAccessException var4) {
         throw new ClassNotFoundException(" Class " + aclass + " caused an IllegalAccessException. " + var4.getMessage());
      }
   }

   public static Class[] getSupportedsuperclasses() {
      return supportedSuperClasses.toArray(new Class[1]);
   }

   static {
      superClassDefaultPackages.put(AbstractPDGFRandom.class, PackageLocator.class.getPackage().getName() + '.');
      superClassDefaultPackages.put(Generator.class, pdgf.generator.PackageLocator.class.getPackage().getName() + '.');
      superClassDefaultPackages.put(Distribution.class, pdgf.distribution.PackageLocator.class.getPackage().getName() + '.');
      superClassDefaultPackages.put(Output.class, pdgf.output.PackageLocator.class.getPackage().getName() + '.');
      superClassDefaultPackages.put(Scheduler.class, pdgf.core.dataGenerator.scheduler.PackageLocator.class.getPackage().getName() + '.');
      superClassDefaultPackages.put(Element.class, pdgf.core.dbSchema.PackageLocator.class.getPackage().getName() + '.');
      supportedSuperClasses.add(Element.class);
      supportedSuperClasses.add(AbstractPDGFRandom.class);
   }
}
