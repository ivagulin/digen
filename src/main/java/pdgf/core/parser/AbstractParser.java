package pdgf.core.parser;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.apache.log4j.Logger;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import pdgf.actions.PluginDetailAction;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.util.StaticHelper;
import pdgf.util.text.suggest.MySpellChecker;

public abstract class AbstractParser<Parent extends Element> implements Serializable {
   private static final boolean CHECK_DESCRIPTION = false;
   private static final Logger log = Logger.getLogger(AbstractParser.class);
   private static final boolean DEBUG = false;
   private String nodeName;
   private Parent parent = (Parent)null;
   private int executionCount = 0;
   private int minExecutions = 0;
   private int maxExecutions = 0;
   private boolean isUsed;
   private String description = "" + StaticHelper.d("3rp1xPX7dIY=") + "";
   private boolean isAttrParser = false;
   private Class<? extends Element> childType = null;
   private Node node;
   private boolean ignoreUnknownXMLNodes = false;
   private boolean ignoreUnkownXMLAttributes = false;
   private Map<String, AbstractParser> subNodeParsers;
   private Map<String, AbstractParser> subAttributeParsers;
   private static HashMap<String, String> toShortMessages = new HashMap<>();

   public AbstractParser(
      int minExecutions, int maxExecutions, boolean used, String nodeName, Parent parent, String description, Class<? extends Element> childType
   ) throws ConfigurationException {
      this.isUsed = used;
      this.parent = parent;
      this.nodeName = nodeName;
      this.description = description;
      this.setRequiredExecutions(minExecutions, maxExecutions);
      if (minExecutions > 0 && !used) {
         throw new ConfigurationException(
            this.getParserNodeInfo()
               + ""
               + StaticHelper.d("ylPpl1udslv0Cd7urm2fqg9zfHDXYNxw9KtSiOXcrrItss/6+SQafXuABZfV67xFDc0OSvMTJmi+BOYnPAPywm7//NKi8db8SnXJMxfUe5bnhjVeBXCN")
               + ""
         );
      } else if (nodeName != null && !nodeName.isEmpty()) {
         this.childType = childType;
         this.configParsers();
      } else {
         throw new ConfigurationException(
            ""
               + StaticHelper.d("56aCDUHxAtsUiwtjoS1dTETZZAZ1ZazFZyC/lFUyKH89ow==")
               + ""
               + this.getClass().getName()
               + ""
               + StaticHelper.d("0kMxKm4EZwwgxA==")
               + ""
               + this.getParserNodeInfo()
               + ""
               + StaticHelper.d("xgWauMLPd2q3tZFACy81G2F9iCQxmDOscE8=")
               + ""
         );
      }
   }

   protected void configParsers() throws ConfigurationException {
   }

   public AbstractParser(boolean isRequired, boolean used, String nodeName, Parent parent, String description, Class<? extends Element> childType) throws ConfigurationException {
      this(isRequired ? 1 : 0, 1, used, nodeName, parent, description, childType);
   }

   public AbstractParser(boolean isRequired, boolean used, String nodeName, Parent parent, String description) throws ConfigurationException {
      this(isRequired, used, nodeName, parent, description, null);
   }

   protected abstract void parse(Node var1) throws XmlException, ConfigurationException;

   public void retrieveParsedValues() throws XmlException, ConfigurationException {
   }

   public void parseNode(Node node) throws XmlException, ConfigurationException {
      this.node = node;
      if (this.getChildType() == null) {
         parseAttributes(node, this.nodeName, this.subAttributeParsers, this.isIgnoreUnkownXMLAttributes());
         validateAndFinalize(node, this.subAttributeParsers, "" + StaticHelper.d("PFlX3IiuFy1tJ2euDJz7cq0=") + "");
         parseChildNodes(node, this.subNodeParsers, this.isIgnoreUnknownXMLNodes());
         validateAndFinalize(node, this.subNodeParsers, "" + StaticHelper.d("hkE8M/4C5H7ApIBnlQ==") + "");
      }

      this.parse(node);
      this.executionCount++;
   }

   public String getName() {
      return this.nodeName;
   }

   public boolean isExecuted() {
      return this.executionCount > 0;
   }

   public Node getLastNode() {
      return this.node;
   }

