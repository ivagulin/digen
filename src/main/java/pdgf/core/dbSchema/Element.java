package pdgf.core.dbSchema;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.apache.log4j.Logger;
import org.w3c.dom.DOMException;
import org.w3c.dom.Node;
import pdgf.Controller;
import pdgf.common.util.xml.XMLUtil;
import pdgf.common.util.xml.XmlException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.core.exceptions.InvalidElementException;
import pdgf.core.parser.AbstractParser;
import pdgf.plugin.AbstractPDGFRandom;
import pdgf.plugin.PDGFPlugin;
import pdgf.util.Constants;
import pdgf.util.ElementFactory;
import pdgf.util.PluginValidatorReflective;
import pdgf.util.StaticHelper;
import pdgf.util.random.PdgfDefaultRandom;

public abstract class Element<Parent extends Element> implements PDGFPlugin {
   protected AbstractPDGFRandom elementRng = null;
   private static final Logger log = Logger.getLogger(Element.class);
   public static final String CONFIG_FILE_GENERATION = "" + StaticHelper.d("YZ3PGatsG52rfCYZ5VKpNs1r") + "";
   public static final String CONFIG_FILE_SCHEMA = "" + StaticHelper.d("s5U4EaKqh/sLPQvIr9s=") + "";
   public static final String CONFIG_FILE_DEFAULT = CONFIG_FILE_SCHEMA;
   private String localDefaultConfigFile = CONFIG_FILE_DEFAULT;
   public static final String NODE_PARSER_seed = "" + StaticHelper.d("BOaSOMHu0D3DtDT0") + "";
   public static final String NODE_PARSER_rng = "" + StaticHelper.d("UADftgR9Uno4NGA=") + "";
   public static final String ATTRIBUTE_PARSER_Name = "" + StaticHelper.d("cf7uhXWCy5+vWkPR") + "";
   public static final String ATTRIBUTE_PARSER_ID = "" + StaticHelper.d("X5OIZ5TKxnCjFw==") + "";
   private static final String NODE_PARSER_seed_desc = ""
      + StaticHelper.d(
         "zILxdrXYULgQ0vKdHsaZvbRYFrAAjwJp2xPCWOmSd8mxBCoYsPI8Tfg8SlhwK+6uK/H0jhlzFD4uWjJ5dbg4SOc3V22Kum4l9iezMtD37YWfRyTWUsjJVd2kMDKAHR4VKzCIXYKMZDc="
      )
      + "";
   private static final String ATTRIBUTE_PARSER_ID_DESC = ""
      + StaticHelper.d(
         "Tjoyq1EapvMqydxH1sWP6Dz6p+TURAnMVK7ggGMpehHURDpDuVloOe9Cqo0imieBCl66E7+vGpaaPIVNXAF0oS6uev8uTdF5L9ytksncbSWWu+9ZADzD2g0RfIfUeo1U2RAgUSTIQHTc4h/vEfwny2PfW3D3G/iRyNFoSXyVUUR7bt/Ifl9euOk="
      )
      + "";
   private static final String ATTRIBUTE_PARSER_Name_desc = ""
      + StaticHelper.d(
         "EWpJ/vDt3yxZonyQqspzHvrEdWpvFBRd1/sO4dJPeQlaf5KzUHkUmzV9MoQCm9/DWoSsWVYLAT/vPlkSVXYrVKsq52DstKTlgXx8cbnl2UM6udA9jy85hyf/Dyd7y5/e+LiNKRT/Pi2MYYKg8flwRSe+VaV2+s/hemAOxCGLVTD926QO1CbbznvOQJk+pbd8uvgq21mZ"
      )
      + "";
   private static final String NODE_PARSER_rng_desc = ""
      + StaticHelper.d(
         "+M6fStn6vkU8zmOC7QpGSo3sRFU19gxoBAeijnY4B9hz2MJ/UVwwrBPDgnoetCvRDd3ylk4t/crA7zeSLjzchIZNWTqiA224ECtUrSZm/di1v7mCqCEElaFqOGR4BiYigA2/fHdYYwQ/ExMpowMjjFCgJKAXeIWgcU4xcU657TE="
      )
      + "";
   protected Long seed = null;
   protected String rngName = null;
   protected String nodeTag = null;
   private String name = null;
   private String id = null;
   private int childID = 0;
   private Parent parent = (Parent)null;
   private Element rootElement = null;
   private Project project = null;
   private String description = null;
   protected String nodeInfo = null;
   private List<Element> children = new ArrayList<>();
   private Map<String, Map<String, AbstractParser>> configFileNodeParsers;
   private Map<String, Map<String, AbstractParser>> configFileAttributeParsers;
   private Node xmlNode = null;
   private boolean lazyRNGInit = Constants.ELEMENT_LAZY_RNG_INIT;
   private Element.InitState initState = Element.InitState.NOT_INITIALIZED;
   private boolean ignoreUnknownXMLNodes = false;
   private boolean ignoreUnkownXMLAttributes = false;
   private static final HashSet<Class> validated = new HashSet<>();
   private SimpleDateFormat defaultDateTimeFormat = null;

