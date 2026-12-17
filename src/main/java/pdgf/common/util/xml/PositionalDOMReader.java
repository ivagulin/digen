package pdgf.common.util.xml;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.security.CodeSource;
import java.security.ProtectionDomain;
import java.util.LinkedList;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.apache.log4j.Logger;
import org.apache.xerces.parsers.DOMParser;
import org.apache.xerces.xni.Augmentations;
import org.apache.xerces.xni.NamespaceContext;
import org.apache.xerces.xni.QName;
import org.apache.xerces.xni.XMLAttributes;
import org.apache.xerces.xni.XMLLocator;
import org.apache.xerces.xni.XNIException;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.xml.sax.EntityResolver;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;

public class PositionalDOMReader {
   private static final Logger log = Logger.getLogger(PositionalDOMReader.class);
   public static final String NODE_START_LINE = "startLine";
   public static final String NODE_END_LINE = "endLine";
   private static final String FEATURE_NODE_EXPANSION = "http://apache.org/xml/features/dom/defer-node-expansion";
   String NAMESPACEAWARE_FEATURE = "http://xml.org/sax/features/namespaces";
   String XINCLUDE_FEATURE = "http://apache.org/xml/features/xinclude";
   String XINCLUDE_FIXUP_BASE_URIS_FEATURE = "http://apache.org/xml/features/xinclude/fixup-base-uris";
   boolean NAMESPACEAWARE_FEATURE_ENABLED = true;
   boolean XINCLUDE_FEATURE_ENABLED = true;
   boolean XINCLUDE_FIXUP_BASE_URIS_ENABLED = false;
   private final DocumentBuilder mBuilder;
   private boolean mHasLineNumbersSupport;
   private boolean ignoreDTD;

   public PositionalDOMReader(boolean ignoreDTD) {
      this.ignoreDTD = ignoreDTD;

      try {
         Class.forName("com.sun.org.apache.xerces.internal.parsers.DOMParser");
         this.mHasLineNumbersSupport = true;
      } catch (ClassNotFoundException var5) {
      }

      if (!this.mHasLineNumbersSupport) {
         DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
         log.info(getXercesDetails());

         try {
            factory.setXIncludeAware(true);
            factory.setNamespaceAware(true);
            factory.setFeature(this.NAMESPACEAWARE_FEATURE, this.NAMESPACEAWARE_FEATURE_ENABLED);
            factory.setFeature(this.XINCLUDE_FEATURE, this.XINCLUDE_FEATURE_ENABLED);
            factory.setFeature(this.XINCLUDE_FIXUP_BASE_URIS_FEATURE, this.XINCLUDE_FIXUP_BASE_URIS_ENABLED);
            factory.setFeature("http://apache.org/xml/features/dom/defer-node-expansion", false);
            if (ignoreDTD) {
               factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
               factory.setFeature("http://xml.org/sax/features/validation", false);
               factory.setFeature("http://apache.org/xml/features/validation/schema", false);
            }

            factory.setFeature("http://apache.org/xml/features/xinclude", true);
            factory.setFeature("http://apache.org/xml/features/xinclude/fixup-base-uris", false);
            this.mBuilder = factory.newDocumentBuilder();
            if (ignoreDTD) {
               this.mBuilder.setEntityResolver(new EntityResolver() {
                  @Override
                  public InputSource resolveEntity(String publicId, String systemId) {
                     return new InputSource(new ByteArrayInputStream(new byte[0]));
                  }
               });
            }
         } catch (ParserConfigurationException var4) {
            throw new IllegalStateException("Could not initialize the XML parser");
         }
      } else {
         this.mBuilder = null;
      }
   }

