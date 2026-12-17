package pdgf.common.util.xml;

import java.io.IOException;
import java.io.InputStream;
import java.util.Stack;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

public class PositionalSAXReader {
   static final String LINE_NUMBER_KEY_NAME = "lineNumber";

   public static Document readXML(InputStream is) throws IOException, SAXException {
      final Document doc;
      SAXParser parser;
      try {
         SAXParserFactory factory = SAXParserFactory.newInstance();
         parser = factory.newSAXParser();
         DocumentBuilderFactory docBuilderFactory = DocumentBuilderFactory.newInstance();
         DocumentBuilder docBuilder = docBuilderFactory.newDocumentBuilder();
         doc = docBuilder.newDocument();
      } catch (ParserConfigurationException var6) {
         throw new RuntimeException("Can't create SAX parser / DOM builder.", var6);
      }

      final Stack<Element> elementStack = new Stack<>();
      final StringBuilder textBuffer = new StringBuilder();
      DefaultHandler handler = new DefaultHandler() {
         private Locator locator;

         @Override
         public void setDocumentLocator(Locator locator) {
            this.locator = locator;
         }

         @Override
         public void startElement(String uri, String localName, String qName, Attributes attributes) throws SAXException {
            this.addTextIfNeeded();
            Element el = doc.createElement(qName);

            for (int i = 0; i < attributes.getLength(); i++) {
               el.setAttribute(attributes.getQName(i), attributes.getValue(i));
            }

            el.setUserData("lineNumber", String.valueOf(this.locator.getLineNumber()), null);
            elementStack.push(el);
         }

         @Override
         public void endElement(String uri, String localName, String qName) {
            this.addTextIfNeeded();
            Element closedEl = elementStack.pop();
            if (elementStack.isEmpty()) {
               doc.appendChild(closedEl);
            } else {
               Element parentEl = elementStack.peek();
               parentEl.appendChild(closedEl);
            }
         }

         @Override
         public void characters(char[] ch, int start, int length) throws SAXException {
            textBuffer.append(ch, start, length);
         }

         private void addTextIfNeeded() {
            if (textBuffer.length() > 0) {
               Element el = elementStack.peek();
               Node textNode = doc.createTextNode(textBuffer.toString());
               el.appendChild(textNode);
               textBuffer.delete(0, textBuffer.length());
            }
         }
      };
      parser.parse(is, handler);
      return doc;
   }
}