   public Element(String nodeTagName, String description) throws ConfigurationException {
      this(nodeTagName, description, null, CONFIG_FILE_DEFAULT);
   }

   public Element(String nodeTagName, String description, Parent parent) throws ConfigurationException {
      this(nodeTagName, description, parent, CONFIG_FILE_DEFAULT);
   }

   public Element(String nodeTagName, String description, Parent parent, String defaultConfigFile) throws ConfigurationException {
      this.localDefaultConfigFile = defaultConfigFile;
      this.setParent(parent);
      this.nodeTag = nodeTagName;
      this.nodeInfo = "" + StaticHelper.d("3Eso/k7XlR6M") + "" + nodeTagName + "" + StaticHelper.d("6J/5hwSB/rwX") + "";
      this.configFileAttributeParsers = new HashMap<>(2);
      this.configFileNodeParsers = new HashMap<>(2);
      this.setDescription(description != null ? description : "" + StaticHelper.d("/cEayjxLSu8=") + "");
      this.addAttrParser(new Element.NameAttrParser(true, true, this));
      this.addAttrParser(new Element.IDAttrParser(false, true, this));
      this.initStage0_configParsers_();
      if (Constants.VALIDATE_MODE && !this.getProject().isClone() && !validated.contains(this.getClass())) {
         log.info("" + StaticHelper.d("wbc0mgj76a3Z/c8W1JW4QnbY1lvuFqry3AyCjijMzrwoU8oTskztSVslt+L4Wjopu4CnK5xB3Lk=") + "" + this.getClass());
         PluginValidatorReflective.ValidationResult valid = PluginValidatorReflective.validate(this);
         if (valid.hasError()) {
            throw new ConfigurationException(valid.toString());
         }

         validated.add(this.getClass());
      }
   }

