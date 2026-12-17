package pdgf.common.util.xml;

import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.XMLReader;
import org.xml.sax.ext.Attributes2Impl;
import org.xml.sax.helpers.XMLFilterImpl;

public class LocationFilterSAXReader extends XMLFilterImpl {
   public static final String LOCATION_NAMESPACE = "line";
   private Locator locator = null;

   public LocationFilterSAXReader(XMLReader xmlReader) {
      super(xmlReader);
   }

   @Override
   public void setDocumentLocator(Locator locator) {
      super.setDocumentLocator(locator);
      this.locator = locator;
   }

   @Override
   public void startElement(String uri, String localName, String qName, Attributes attributes) throws SAXException {
      String location = "" + this.locator.getLineNumber();
      Attributes2Impl attrs = new Attributes2Impl(attributes);
      attrs.addAttribute("http://myNamespace", "location", "line", "CDATA", location);
      super.startElement(uri, localName, qName, attrs);
   }
}