   public boolean isRequired() {
      return this.minExecutions > 0;
   }

   public AbstractParser<Parent> setRequired(boolean isRequired) {
      if (isRequired) {
         this.isUsed = true;
         this.minExecutions = Math.max(this.minExecutions, 1);
         this.maxExecutions = Math.max(this.maxExecutions, this.minExecutions);
      } else {
         this.minExecutions = 0;
      }

      return this;
   }

   public Parent getParserParent() {
      return this.parent;
   }

   public AbstractParser<Parent> setDescription(String description) {
      this.description = description;
      return this;
   }

   public String getDescription() {
      return this.description == null ? "" + StaticHelper.d("7rdgysjymy0=") + "" : this.description;
   }

   public AbstractParser<Parent> setUsed(boolean isUsed) {
      this.isUsed = isUsed;
      return this;
   }

   public String getParserNodeInfo() {
      String name = this.getName();
      if (name == null || name.isEmpty()) {
         name = "" + StaticHelper.d("cp1QUcxmlnaTnbDboks0hS2/xKM+an72g3ekMdJF") + "" + this.getClass().getName();
      }

      if (this.parent == null) {
         return name + "" + StaticHelper.d("uKvTbM8g9S0K") + "";
      } else {
         return this.isAttrParser
            ? this.parent.getNodeInfo() + "" + StaticHelper.d("u8fG5PyP3YGEMIZPxLkDglpBCls=") + "" + name + "" + StaticHelper.d("vsERiKSOBObd") + ""
            : this.parent.getNodeInfo() + "" + StaticHelper.d("3uIuzR8b9yfI") + "" + name + "" + StaticHelper.d("XPX2b776xb+5Yw==") + "";
      }
   }

   public void setIsAttrParser(boolean isAttrParser) {
      this.isAttrParser = isAttrParser;
   }

   public boolean isAttrParser() {
      return this.isAttrParser;
   }

   public boolean isUsed() {
      return this.isUsed;
   }

   public void setChildType(Class<? extends Element> childType) {
      this.childType = childType;
   }

   public Class<? extends Element> getChildType() {
      return this.childType;
   }

   public void error(String message) throws XmlException {
      if (this.node != null) {
         throw new XmlException(XMLUtil.getXmlNodePath(this.node) + "" + StaticHelper.d("15qHsfA0EdoT") + "" + message);
      } else {
         throw new XmlException(this.getParserNodeInfo() + "" + StaticHelper.d("s+u/cTw16rgz") + "" + message);
      }
   }

   public void error(Throwable message) throws XmlException {
      if (this.node != null) {
         throw new XmlException(XMLUtil.getXmlNodePath(this.node) + "" + StaticHelper.d("lTrkFkm+XSmJ") + "" + message.getMessage(), message);
      } else {
         throw new XmlException(this.getParserNodeInfo() + "" + StaticHelper.d("NgkVBiQvsgxO") + "" + message.getMessage(), message);
      }
   }

   public void error(Node node, String message) throws XmlException {
      String[] allowed = this.getAllowedValues();
      String errorMsg = message
         + ""
         + StaticHelper.d("lbP7A1U2j4aJS1wRixvzMylJlVsKQLwl1CS4RVc=")
         + ""
         + this.getDescription()
         + (
            allowed != null
               ? "" + StaticHelper.d("k4Pn80Ce5f6f8w1QfiVu4ezKBZcFWjF0DA==") + "" + Arrays.toString((Object[])allowed)
               : "" + StaticHelper.d("jQvcHSS1BZ4=") + ""
         );
      if (node != null) {
         errorMsg = XMLUtil.getXmlNodePath(node) + errorMsg;
      } else {
         errorMsg = this.getParserNodeInfo() + errorMsg;
      }

      throw new XmlException(errorMsg);
   }

   public void error(Node node, String message, Throwable t) throws XmlException {
      String finalMsg;
      if (message != null && !message.equals(t.getMessage())) {
         finalMsg = message + t.getMessage();
      } else {
         finalMsg = t.getMessage();
      }

      if (node != null) {
         throw new XmlException(XMLUtil.getXmlNodePath(node) + "" + StaticHelper.d("irB1CSfP+C/m") + "" + finalMsg, t);
      } else {
         throw new XmlException(this.getParserNodeInfo() + "" + StaticHelper.d("PTVwMCotwIdz") + "" + finalMsg, t);
      }
   }