   public static String getXercesDetails() {
      try {
         Class c = Class.forName("org.apache.xerces.impl.Version");
         Method m = c.getDeclaredMethod("getVersion");
         Object obj;
         if (Modifier.isStatic(m.getModifiers())) {
            obj = null;
         } else {
            obj = c.newInstance();
         }

         ProtectionDomain pDomain = c.getProtectionDomain();
         CodeSource cSource = pDomain.getCodeSource();
         String loc = "?";
         if (cSource != null) {
            loc = cSource.getLocation().toString();
         } else {
            loc = "(system classloader? sun.boot.class.path = " + System.getProperty("sun.boot.class.path") + ")";
         }

         return (String)m.invoke(obj) + " from " + loc;
      } catch (Exception var6) {
         return "unkown (" + var6.getMessage() + ")";
      }
   }

   public boolean isHasLineNumbersSupport() {
      return this.mHasLineNumbersSupport;
   }

   public Document parse(InputStream inputStream) throws SAXException, IOException {
      if (!this.mHasLineNumbersSupport) {
         return this.mBuilder.parse(inputStream);
      } else {
         DOMParser parser = this.getParser();
         parser.parse(new InputSource(inputStream));
         return parser.getDocument();
      }
   }

   protected DOMParser getParser() throws SAXNotRecognizedException, SAXNotSupportedException {
      DOMParser parser = new PositionalDOMReader.LineNumberDOMParser();
      parser.setFeature(this.NAMESPACEAWARE_FEATURE, this.NAMESPACEAWARE_FEATURE_ENABLED);
      parser.setFeature(this.XINCLUDE_FEATURE, this.XINCLUDE_FEATURE_ENABLED);
      parser.setFeature(this.XINCLUDE_FIXUP_BASE_URIS_FEATURE, this.XINCLUDE_FIXUP_BASE_URIS_ENABLED);
      if (this.ignoreDTD) {
         parser.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
         parser.setFeature("http://xml.org/sax/features/validation", false);
      }

      return parser;
   }

   public Document parse(String content) throws SAXException, IOException {
      if (!this.mHasLineNumbersSupport) {
         return this.mBuilder.parse(content);
      } else {
         DOMParser parser = this.getParser();
         parser.parse(content);
         return parser.getDocument();
      }
   }

   public Document parse(File file) throws SAXException, IOException {
      return this.parse(new FileInputStream(file));
   }

   private static class LineNumberDOMParser extends DOMParser {
      private static final String FEATURE_NODE_EXPANSION = "http://apache.org/xml/features/dom/defer-node-expansion";
      private static final String CURRENT_NODE = "http://apache.org/xml/properties/dom/current-element-node";
      private XMLLocator mLocator;
      private LinkedList<Node> mStack = new LinkedList<>();

      private LineNumberDOMParser() {
         try {
            this.setFeature("http://apache.org/xml/features/dom/defer-node-expansion", false);
         } catch (SAXNotRecognizedException var2) {
            var2.printStackTrace();
         } catch (SAXNotSupportedException var3) {
            var3.printStackTrace();
         }
      }

      public void startDocument(XMLLocator xmlLocator, String s, NamespaceContext namespaceContext, Augmentations augmentations) throws XNIException {
         super.startDocument(xmlLocator, s, namespaceContext, augmentations);
         this.mLocator = xmlLocator;
         this.mStack.add(this.setNodeLineNumber("startLine"));
      }

      private Node setNodeLineNumber(String tag) {
         Node node = null;

         try {
            node = (Node)this.getProperty("http://apache.org/xml/properties/dom/current-element-node");
         } catch (SAXNotRecognizedException var4) {
            var4.printStackTrace();
         } catch (SAXNotSupportedException var5) {
            var5.printStackTrace();
         }

         if (node != null) {
            node.setUserData(tag, this.mLocator.getLineNumber(), null);
         }

         return node;
      }

      public void startElement(QName qName, XMLAttributes xmlAttributes, Augmentations augmentations) throws XNIException {
         super.startElement(qName, xmlAttributes, augmentations);
         this.mStack.add(this.setNodeLineNumber("startLine"));
      }

      public void endElement(QName qName, Augmentations augmentations) throws XNIException {
         super.endElement(qName, augmentations);
         Node node = this.mStack.removeLast();
         if (node != null) {
            node.setUserData("endLine", this.mLocator.getLineNumber(), null);
         }
      }
   }
}