   private void removeUnusedParser(Map<String, Map<String, AbstractParser>> cfgNodeParsers) {
      Iterator<Entry<String, Map<String, AbstractParser>>> cfgiterator = cfgNodeParsers.entrySet().iterator();

      while (cfgiterator.hasNext()) {
         Iterator<Entry<String, AbstractParser>> iterator = cfgiterator.next().getValue().entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<String, AbstractParser> entry = iterator.next();
            if (!entry.getValue().isUsed()) {
               log.info("" + StaticHelper.d("vkZMPDPcKvAoVp5tWsP91g==") + "" + entry.getValue().getParserNodeInfo());
               iterator.remove();
            }
         }
      }
   }

   protected abstract void initStage0_configParsers_() throws ConfigurationException;

   public void initStage1_parseConfig(Node node) throws XmlException, ConfigurationException {
      this.xmlNode = node;
      this.initStage1_parseConfig(node, this.nodeTag, this.localDefaultConfigFile);
      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.trace("" + StaticHelper.d("BTINcnEK+vFJU4gDKSfH+5pUWuPGc5k7YIk5") + "");
      }
   }

   public void initStage1_parseConfig(Node node, String nodeTag, String configFileName) throws XmlException, ConfigurationException {
      this.xmlNode = node;
      Map<String, AbstractParser> localAttrParsers = this.configFileAttributeParsers.get(configFileName);
      Map<String, AbstractParser> localNodeParsers = this.configFileNodeParsers.get(configFileName);
      if (node == null) {
         throw new XmlException(this.getNodeInfo() + "" + StaticHelper.d("6gy/+GbF6s5b3XNEFKX8UDpTjqEQGA==") + "");
      } else if (localAttrParsers != null && localNodeParsers != null) {
         AbstractParser.findParsersForNode(
            node, nodeTag, localAttrParsers, localNodeParsers, this.isIgnoreUnkownXMLAttributes(), this.isIgnoreUnknownXMLNodes()
         );
      } else {
         throw new ConfigurationException(
            XMLUtil.getXmlNodePath(node)
               + ""
               + StaticHelper.d("JqcraoiuFEsX9yvI1DDqT3prlu7taLXgnzLbw3aYbWeIdwKvPBw4PjQ=")
               + ""
               + node.getNodeName()
               + ""
               + StaticHelper.d("sCx0X/hf7O9OpIJobT4PBlafTLWVtCdSXPCjBldQuszdOYIXMMdV")
               + ""
               + configFileName
               + ""
               + StaticHelper.d("2yye3KcpULy2QzE1k6P+73ugY6/fLkcoxGQNFes=")
               + ""
               + this.getClass().getName()
               + ""
               + StaticHelper.d("YP9i15QQTjsInZxuW3HrfSCtCmLJtGaV/ZkYNnrEkl17V4eJLRHhU+eu2jFoYigZdzLv")
               + ""
         );
      }
   }

   protected void initStage2_NodeRelations() throws ConfigurationException, XmlException {
      if (this.children != null && this.children.size() > 0) {
         for (Element child : this.children) {
            child.setParent(this);
            if (child.getChildID() < 0) {
               throw new ConfigurationException(
                  this.getNodeInfo()
                     + ""
                     + StaticHelper.d("MssrSN5k3WgfBLGG3joGxmngmiVfKaBbqDRndA==")
                     + ""
                     + child.getName()
                     + ""
                     + StaticHelper.d("9Tt0YVt+BCHr1E8hDUTwkM5sUKlk2PA=")
                     + ""
                     + child.getChildID()
                     + ""
                     + StaticHelper.d("7SMYcY/Sh3wt")
                     + ""
               );
            }

            child.initStage2_NodeRelations();
         }
      }

      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.debug("" + StaticHelper.d("qrmr+n2jFBPBvo9B+i2Boyd9BOYZWdC8uz94") + "");
      }
   }

   protected void initStage3_Referenzes() throws XmlException, ConfigurationException {
      if (this.children != null && this.children.size() > 0) {
         for (Element child : this.children) {
            child.initStage3_Referenzes();
         }
      }

      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.debug("" + StaticHelper.d("K9L+Zknvchbjt8PvkuC1Z9b75uG88B569vE1") + "");
      }
   }

   public void initStage4_RNGNames() throws XmlException, ConfigurationException {
      if (this.rngName == null || this.rngName.equals("default") || this.rngName.equals("" + StaticHelper.d("pwaBShJxNBM=") + "")) {
         Element tmp = this.getProject();
         if (tmp == null) {
            log.fatal(
               ""
                  + StaticHelper.d("RfidawrChbpQhSdKynYReIGpXS/H0wSJ")
                  + ""
                  + this.getNodeInfo()
                  + ""
                  + StaticHelper.d("Pj3RZMIIDLaOnQEUBPg+MaFxUJcKvMgkUs8/rNsVwSI/OmkKAlTazx3p5ZEVltkEig+NL2Cfh/ENbYPNl/MamceDApyqcQ1sxsz1sA==")
                  + ""
            );
            tmp = this;

            while (tmp.getParent() != null) {
               tmp = tmp.getParent();
            }
         }

         this.rngName = tmp.getRngName();
         if (tmp.getNodeParser(NODE_PARSER_rng).isRequired() && (this.rngName == null || this.rngName.isEmpty())) {
            throw new XmlException(
               this.getNodeInfo()
                  + ""
                  + StaticHelper.d(
                     "wzWRL82lO1BjoOoKFrgaKDz528FbuKKxl+9A2X3VZuhk/70V73kQMnHdttAzk+C7tEz7VwPJOxV2OCO2lFTE/RY07zk8gCegQWUpLCeuSqd8F3hD7kj2Zl3UspOGCC3YM8u6PRS3QrYCcsIT2DmQuovxwzkkV4HmIL2gC/WtMy2iyQoWiY0="
                  )
                  + ""
            );
         }
      }

      if (this.children != null && this.children.size() > 0) {
         for (int i = 0; i < this.children.size(); i++) {
            this.children.get(i).initStage4_RNGNames();
         }
      }

      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.info("" + StaticHelper.d("WuxrbL9kH0HCp3VIGezZYnKOPurj5gG4dFlj") + "");
      }
   }

   public Project[] initStage5_ClonePerThread(int workers) throws ConfigurationException, XmlException {
      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.info("" + StaticHelper.d("CSWjrJ5W20RFH5TR4pV/qoeDQz7uaJt5AcUQ") + "");
      }

      return null;
   }

   public void initStage6_RNGs(int workers) throws ConfigurationException, XmlException {
      if (!this.lazyRNGInit) {
         if (this.getSeed() != null) {
            this.elementRng = this.getNewElementRng(this.getSeed());
         } else {
            this.elementRng = this.getNewElementRng(this.parent.getRNG().resetAndNextLong(this.getChildID()));
         }
      }

      if (this.children != null && this.children.size() > 0) {
         for (int i = 0; i < this.children.size(); i++) {
            this.children.get(i).initStage6_RNGs(workers);
         }
      }

      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.info("" + StaticHelper.d("SN1gSoGbRDLhMAEWl67jfuYtzbCP6FL7XQTS") + "");
      }
   }

   public final void initStage7_SuperclassInitialize_(int workers) throws ConfigurationException, XmlException {
      if (Constants.DEBUG) {
         log.trace(
            ""
               + StaticHelper.d("hLfRKmxqyl7VuUx0LO7RhDuFJbgMLb9lrlH6WxHb0XiMumiONcgTiai0r5JX3eU=")
               + ""
               + this.getNodeInfo()
               + ""
               + StaticHelper.d("qizV2BNzgZ7T")
               + ""
               + this.getClass().getName()
         );
      }

      this.initStage7_SuperclassInitialize(workers);
      if (this.children != null && this.children.size() > 0) {
         for (Element child : this.children) {
            try {
               child.initStage7_SuperclassInitialize_(workers);
            } catch (Exception var5) {
               this.initError(var5);
            }
         }
      } else if (Constants.DEBUG) {
         log.trace(
            ""
               + StaticHelper.d("ng9AyJFgcugtVY8drrw3l0aBYebhr9OGjfu4+N04SYHVXx5Ctv9tJnf+NiODDms=")
               + ""
               + this.getNodeInfo()
               + ""
               + StaticHelper.d("c/1kjy3JKnL4")
               + ""
               + this.getClass().getName()
               + ""
               + StaticHelper.d("jWHRDAfM/jcacDojLVO/qmtQjDbByg==")
               + ""
         );
      }

      if (Constants.DEBUG && this.getProject() != null && this.getProject() == this) {
         log.info("" + StaticHelper.d("JlozNyeGeDtuz5WVRUwLhtg/0IYW7WPjGfh7") + "");
      }
   }

   public abstract void initStage7_SuperclassInitialize(int var1) throws ConfigurationException, XmlException;

   public void initStage8_initialize_(int workers) throws ConfigurationException, XmlException {
      if (this.initState != Element.InitState.POSTPONED) {
         try {
            this.initialize(workers);
         } catch (Exception var3) {
            this.initError(var3);
         }
      }

      if (this.initState != Element.InitState.POSTPONED) {
         this.initState = Element.InitState.INITIALIZED;
         if (this.children != null && this.children.size() > 0) {
            for (int i = 0; i < this.children.size(); i++) {
               this.children.get(i).initStage8_initialize_(workers);
            }
         }
      }
   }

   private void initError(Exception e) throws ConfigurationException {
      if (e instanceof ConfigurationException && e.getStackTrace()[0].getMethodName().equals("" + StaticHelper.d("J9/A2jaZ6uE8+ODR3Q==") + "")) {
         throw (ConfigurationException)e;
      } else {
         StringWriter sw = new StringWriter();
         PrintWriter pw = new PrintWriter(sw);
         e.printStackTrace(pw);
         sw.toString();
         ConfigurationException ex = new ConfigurationException(
            ""
               + StaticHelper.d("FirZrz5Br6rD1qM=")
               + ""
               + e.getClass().getName()
               + ""
               + StaticHelper.d("nRTHoq8TGhD1v8f7AXhSbVbN+HgX9F/6z83ymi8UB7sn0QGjSISFJG5xb0yOigHSawoyuLfXf5bP247mfw==")
               + ""
               + e.getMessage()
               + ""
               + StaticHelper.d("1jfxWvtcdM91IZrJ2Jh7uOWj")
               + ""
               + this.toString()
               + ""
               + StaticHelper.d("Lp4JkzAt1nnhJGjRRVXN0RVHUiR/+RWJdTSIUg==")
               + ""
               + sw.toString(),
            e
         );
         throw ex;
      }
   }

   public abstract void initialize(int var1) throws ConfigurationException, XmlException;

   public Element getRootElement() {
      return this.rootElement;
   }

   public Project getProject() {
      return this.project != null ? this.project : Controller.getInstance().getProject();
   }

   public void setRootElement(Element root) {
      this.rootElement = root;
      if (root instanceof Project) {
         this.project = (Project)root;
      }
   }

   public String getNodeTagName() {
      return this.nodeTag;
   }

   public String getName() {
      return this.name != null && !this.name.isEmpty() ? this.name : this.getClass().getName();
   }

   public void setName(String name) {
      this.name = name;
   }

   public int getChildID() {
      return this.childID;
   }

   public void setChildID(int childID) {
      this.childID = childID;
   }

   public Parent getParent() {
      return this.parent;
   }

   public final void setParent(Parent parent) {
      this.parent = parent;
      Element e = parent;
      if (parent == null) {
         this.setRootElement(this);
      } else if (parent.getProject() != null) {
         this.setRootElement(parent.getProject());
      } else {
         while (e.getParent() != null) {
            e = e.getParent();
         }

         this.setRootElement(e);
      }
   }

   public Long getSeed() {
      return this.seed;
   }

   public void setSeed(Long seed) {
      this.seed = seed;
   }

   public String getNodeInfo() {
      String info = this.nodeInfo;
      if (Constants.DEBUG_PRINT_ELEMENT_HASHES) {
         info = "" + StaticHelper.d("4TOll6+67CpCQA==") + "" + Integer.toHexString(this.hashCode()) + "" + StaticHelper.d("otehd08ENadS") + "" + info;
      }

      if (this.parent != null && this.parent.getName() != null) {
         info = this.parent.getNodeInfo() + info;
      }

      return info;
   }

   public String getRngName() {
      return this.rngName;
   }

   public void setRngName(String rngName) {
      this.rngName = rngName;
   }

   public boolean isLazyRNGInit() {
      return this.lazyRNGInit;
   }

   public void setLazyRNGInit(boolean lazyRNGInit) {
      this.lazyRNGInit = lazyRNGInit;
   }

   public AbstractPDGFRandom getRNG() {
      if (this.lazyRNGInit && this.elementRng == null) {
         if (this.getSeed() != null) {
            this.elementRng = this.getNewElementRng(this.getSeed());
         } else {
            this.elementRng = this.getNewElementRng(this.parent.getRNG().resetAndNextLong(this.getChildID()));
         }
      }

      return this.elementRng;
   }

   public final void setDescription(String description) {
      this.description = description;
      if (description == null || description.isEmpty()) {
         throw new RuntimeException(
            ""
               + StaticHelper.d("1DjvZGNzerWlXVfFNLPCXgElSZbDt/zXYxTb2GaV")
               + ""
               + this.getClass().getName()
               + ""
               + StaticHelper.d("SjVp22nt/8VUg+3LVwItGz0wQ7hgs91rXk776hCRyvHo6Tw1gm5ZcbS/5Q8Ucq2Vzp18wvA5HJ8gZESjUyuDn2uWZ3ECjKAymXHeWw==")
               + ""
         );
      }
   }

   public String getDescription() {
      return this.description;
   }

   protected void clearChilds() {
      this.children = new ArrayList<>();
   }

   protected void removeChild(Element e) {
      if (e == null) {
         throw new IllegalArgumentException("" + StaticHelper.d("VwmIFHd8FiB5i+z6ODih571MUDqgeVVQy+jj8g3huis=") + "");
      } else {
         while (this.children.remove(e)) {
         }

         e.parent = null;
         e.project = null;
         e.rootElement = null;
      }
   }

   public boolean addChild(Element child) throws InvalidElementException {
      if (child == null) {
         throw new IllegalArgumentException("" + StaticHelper.d("x5YuqUFF8FE4PjhgcQTCWLUy5ZW7TQO4lAE4ZdbkVDCzPBnv7QY=") + "");
      } else {
         Integer oldID = null;
         if (child.getName() != null && !child.getName().isEmpty()) {
            if (!this.children.contains(child)) {
               this.children.add(child);
               int childID = this.children.size() - 1;
               child.setChildID(childID);
               child.setParent(this);
               child.setRootElement(this.getRootElement());
               if (this.children.get(child.getChildID()) != child) {
                  throw new InvalidElementException(
                     this.getNodeInfo()
                        + ""
                        + StaticHelper.d("SADMUEK9uXN4")
                        + ""
                        + child.getNodeTagName()
                        + ""
                        + StaticHelper.d("T2jHKyWjrjHHCM89eSXT")
                        + ""
                        + child.getName()
                        + ""
                        + StaticHelper.d("nM6+/CODN8PsamT2VgVd6vj/k1fWZ+j60SS86omvbXbJ9cwUmNRZvqVKf8P5pMSiSd0SrdmAIw==")
                        + ""
                  );
               }
            }

            return oldID != null;
         } else {
            throw new InvalidElementException(
               this.getNodeInfo() + "" + StaticHelper.d("FhCf7hknsnGck8MZB1MF9EfWcSP4AibDwOKp2IJS1Mt7bghKV68gSVcBl4lMIP5OnNMpaMxP+NDBfUC0GzwyACAW") + ""
            );
         }
      }
   }

   public Element getChild(int i) {
      return this.children.get(i);
   }

   public Element getCloneSource() {
      Project project = this.getProject();
      if (!project.isClone()) {
         return this;
      } else {
         project = project.getCloneSource();
         ArrayList<Integer> elementIDs = new ArrayList<>();
         Element tmp = this;
         elementIDs.add(this.getChildID());

         while ((tmp = tmp.getParent()) != null) {
            elementIDs.add(tmp.getChildID());
         }

         tmp = project;

         for (int j = elementIDs.size() - 2; j >= 0; j--) {
            tmp = tmp.getChild(elementIDs.get(j));
         }

         return tmp;
      }
   }

   public Element[] getChildren() {
      return this.children.toArray(new Element[1]);
   }

   public int getChildrenCount() {
      return this.children.size();
   }

   private int getChildIDofChild(Element child) {
      return child.getChildID();
   }

   public AbstractPDGFRandom getNewElementRng(Long seed) {
      return this.getNewElementRng(this.getRngName(), seed);
   }

   public AbstractPDGFRandom getNewElementRng(String className, Long seed) {
      AbstractPDGFRandom rng = null;
      if (className == null) {
         rng = new PdgfDefaultRandom();
      } else {
         try {
            rng = ElementFactory.instance().getElementInstance(className, AbstractPDGFRandom.class);
         } catch (ClassNotFoundException var5) {
            log.fatal(this.getNodeInfo() + var5);
         }
      }

      if (seed != null) {
         rng.setSeed(seed);
      }

      return rng;
   }

   public AbstractPDGFRandom getNewElementRng(Element e, Long seed) {
      return this.getNewElementRng(e.getRngName(), seed);
   }

   public String getDefaultConfigFile() {
      return this.localDefaultConfigFile;
   }

   public final AbstractParser addAttrParser(AbstractParser attrParser) {
      this.addAttrParser(attrParser, this.localDefaultConfigFile);
      return attrParser;
   }

   public final AbstractParser addAttrParser(AbstractParser attrParser, String configFileID) {
      Map<String, AbstractParser> parsers = this.configFileAttributeParsers.get(configFileID);
      if (parsers == null) {
         parsers = new HashMap<>();
         this.configFileAttributeParsers.put(configFileID, parsers);
         if (this.configFileNodeParsers.get(configFileID) == null) {
            this.configFileNodeParsers.put(configFileID, new HashMap<>());
         }
      }

      attrParser.setIsAttrParser(true);
      parsers.put(attrParser.getName(), attrParser);
      return attrParser;
   }

   public final void removeAttrParser(String attrParser) {
      this.removeAttrParser(attrParser, this.localDefaultConfigFile);
   }

   public final void removeAttrParser(String name, String configFileID) {
      Map<String, AbstractParser> parsers = this.configFileAttributeParsers.get(configFileID);
      parsers.remove(name);
   }

   public final AbstractParser getAttrParser(String name) {
      return this.getAttrParser(name, this.localDefaultConfigFile);
   }

   public final AbstractParser getAttrParser(String name, String configFileID) {
      Map<String, AbstractParser> parser = this.configFileAttributeParsers.get(configFileID);
      return parser.get(name);
   }

   public final List<AbstractParser> getAttrParserList() {
      return this.getAttrParserList(this.localDefaultConfigFile);
   }

   public final List<AbstractParser> getAttrParserList(String configFileID) {
      return new ArrayList<>(this.configFileAttributeParsers.get(configFileID).values());
   }

   public final List<AbstractParser> getNodeParserList() {
      return this.getNodeParserList(this.localDefaultConfigFile);
   }

   public final List<AbstractParser> getNodeParserList(String configFileID) {
      return new ArrayList<>(this.configFileNodeParsers.get(configFileID).values());
   }

   public final AbstractParser getNodeParser(String name) {
      return this.getNodeParser(name, this.localDefaultConfigFile);
   }

   public final AbstractParser getNodeParser(String name, String configFileID) {
      Map<String, AbstractParser> parser = this.configFileNodeParsers.get(configFileID);
      AbstractParser p;
      if ((p = parser.get(name)) == null) {
         try {
            if (name.equals(NODE_PARSER_seed)) {
               p = new Element.SeedNodeParser(false, false, this);
            } else if (name.equals(NODE_PARSER_rng)) {
               p = new Element.RNGNodeParser(false, false, this);
            }

            if (p != null) {
               this.addNodeParser(p);
            }
         } catch (ConfigurationException var6) {
            var6.printStackTrace();
         }
      }

      return p;
   }

   public final AbstractParser addNodeParser(AbstractParser nodeParser) {
      this.addNodeParser(nodeParser, this.localDefaultConfigFile);
      return nodeParser;
   }

   public final AbstractParser addNodeParser(AbstractParser nodeParser, String configFileID) {
      Map<String, AbstractParser> parser = this.configFileNodeParsers.get(configFileID);
      if (parser == null) {
         parser = new HashMap<>();
         this.configFileNodeParsers.put(configFileID, parser);
         if (this.configFileAttributeParsers.get(configFileID) == null) {
            this.configFileAttributeParsers.put(configFileID, new HashMap<>());
         }
      }

      nodeParser.setIsAttrParser(false);
      parser.put(nodeParser.getName(), nodeParser);
      return nodeParser;
   }

   public double evaluateStringToDouble(String term) throws ParseException {
      return StaticHelper.parsePropertiesTerm(term, this, this.getProject().getXMLProperties());
   }

   public long evaluateStringToLong(String term) throws ParseException {
      return Math.round(this.evaluateStringToDouble(term));
   }

   public long evaluateStringToFloorLong(String term) throws ParseException {
      return (long)Math.floor(this.evaluateStringToDouble(term));
   }

   public long evaluateStringToCeilLong(String term) throws ParseException {
      return (long)Math.ceil(this.evaluateStringToDouble(term));
   }

   public double evaluateStringToDate(String term, String propName) throws ParseException, XmlException {
      if (this.defaultDateTimeFormat == null) {
         this.defaultDateTimeFormat = new SimpleDateFormat(Constants.DATETIME_FORMAT_DEFAULT);
      }

      return this.evaluateStringToDate(term, propName, this.defaultDateTimeFormat);
   }

   public double evaluateStringToDate(String term, String propName, SimpleDateFormat parser) throws XmlException {
      double result;
      try {
         result = parser.parse(term).getTime();
      } catch (ParseException var9) {
         try {
            result = this.evaluateStringToDouble(term);
         } catch (Exception var8) {
            this.error(
               ""
                  + StaticHelper.d("eBMAigsAirLMqk41nKfScDAqY5DZ3as=")
                  + ""
                  + Project.NODE_PARSER_property
                  + ""
                  + StaticHelper.d("wQhgF+AqD06oF4F3EwFh")
                  + ""
                  + propName
                  + ""
                  + StaticHelper.d("qdP8HxqJXE8YJw==")
                  + ""
                  + term
                  + ""
                  + StaticHelper.d("YfRwc35veOL6hw==")
                  + ""
                  + Project.NODE_PARSER_property
                  + ""
                  + StaticHelper.d("8VF2yoAAeUF1xSf6s1xe19ROZyw=")
                  + ""
                  + var9.getMessage()
            );
            log.fatal("" + StaticHelper.d("sbmkqEvVItIMWWSHlIfStOJ2tSl7WioDdz2rNoDhdL0Bzqu4DPb6joNow9aG73lZtVI07aHxpdgfRv0rjv4=") + "");
            return Double.NaN;
         }
      }

      return result;
   }

   public long computeTextContentLongValue(Node node, boolean overwrite) throws XmlException {
      long l = 0L;

      try {
         l = (long)Math.floor(this.evaluateStringToDouble(node.getTextContent()));
      } catch (IllegalArgumentException var6) {
         throw new XmlException(XMLUtil.getXmlNodePath(node) + var6.getMessage(), var6);
      } catch (DOMException var7) {
         throw new XmlException(XMLUtil.getXmlNodePath(node) + var7.getMessage(), var7);
      } catch (ParseException var8) {
         throw new XmlException(XMLUtil.getXmlNodePath(node) + var8.getMessage(), var8);
      }

      if (overwrite) {
         node.setTextContent(String.valueOf(l));
      }

      return l;
   }

   public double computeTextContentDoubleValue(Node node, boolean overwrite) throws DOMException, ParseException {
      double d = this.evaluateStringToDouble(node.getTextContent());
      if (overwrite) {
         node.setTextContent(String.valueOf(d));
      }

      return d;
   }

   public Node getXmlNode() {
      return this.xmlNode;
   }

   public double getXMLProperty(String propertieName) throws XmlException {
      return this.getProject().getXMLProperty(propertieName);
   }

   public boolean isIgnoreUnknownXMLNodes() {
      return this.ignoreUnknownXMLNodes;
   }

   public void setIgnoreUnknownXMLNodes(boolean ignoreUnknownXMLNodes) {
      this.ignoreUnknownXMLNodes = ignoreUnknownXMLNodes;
   }

   public boolean isIgnoreUnkownXMLAttributes() {
      return this.ignoreUnkownXMLAttributes;
   }

   public void setIgnoreUnkownXMLAttributes(boolean ignoreUnkownXMLAttributes) {
      this.ignoreUnkownXMLAttributes = ignoreUnkownXMLAttributes;
   }

   public void error(String message) throws XmlException {
      this.error(this.xmlNode, message, 0);
   }

   public void error(String message, Exception e) throws XmlException {
      this.error(this.xmlNode, message, e);
   }

   public void error(String message, int appendCaller) throws XmlException {
      this.error(this.xmlNode, message, appendCaller);
   }

   public void error(Node node, String message) throws XmlException {
      this.error(node, message, 0);
   }

   public void error(Node node, String message, int appendCaller) throws XmlException {
      StackTraceElement ste = null;
      if (appendCaller > 0) {
         ste = new Throwable().getStackTrace()[appendCaller - 1];
      }

      StringBuilder sb = new StringBuilder();
      sb.append("" + StaticHelper.d("F/UKpedulaf+GwPgc75+pPN86F5GjKTvSflS") + "");
      sb.append(message);
      sb.append("" + StaticHelper.d("ioKnXhL/m5UG5FCvIc2nwFQcaA==") + "");
      if (node != null) {
         sb.append(XMLUtil.getXmlNodePath(node));
      } else {
         sb.append(this.getNodeInfo());
      }

      if (ste != null) {
         sb.append("" + StaticHelper.d("wLUq2RvRGfoiNcP/ZM1RTSQ=") + "").append(ste.toString());
      }

      throw new XmlException(sb.toString());
   }

   public void error(Node node, String message, Throwable t) throws XmlException {
      String finalMsg;
      if (message != null && !message.equals(t.getMessage())) {
         finalMsg = message + "" + StaticHelper.d("h3pvZFzZX9cG") + "" + t.getMessage();
      } else {
         finalMsg = t.getMessage();
      }

      StringBuilder sb = new StringBuilder();
      sb.append("" + StaticHelper.d("RjE+pjP1U/l3nojAiHBDZq88Tz3xSz1NNA7A") + "");
      sb.append(finalMsg);
      sb.append("" + StaticHelper.d("Auk1gOrvKDfE0ZXU96AdQwq5wg==") + "");
      if (node != null) {
         sb.append(XMLUtil.getXmlNodePath(node));
      } else {
         sb.append(this.getNodeInfo());
      }

      throw new XmlException(sb.toString(), t);
   }

   public void setElementID(String id) {
      this.id = id;
   }

   public String getElementID() {
      return this.id;
   }

   public void setInitialized() {
      this.initState = Element.InitState.INITIALIZED;
   }

   public Element.InitState getInitState() {
      return this.initState;
   }

   public void setInitState(Element.InitState state) {
      this.initState = state;
   }

   public boolean isInitialized() {
      return this.initState == Element.InitState.INITIALIZED;
   }

   @Override
   public String toString() {
      return this.getXmlNode() != null ? XMLUtil.getXmlNodePath(this.getXmlNode()) : this.getNodeInfo();
   }

   class IDAttrParser extends AbstractParser {
      public IDAttrParser(boolean isRequired, boolean isUsed, Element parent) throws ConfigurationException {
         super(isRequired, isUsed, Element.ATTRIBUTE_PARSER_ID, (Parent)parent, Element.ATTRIBUTE_PARSER_ID_DESC);
      }

      @Override
      public void parse(Node attr) throws XmlException {
         String text = attr.getTextContent();
         if (text != null && !text.isEmpty()) {
            Element.this.setElementID(text);
         } else if (this.isRequired()) {
            this.getParserParent()
               .error(
                  attr,
                  ""
                     + StaticHelper.d("GygF54eEqqkI7UI1hV22YRE4+v4ffoC8gqI=")
                     + ""
                     + this.getName()
                     + ""
                     + StaticHelper.d("0mRw9rpY/1qEHQ9B/QqTXdfi4F3CcGQho+7scbs0KQ==")
                     + ""
               );
         }
      }
   }

   public static enum InitState {
      NOT_INITIALIZED,
      INITIALIZED,
      POSTPONED,
      POSTPONED_RETRY;
   }

   class NameAttrParser extends AbstractParser {
      public NameAttrParser(boolean isRequired, boolean isUsed, Element parent) throws ConfigurationException {
         super(isRequired, isUsed, Element.ATTRIBUTE_PARSER_Name, (Parent)parent, Element.ATTRIBUTE_PARSER_Name_desc);
      }

      @Override
      public void parse(Node attr) throws XmlException {
         String text = attr.getTextContent();
         if (text != null && !text.isEmpty()) {
            Element.this.setName(text);
            StringBuilder sb = new StringBuilder();
            sb.append('<');
            sb.append(Element.this.nodeTag);
            sb.append(' ');
            sb.append(Element.ATTRIBUTE_PARSER_Name);
            sb.append("" + StaticHelper.d("z3v1WxRZVLbK5g==") + "");
            sb.append(text);
            sb.append("" + StaticHelper.d("kmukd/Rr80oAdA==") + "");
            Element.this.nodeInfo = sb.toString();
         } else if (this.isRequired()) {
            this.getParserParent()
               .error(
                  attr,
                  ""
                     + StaticHelper.d("o2HBhBS5SEA4iRrk8x87LpXfpKiGYgF+Djs=")
                     + ""
                     + this.getName()
                     + ""
                     + StaticHelper.d("wKl9wrYdpVaKhyBnRKR7/6LcBozg7TRwXioPzovycw==")
                     + ""
               );
         }
      }
   }

   private class RNGNodeParser extends AbstractParser {
      public RNGNodeParser(boolean isRequired, boolean isUsed, Element parent) throws ConfigurationException {
         super(isRequired, isUsed, Element.NODE_PARSER_rng, (Parent)parent, Element.NODE_PARSER_rng_desc, AbstractPDGFRandom.class);
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String nodeName = null;

         try {
            nodeName = StaticHelper.getPluginClassName(node);
         } catch (XmlException var4) {
         }

         if (!this.checkRNG(nodeName)) {
            nodeName = node.getTextContent();
            if (!this.checkRNG(nodeName) && this.isRequired()) {
               this.getParserParent()
                  .error(
                     node,
                     ""
                        + StaticHelper.d(
                           "OvIBwRg6aZySQx6BL7uwFWoLGdihN5zhluvqBrH2I/eAuisWMjHQCKJ5s6NF5AW9ETLIj85SdkPRwKLpnM2DvHovM2PBPISpgQiXE8zVUVXQyU9TSbtKBMY9AOfaLgC9Ou36uxEwiAi22Xmemovb2J4s4I4eqf6YkvBnptJr"
                        )
                        + ""
                  );
            }
         }

         Element.this.rngName = nodeName;
         if (this.getParserParent() == this.getParserParent().getProject() && Element.this.rngName == "default") {
            this.getParserParent()
               .error(
                  node,
                  ""
                     + StaticHelper.d(
                        "Nmb0CTScu1G3hZox78C4mXxwZT1Wz3hp8xOPGe7PSQ4IH4w8tczzo/pULmTd99A1MtGH42zL32K11rjg1x6U7HFFnZNhbWYzJ3Yvm5LRCBKd9L3bgAk5MooVdThQbPLl58AgaF/R6Af82CZJ6cXW5m2QT4TgPG4/ZLOpbA=="
                     )
                     + ""
               );
         }
      }

      public boolean checkRNG(String rngName) {
         if (rngName != null && !rngName.isEmpty() && !rngName.equalsIgnoreCase("default")) {
            try {
               AbstractPDGFRandom r = ElementFactory.instance().getElementInstance(rngName, AbstractPDGFRandom.class);
               if (r != null) {
                  return true;
               }
            } catch (ClassNotFoundException var3) {
            }
         }

         return false;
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
   }

   private class SeedNodeParser extends AbstractParser {
      public SeedNodeParser(boolean isRequired, boolean isUsed, Element parent) throws ConfigurationException {
         super(isRequired, isUsed, Element.NODE_PARSER_seed, (Parent)parent, Element.NODE_PARSER_seed_desc);
      }

      @Override
      protected void parse(Node node) throws XmlException {
         String text = node.getTextContent();
         if (text != null && !text.isEmpty()) {
            Element.this.seed = StaticHelper.getXMLNodeTextContentAsLong(node, this.getParserParent());
         } else {
            Element.this.seed = null;
            if (this.isRequired()) {
               this.getParserParent().error(node, "" + StaticHelper.d("qqtNLjxOns/4m8Ttn2dhsk25B6/0sYVVtpoqZi3BDcvKjP0=") + "");
            }
         }
      }
   }
}