   public void resetExectuionCount() {
      this.node = null;
      this.executionCount = 0;
   }

   public <T extends AbstractParser<Parent>> T setRequiredExecutions(int minRequiredExecutions, int maxRequiredExecutions) throws ConfigurationException {
      if (maxRequiredExecutions < minRequiredExecutions) {
         throw new ConfigurationException(
            this.getParserNodeInfo()
               + ""
               + StaticHelper.d("05B0Lh5xArd8nTwnzCZOhS7VLt1g2Xr69dzK9RqaxN8Bi9yW9Jpmm/mkpfCz0LyLw0Opam5+EC04Zw==")
               + ""
               + maxRequiredExecutions
               + ""
               + StaticHelper.d("Vvn7EA9iY2SKgal4GXw08mLxPG9Xa+qft6TpKbhw6giUzU5yFf6+o1+wn/Vdk+530AyHB5fPqV+cbFsbbg==")
               + ""
               + minRequiredExecutions
               + ""
               + StaticHelper.d("NXUo4As68Z3l")
               + ""
         );
      } else {
         this.minExecutions = minRequiredExecutions;
         this.maxExecutions = maxRequiredExecutions;
         return (T)this;
      }
   }

   public int getMinRequiredExecutions() {
      return this.minExecutions;
   }

   public int getMaxRequiredExecutions() {
      return this.maxExecutions;
   }

   public int getExectuionCount() {
      return this.executionCount;
   }

   public String[] getAllowedValues() {
      return null;
   }

   public boolean isIgnoreUnkownXMLAttributes() {
      return this.ignoreUnkownXMLAttributes;
   }

   public void setIgnoreUnkownXMLAttributes(boolean ignoreUnkownXMLAttributes) {
      this.ignoreUnkownXMLAttributes = ignoreUnkownXMLAttributes;
   }

   public boolean isIgnoreUnknownXMLNodes() {
      return this.ignoreUnknownXMLNodes;
   }

   public void setIgnoreUnknownXMLNodes(boolean ignoreUnknownXMLNodes) {
      this.ignoreUnknownXMLNodes = ignoreUnknownXMLNodes;
   }

   public AbstractParser addSubAttrParser(AbstractParser attrParser) {
      this.checkSubParsersPermission();
      if (this.subAttributeParsers == null) {
         this.subAttributeParsers = new HashMap<>();
      }

      attrParser.setIsAttrParser(true);
      this.subAttributeParsers.put(attrParser.getName(), attrParser);
      return attrParser;
   }

   public AbstractParser addSubNodeParser(AbstractParser nodeParser) {
      this.checkSubParsersPermission();
      if (this.subNodeParsers == null) {
         this.subNodeParsers = new HashMap<>();
      }

      nodeParser.setIsAttrParser(false);
      this.subNodeParsers.put(nodeParser.getName(), nodeParser);
      return nodeParser;
   }

   private void checkSubParsersPermission() throws IllegalAccessError {
      if (this.childType != null) {
         throw new IllegalAccessError(
            ""
               + StaticHelper.d(
                  "8NFrRTE675zZIh5S+m3h/yin+w6WWJvJhzVoGSOGfWzqMRM1Io6AYMph9Zl+jlC7WKxqZJCX1Q2Q338EApsdGElDRomGXq7g4oD/Av1iQDEevz7u31267Ev1Ei2JmmxPBtuduqxcaFUNh+QpsUpw7FaBfg+QtDz00JXzgGpG2JFYkUu492IDX/Zn/ReJU6HG0GbeReoKax9Vaxs60MGA7Bpla96yAbH0hU6eSro9"
               )
               + ""
         );
      }
   }

   public List<AbstractParser> getSubAttrParserList() {
      return (List<AbstractParser>)(this.subAttributeParsers == null ? Collections.emptyList() : new ArrayList<>(this.subAttributeParsers.values()));
   }

   public List<AbstractParser> getSubNodeParserList() {
      return (List<AbstractParser>)(this.subNodeParsers == null ? Collections.emptyList() : new ArrayList<>(this.subNodeParsers.values()));
   }

