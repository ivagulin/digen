package pdgf.common.util.xml;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringWriter;
import java.util.Arrays;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.apache.xerces.dom.AttrNSImpl;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public class XMLUtil {
   public static long transFacTime = 0L;
   public static long dbImportime = 0L;
   public static long parseTime = 0L;
   public static final String XML_TEXT_NODE = "#text";
   public static final String XML_COMMENT_NODE = "#comment";
   public static final String XML_DEFAULT = "default";
   public static final boolean XML_FILE_PARSING_IGNORE_DTD = true;

   public static String getXmlNodeNameAttr(Node node) throws XmlException {
      return getXmlNodeAttributeValue(node, "name");
   }

   public static String getXmlNodeAttributeValue(Node node, String attribute) throws XmlException {
      Node attr = node.getAttributes().getNamedItem(attribute);
      if (attr == null) {
         throw new XmlException(getXmlNodePath(node) + " this node is missing the required \"" + attribute + "\" attribute.");
      } else {
         return attr.getNodeValue();
      }
   }

   public static Node getXmlNodeAttribute(Node node, String attribute) throws XmlException {
      Node attributeNode = node.getAttributes().getNamedItem(attribute);
      if (attributeNode == null) {
         throw new XmlException(getXmlNodePath(node) + " this node is missing the required \"" + attribute + "\" attribute.");
      } else {
         return attributeNode;
      }
   }

   public static void getXmlNodePath(Node currentNode, boolean simple, StringBuilder sb) {
      getXmlNodePath(currentNode, sb, simple, 0);
   }

   public static String getXmlNodePath(Node currentNode, boolean simple) {
      StringBuilder buf = new StringBuilder();
      getXmlNodePath(currentNode, buf, simple, 0);
      return buf.toString();
   }

   public static String getXmlNodePath(Node currentNode) {
      return getXmlNodePath(currentNode, false);
   }

   public static int getXmlNodePath(Node currentNode, StringBuilder buf) {
      return getXmlNodePath(currentNode, buf, false, 0);
   }

   private static int getXmlNodePath(Node currentNode, StringBuilder buf, boolean simple, int pos) {
      if (currentNode == null) {
         return pos;
      } else {
         Node parent = null;
         if (currentNode.getNodeType() == 2) {
            if (currentNode instanceof AttrNSImpl) {
               parent = ((AttrNSImpl)currentNode).getOwnerElement();
            }
         } else {
            parent = currentNode.getParentNode();
         }

         int deepth = getXmlNodePath(parent, buf, simple, pos + 1);
         int line = getXMLNodeLocation(currentNode);
         if (!simple && line > -1) {
            buf.append("\n");
            buf.append(line);
            buf.append(":");
         }

         if (currentNode.getNodeType() == 2) {
            buf.append(" at attribute: '").append(currentNode.getNodeName()).append("'. ");
         } else if (!currentNode.getNodeName().equals("#document")) {
            char[] tabs = new char[deepth - pos];
            Arrays.fill(tabs, ' ');
            buf.append(tabs);
            buf.append('<');
            buf.append(currentNode.getNodeName());
            if (currentNode.hasAttributes()) {
               NamedNodeMap attrs = currentNode.getAttributes();

               for (int i = 0; i < attrs.getLength(); i++) {
                  Node attr = attrs.item(i);
                  buf.append(' ');
                  buf.append(attr.getNodeName());
                  buf.append("=\"");
                  buf.append(attr.getNodeValue());
                  buf.append("\"");
               }
            }

            buf.append('>');
         }

         return deepth;
      }
   }

   public static void getXmlNodeTreeAsStream(Node node, PrintStream out) {
      int type = node.getNodeType();
      switch (type) {
         case 1:
            out.print("<");
            out.print(node.getNodeName());
            NamedNodeMap attrs = node.getAttributes();

            for (int i = 0; i < attrs.getLength(); i++) {
               Node attr = attrs.item(i);
               out.print(" " + attr.getNodeName() + "=\"" + attr.getNodeValue() + "\"");
            }

            out.print(">");
            NodeList children = node.getChildNodes();
            if (children != null) {
               int len = children.getLength();

               for (int i = 0; i < len; i++) {
                  getXmlNodeTreeAsStream(children.item(i), out);
               }
            }
            break;
         case 2:
         case 6:
         default:
            System.out.println("NODE UNKNOWN: " + node);
            break;
         case 3:
            out.print(node.getNodeValue());
            break;
         case 4:
            out.print("<![CDATA[");
            out.print(node.getNodeValue());
            out.print("]]>");
            break;
         case 5:
            out.print("&");
            out.print(node.getNodeName());
            out.print(";");
            break;
         case 7:
            out.print("<?");
            out.print(node.getNodeName());
            String data = node.getNodeValue();
            out.print(" ");
            out.print(data);
            out.print("?>");
            break;
         case 8:
            out.print("<!--");
            out.print(" ");
            out.print(node.getNodeValue());
            out.print("-->");
            break;
         case 9:
            getXmlNodeTreeAsStream(((Document)node).getDocumentElement(), out);
      }

      if (type == 1) {
         out.print("</");
         out.print(node.getNodeName());
         out.print('>');
      }
   }

   public static Node getXMLNodeFromByteArray(byte[] data) throws SAXException, IOException {
      PositionalDOMReader domParser = new PositionalDOMReader(true);
      Document doc = null;

      try {
         doc = domParser.parse(new ByteArrayInputStream(data));
      } catch (IOException var4) {
         var4.printStackTrace();
      }

      return doc;
   }

   public static String getXmlNodeTreeCommentAsString(Node node) {
      StringWriter sw = new StringWriter();
      StreamResult result = new StreamResult(sw);
      DOMSource source = new DOMSource(node);

      try {
         XMLUtil.TransFacInstance.TRANSFORMER.transform(source, result);
      } catch (TransformerConfigurationException var5) {
         var5.printStackTrace();
      } catch (TransformerException var6) {
         var6.printStackTrace();
      }

      return sw.toString();
   }

   public static String getXmlNodeTreeCommentAsString(Node node, String parrentTagName) {
      String text = getXmlNodeTreeCommentAsString(node);
      int start = 0;
      if (text.startsWith('<' + parrentTagName)) {
         start = text.indexOf(62) + 1;
      }

      String endTag = "</" + parrentTagName + ">";
      int end = text.lastIndexOf(endTag, text.length());
      if (end <= start) {
         end = text.length();
      }

      text = text.substring(start, end);
      int idx = text.indexOf("<!--");
      if (idx > -1) {
         start = idx + 4;
         end = text.lastIndexOf("-->", text.length());
         text = text.substring(start, end);
      }

      return text.replaceAll("[\r]\n", "\\\\n");
   }

   public static int getXMLNodeLocation(Node node) {
      Object userObj = node.getUserData("startLine");
      if (userObj != null) {
         if (userObj instanceof Integer) {
            return (Integer)userObj;
         } else {
            int value = -1;

            try {
               value = Integer.parseInt(userObj.toString());
            } catch (NumberFormatException var4) {
            }

            return value;
         }
      } else {
         return -1;
      }
   }

   public static Node getXMLNodeClone(Node sourceNode, byte[] rawConfigFile) throws TransformerException, ParserConfigurationException {
      long time = System.currentTimeMillis();
      Node clone = null;

      try {
         clone = getXMLNodeFromByteArray(rawConfigFile);
      } catch (SAXException var6) {
         var6.printStackTrace();
      } catch (IOException var7) {
         var7.printStackTrace();
      }

      parseTime = parseTime + (System.currentTimeMillis() - time);
      return clone;
   }

   private static class TransFacInstance {
      static TransformerFactory transfac;
      static Transformer TRANSFORMER;

      static {
         try {
            transfac = TransformerFactory.newInstance("com.sun.org.apache.xalan.internal.xsltc.trax.TransformerFactoryImpl", null);
            TRANSFORMER = transfac.newTransformer();
            TRANSFORMER.setOutputProperty("omit-xml-declaration", "yes");
            TRANSFORMER.setOutputProperty("indent", "no");
         } catch (TransformerConfigurationException var1) {
            TRANSFORMER = null;
            var1.printStackTrace();
         }
      }
   }
}