   public AbstractParser getSubAttrParser__(String name) {
      return this.subAttributeParsers == null ? null : this.subAttributeParsers.get(name);
   }

   public AbstractParser getSubNodeParser(String name) {
      return this.subNodeParsers == null ? null : this.subNodeParsers.get(name);
   }

   public static void validateAndFinalize(Node node, Map<String, AbstractParser> localNodeParsers, String type) throws XmlException, ConfigurationException {
      if (localNodeParsers != null) {
         StringBuilder missing = null;

         for (Entry<String, AbstractParser> entry : localNodeParsers.entrySet()) {
            AbstractParser parser = entry.getValue();
            if (parser.getExectuionCount() < parser.getMinRequiredExecutions()) {
               if (missing == null) {
                  missing = new StringBuilder();
                  missing.append(parser.getClass().getName());
                  missing.append(XMLUtil.getXmlNodePath(node));
                  missing.append("" + StaticHelper.d("KH8JplwQG1sI2jtrYGkyRjRYY2ZewPGgFMtcAxLmbzOUvnP8rXE5yWhoUEFO0cs=") + "")
                     .append(type)
                     .append("" + StaticHelper.d("UXWtZAlG4Sh9LCLV7OFYcA==") + "");
               }

               missing.append("" + StaticHelper.d("2Xo4L+TNFFPN") + "");
               missing.append(parser.getName());
               missing.append("" + StaticHelper.d("qulxzU9uyO6FCEWcOmLxotMbeKHA7UwkiaRH61H66w==") + "");
               missing.append(parser.getExectuionCount())
                  .append('/')
                  .append(parser.getMinRequiredExecutions())
                  .append('/')
                  .append(parser.getMaxRequiredExecutions())
                  .append("" + StaticHelper.d("dAujll5h3Ibv") + "");
            }

            if (parser.isExecuted()) {
               parser.retrieveParsedValues();
            }
         }

         if (missing != null) {
            throw new XmlException(missing.toString());
         }
      }
   }

   protected static void parseChildNodes(Node node, Map<String, AbstractParser> localNodeParsers, boolean ignoreUnknownXMLNodes) throws XmlException, ConfigurationException {
      if (node.hasChildNodes()) {
         NodeList childNodes = node.getChildNodes();

         for (int j = 0; j < childNodes.getLength(); j++) {
            Node aChild = childNodes.item(j);
            String aChildName = aChild.getNodeName();
            if (!aChildName.equals("#text") && !aChildName.equals("#comment")) {
               if (localNodeParsers == null && !ignoreUnknownXMLNodes) {
                  throwUnknownNodeError(localNodeParsers, aChild, aChildName);
               }

               AbstractParser np = localNodeParsers.get(aChildName);
               if (np == null) {
                  int idx = aChildName.indexOf("_".charAt(0));
                  if (idx > 0) {
                     String pluginName = aChildName.substring(idx + 1, aChildName.length());
                     aChildName = aChildName.substring(0, idx);
                     np = localNodeParsers.get(aChildName);
                     ((org.w3c.dom.Element)aChild).setAttribute(Element.ATTRIBUTE_PARSER_Name, pluginName);
                  }

                  if (np == null) {
                     if (ignoreUnknownXMLNodes) {
                        continue;
                     }

                     throwUnknownNodeError(localNodeParsers, aChild, aChildName);
                  }
               }

               if (!np.isUsed()) {
                  throwParserDisabledError(node, np);
               }

               np.parseNode(aChild);
            }
         }
      }
   }

   public static void findParsersForNode(
      Node node,
      String nodeTag,
      Map<String, AbstractParser> localAttrParsers,
      Map<String, AbstractParser> localNodeParsers,
      boolean ignoreUnknownXMLAttributes,
      boolean ignoreUnknownXMLNodes
   ) throws XmlException, ConfigurationException {
      parseAttributes(node, nodeTag, localAttrParsers, ignoreUnknownXMLAttributes);
      validateAndFinalize(node, localAttrParsers, "" + StaticHelper.d("BG/qZAi2K29XUeYm1159hF4=") + "");
      parseChildNodes(node, localNodeParsers, ignoreUnknownXMLNodes);
      validateAndFinalize(node, localNodeParsers, "" + StaticHelper.d("aL7rjIcsTrQCoBsn7A==") + "");
   }

   static void parseAttributes(Node parentNode, String nodeTag, Map<String, AbstractParser> localAttrParsers, boolean ignoreUnknownXMLAttributes) throws XmlException, ConfigurationException {
      NamedNodeMap nnm = parentNode.getAttributes();
      if (nnm != null) {
         int attrCount = nnm.getLength();

         for (int i = 0; i < attrCount; i++) {
            Node attr = nnm.item(i);
            String attrName = attr.getNodeName();
            if (!attrName.equals("#text") && !attrName.equals("#comment") && !attrName.equals("line")) {
               if (localAttrParsers == null && !ignoreUnknownXMLAttributes) {
                  throwUnknownAttributeError(parentNode, localAttrParsers, attr);
               }

               AbstractParser ap = localAttrParsers.get(attrName);
               if (ap == null) {
                  if (ignoreUnknownXMLAttributes) {
                     continue;
                  }

                  throwUnknownAttributeError(parentNode, localAttrParsers, attr);
               }

               if (!ap.isUsed()) {
                  throwAttrParserDisabledError(parentNode, nodeTag, attrName, ap);
               }

               ap.parseNode(attr);
            }
         }
      }
   }

   private static void throwParserDisabledError(Node node, AbstractParser theDisabledParser) throws XmlException {
      throw new XmlException(
         XMLUtil.getXmlNodePath(node)
            + ""
            + StaticHelper.d("uyOXR8dFQoOYjDJpO+SEp6QE9IuHQ6ImAVO+tqndI49+hcjWx29+ULo=")
            + ""
            + theDisabledParser.getName()
            + ""
            + StaticHelper.d("wr4HVIMh0N/1Yrd9AZRnGX5k4BQAwharr1b3b93A91kgpkf3bKmPCtzmM+sq03nNFckaR9NztFUGVa6BMjjbUIqy8JUezos3W5jVdqg+ioNzSQQGoZM7")
            + ""
            + theDisabledParser.getClass().getName()
            + ""
            + StaticHelper.d("qXlYpEx2nq/GyXfXCvz4+pDwHKcCBbgP+A==")
            + ""
            + theDisabledParser.getParserParent().getClass().getName()
            + ""
            + StaticHelper.d("aGV5UOu7aOKAMF/VLOCAqEVgWplNKdUHxQ8FKq7JGr4d+Z4J")
            + ""
      );
   }

   private static void throwUnknownNodeError(Map<String, AbstractParser> localNodeParsers, Node theUnkonwnNode, String theUnknownNodeName) throws XmlException {
      StringBuilder sb = new StringBuilder();
      sb.append("" + StaticHelper.d("VNbxu6qWLuCyqycsqpQMWl2Yp7T9Mac=") + "");
      XMLUtil.getXmlNodePath(theUnkonwnNode, sb);
      sb.append("" + StaticHelper.d("XArAkjD8IkUONa3+l+hh") + "");
      sb.append(theUnknownNodeName);
      sb.append("" + StaticHelper.d("eGYBJAi3HroBUqC/7yFwAv3WdFb2Pw==") + "");
      String[] suggest = MySpellChecker.suggest(theUnknownNodeName, 3, localNodeParsers);
      if (suggest != null && suggest.length > 0) {
         sb.append("" + StaticHelper.d("JNgDmUUNB26dD6PalrM6XRfFFKyP") + "");
         int i = 0;

         while (true) {
            sb.append('<').append(suggest[i]).append('>');
            if (i >= suggest.length - 1) {
               break;
            }

            sb.append("" + StaticHelper.d("FNZNlKdngzoAFQ==") + "");
            i++;
         }
      } else {
         sb.append("" + StaticHelper.d("WvjFT9sCm+E6E1RdWEwQkLQJRG/boCAaw2tul5jHUxM=") + "");
         sb.append("" + StaticHelper.d("T6AP2IdFwPrploLUnrCUG/1KDjKG6Ll1mg==") + "");
         if (localNodeParsers != null && !localNodeParsers.isEmpty()) {
            for (Entry<String, AbstractParser> entry : localNodeParsers.entrySet()) {
               sb.append("" + StaticHelper.d("HrFugzZ2umWf") + "").append(entry.getKey()).append("" + StaticHelper.d("MKOIvHTqDaOKCQ==") + "");
            }
         } else {
            sb.append("" + StaticHelper.d("ntKAltWD41Hu/JEYXeU=") + "");
         }
      }

      sb.append(
         "" + StaticHelper.d("9zCQw4202rHVrvcAKt4CgvTfC1mwUP0NiOnP0gSK9N+gC2pILCoZKj3DJbS4qANURqMh0Laaus4=") + "" + new PluginDetailAction().getShortHelp()
      );
      throw new XmlException(sb.toString());
   }

   private static void throwAttrParserDisabledError(Node parentNode, String nodeTag, String attrName, AbstractParser theDisabledParser) throws XmlException {
      throw new XmlException(
         XMLUtil.getXmlNodePath(parentNode)
            + ""
            + StaticHelper.d("2BAf9smbs1lGH+cX+Tmsbt3jzuM=")
            + ""
            + nodeTag
            + ""
            + StaticHelper.d("Kkrd35x+DnpL")
            + ""
            + attrName
            + ""
            + StaticHelper.d("iIoOFURmkIUE50sFbnV7YpnR37LJFbdLCnHk5hb/BYMyMAkLEEdnH6R4hxzB4KXC9v+TZ9MDWASgayqjcqWQt61vpoaBY5kpvBfMWeTS+NNviqwYvG17AnAIuA==")
            + ""
            + theDisabledParser.getClass().getName()
            + ""
            + StaticHelper.d("tAjwR8fPqpTxLwH7nga4PThVoTIuaN1gAg==")
            + ""
            + theDisabledParser.getParserParent().getClass().getName()
            + ""
            + StaticHelper.d("0Ufs9qveWzO3vA2TLwCDKecmisNUAfopEf0mbGJ/dZTkdNTB")
            + ""
      );
   }

   private static void throwUnknownAttributeError(Node parent, Map<String, AbstractParser> localAttrParsers, Node theUnknownAttribute) throws XmlException {
      String attrName = theUnknownAttribute.getNodeName();
      StringBuilder sb = new StringBuilder();
      XMLUtil.getXmlNodePath(parent, sb);
      sb.append("" + StaticHelper.d("jeJkuf7YlQE670WCjYuEj9CT0Qk=") + "");
      sb.append(parent.getNodeName());
      sb.append("" + StaticHelper.d("3tZa7HMPEUNw") + "");
      sb.append(attrName);
      sb.append("" + StaticHelper.d("A/MOqanBpEc0iHELzwd85LVesg5N+ZnQtes=") + "");
      String[] suggest = MySpellChecker.suggest(attrName, 3, localAttrParsers);
      if (suggest != null && suggest.length > 0) {
         sb.append("" + StaticHelper.d("3vcpN33KFmZ3klCzqpeSnvUtb70W") + "");
         int j = 0;

         while (true) {
            sb.append('<').append(suggest[j]).append('>');
            if (j >= suggest.length - 1) {
               break;
            }

            sb.append("" + StaticHelper.d("jKVk9U/hgU3SyQ==") + "");
            j++;
         }
      } else {
         sb.append("" + StaticHelper.d("+gI/HU/tGolcBgooYfGq5gKad3vo40pHy78j16R/3r9Z9MuIbuc=") + "");
         sb.append("" + StaticHelper.d("OgZbdz1TOcsUyPh0/IQpvyGLPkXJ2jrQmQSNLShL") + "");
         if (localAttrParsers != null && !localAttrParsers.isEmpty()) {
            for (Entry<String, AbstractParser> entry : localAttrParsers.entrySet()) {
               sb.append(entry.getKey()).append("" + StaticHelper.d("4OnnMzRVvO2f") + "");
            }
         } else {
            sb.append("" + StaticHelper.d("javcuY2b+XZEueRW8Mw=") + "");
         }
      }

      sb.append(
         "" + StaticHelper.d("arIzyrZz7nX4CTgtCXDvhM2+GztbQbhVIYIaVdnVcm3/f8cJGJAsamVBDgZBZdF46xbstVadyZ0=") + "" + new PluginDetailAction().getShortHelp()
      );
      throw new XmlException(sb.toString());
   }
}
