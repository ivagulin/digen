package pdgf.util;

import com.mxgraph.examples.swing.GraphEditor;
import com.mxgraph.examples.swing.editor.EditorMenuBar;
import com.mxgraph.layout.mxFastOrganicLayout;
import com.mxgraph.layout.hierarchical.mxHierarchicalLayout;
import com.mxgraph.model.mxCell;
import com.mxgraph.model.mxGraphModel;
import com.mxgraph.swing.mxGraphComponent;
import com.mxgraph.util.mxConstants;
import com.mxgraph.view.mxGraph;
import java.util.HashMap;
import org.w3c.dom.Attr;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.TypeInfo;
import org.w3c.dom.UserDataHandler;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Element;
import pdgf.core.dbSchema.Field;
import pdgf.core.dbSchema.Table;
import pdgf.core.exceptions.ActionRunPreconditionException;
import pdgf.core.exceptions.ConfigurationException;
import pdgf.plugin.Generator;

public class GeneratorDependencyGraphVisualizer {
   private static final String EDGE_STYLE = mxConstants.STYLE_EDGE + "=" + "orthogonalEdgeStyle";
   private static final String REF_EDGE_STYLE = EDGE_STYLE + ";" + mxConstants.STYLE_STROKECOLOR + "=#FF0000";
   private static final String SUB_EDGE_STYLE = EDGE_STYLE;
   private static final String FIELD_EDGE_STYLE = EDGE_STYLE + ";" + mxConstants.STYLE_STROKECOLOR + "=#76F59E";
   private static final String FIELD_GEN_STYLE = "fillColor=#76F59E";
   private static final String SUB_GEN_STYLE = null;
   private static final String REF_GEN_STYLE = null;
   protected static final String TOOLTIP = "myTooltip";

   public void visualizeTable(Table table) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      mxGraph graph = newGraph();
      graph.getModel().beginUpdate();

      try {
         String id = table.getName();
         Object tableCell = graph.insertVertex(graph.getDefaultParent(), id, id, 0.0, 0.0, 0.0, 0.0);
         graph.updateCellSize(tableCell);
         Field[] fields = table.getFields();

         for (Field field : fields) {
            Object fieldCell = this.visualizeField(field, graph);
            if (fieldCell != null) {
               graph.insertEdge(graph.getDefaultParent(), null, null, tableCell, fieldCell);
            }
         }
      } finally {
         graph.getModel().endUpdate();
      }

      this.showGraph(table.getName(), graph);
   }

   public boolean visualizeField(Table t, Field f) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      mxGraph graph = newGraph();
      graph.getModel().beginUpdate();

      try {
         Object fieldCell = this.visualizeField(f, graph);
         if (fieldCell != null) {
            String id = getIDForElement(t);
            Object tableCell = graph.insertVertex(graph.getDefaultParent(), id, t.getName(), 0.0, 0.0, 0.0, 0.0);
            graph.updateCellSize(tableCell);
            graph.insertEdge(graph.getDefaultParent(), null, null, tableCell, fieldCell, EDGE_STYLE);
         }
      } finally {
         graph.getModel().endUpdate();
      }

      this.showGraph(t.getName() + " " + f.getName(), graph);
      return true;
   }

   private Object visualizeField(Field f, mxGraph g) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      if (f != null && !f.getName().equals("FAKEFIELD")) {
         String id = getIDForElement(f);
         Object fieldCell = g.insertVertex(g.getDefaultParent(), id, f.getName(), 0.0, 0.0, 0.0, 0.0);
         g.updateCellSize(fieldCell);
         Generator rootGen = f.getGenerator();
         if (rootGen != null) {
            Object generatorCell = visualizeGenerator(rootGen, "fillColor=#76F59E", null, g);
            if (generatorCell != null) {
               g.insertEdge(g.getDefaultParent(), null, null, fieldCell, generatorCell, FIELD_EDGE_STYLE);
            }
         }

         return fieldCell;
      } else {
         return null;
      }
   }

   private static Object visualizeGenerator(Generator rootGen, String generatorCellStyle, String prefix, mxGraph graph) throws ConfigurationException, XmlException, ActionRunPreconditionException {
      if (rootGen == null) {
         return null;
      } else {
         Object parent = graph.getDefaultParent();
         String id = getIDForElement(rootGen);
         id = prefix != null ? prefix + id : id;
         mxCell thisGeneratorCell = (mxCell)((mxGraphModel)graph.getModel()).getCell(id);
         if (thisGeneratorCell != null) {
            return thisGeneratorCell;
         } else {
            String name = rootGen.getName();
            if (generatorCellStyle != null && generatorCellStyle.equals("fillColor=#76F59E")) {
               name = rootGen.getParentField().getName() + "\n" + name;
            }

            thisGeneratorCell = (mxCell)graph.insertVertex(
               parent, id, new GeneratorDependencyGraphVisualizer.FakeXMLElement(name), 0.0, 0.0, 0.0, 0.0, generatorCellStyle
            );
            addToolTip(id, thisGeneratorCell);
            graph.updateCellSize(thisGeneratorCell);
            Element[] childs = rootGen.getChildren();

            for (Element element : childs) {
               if (element instanceof Generator) {
                  mxCell subGeneratorCell = (mxCell)visualizeGenerator((Generator)element, SUB_GEN_STYLE, "" + element.getChildID(), graph);
                  if (subGeneratorCell != null) {
                     mxCell cell = (mxCell)graph.insertEdge(
                        parent,
                        "edge:" + id + "->" + subGeneratorCell.getId(),
                        new GeneratorDependencyGraphVisualizer.FakeXMLElement("sub"),
                        thisGeneratorCell,
                        subGeneratorCell,
                        SUB_EDGE_STYLE
                     );
                     addToolTip("parent of sub: " + id, cell);
                  }
               }
            }

            int refsCount = rootGen.getReferenceCount();
            if (refsCount > 0) {
               for (int i = 0; i < refsCount; i++) {
                  try {
                     Generator that = rootGen.getReference(i).getReferencedGenerator();
                     if (that != null) {
                        mxCell subGeneratorCell = (mxCell)visualizeGenerator(that, REF_GEN_STYLE, null, graph);
                        if (subGeneratorCell != null) {
                           String edgeName = rootGen.getReference(i).isIntraTupelReference() ? "iRef" : "ref";
                           mxCell cell = (mxCell)graph.insertEdge(
                              parent,
                              "edge:" + id + "->" + subGeneratorCell.getId(),
                              new GeneratorDependencyGraphVisualizer.FakeXMLElement(edgeName),
                              thisGeneratorCell,
                              subGeneratorCell,
                              REF_EDGE_STYLE
                           );
                           addToolTip("parent of ref: " + id, cell);
                        }
                     }
                  } catch (XmlException var15) {
                     var15.printStackTrace();
                  }
               }
            }

            return thisGeneratorCell;
         }
      }
   }

   public static mxGraph newGraph() {
      mxGraph graph = new mxGraph() {
         public String getToolTipForCell(Object arg0) {
            if (arg0 instanceof mxCell) {
               mxCell c = (mxCell)arg0;
               String tooltip = c.getAttribute("myTooltip");
               if (tooltip != null) {
                  return "<html>" + tooltip.replace("<", "&lt;").replace("\n", "<br>") + " <html>";
               }
            }

            return super.getToolTipForCell(arg0);
         }
      };
      graph.setAutoSizeCells(true);
      graph.setCellsResizable(true);
      graph.setMultigraph(false);
      graph.setSplitEnabled(false);
      graph.setCellsEditable(false);
      graph.setCellsCloneable(false);
      graph.setAllowDanglingEdges(false);
      graph.setAllowLoops(true);
      graph.setDisconnectOnMove(false);
      graph.setAllowNegativeCoordinates(false);
      graph.setDisconnectOnMove(false);
      graph.setCloneInvalidEdges(false);
      Object parent = graph.getDefaultParent();
      return graph;
   }

   public void showGraph(String title, mxGraph graph) {
      mxGraphComponent graphComponent = new mxGraphComponent(graph);
      graphComponent.setToolTips(true);
      mxFastOrganicLayout layout = new mxFastOrganicLayout(graph);
      mxHierarchicalLayout hirLay = new mxHierarchicalLayout(graph, 7);
      layout.setDisableEdgeStyle(false);
      hirLay.setFineTuning(true);
      hirLay.setDisableEdgeStyle(false);
      hirLay.execute(graph.getDefaultParent());
      GraphEditor bge = new GraphEditor(title, graphComponent);
      bge.createFrame(new EditorMenuBar(bge)).setVisible(true);
   }

   public static void addToolTip(String tooltipText, mxCell cell) {
      cell.setAttribute("myTooltip", tooltipText);
   }

   private static String getIDForElement(Element rootGen) {
      String id = rootGen.getNodeInfo();
      return id.replace("><", ">\n<");
   }

   private static class FakeXMLElement implements org.w3c.dom.Element {
      HashMap<String, String> attr = new HashMap<>();
      String name;

      @Override
      public String toString() {
         return this.name;
      }

      public FakeXMLElement(String name) {
         this.name = name;
      }

      @Override
      public String getNodeName() {
         return this.name;
      }

      @Override
      public String getNodeValue() throws DOMException {
         return this.name;
      }

      @Override
      public void setNodeValue(String nodeValue) throws DOMException {
         this.name = nodeValue;
      }

      @Override
      public short getNodeType() {
         return 0;
      }

      @Override
      public Node getParentNode() {
         return null;
      }

      @Override
      public NodeList getChildNodes() {
         return null;
      }

      @Override
      public Node getFirstChild() {
         return null;
      }

      @Override
      public Node getLastChild() {
         return null;
      }

      @Override
      public Node getPreviousSibling() {
         return null;
      }

      @Override
      public Node getNextSibling() {
         return null;
      }

      @Override
      public NamedNodeMap getAttributes() {
         return null;
      }

      @Override
      public Document getOwnerDocument() {
         return null;
      }

      @Override
      public Node insertBefore(Node newChild, Node refChild) throws DOMException {
         return null;
      }

      @Override
      public Node replaceChild(Node newChild, Node oldChild) throws DOMException {
         return null;
      }

      @Override
      public Node removeChild(Node oldChild) throws DOMException {
         return null;
      }

      @Override
      public Node appendChild(Node newChild) throws DOMException {
         return null;
      }

      @Override
      public boolean hasChildNodes() {
         return false;
      }

      @Override
      public Node cloneNode(boolean deep) {
         return null;
      }

      @Override
      public void normalize() {
      }

      @Override
      public boolean isSupported(String feature, String version) {
         return false;
      }

      @Override
      public String getNamespaceURI() {
         return null;
      }

      @Override
      public String getPrefix() {
         return null;
      }

      @Override
      public void setPrefix(String prefix) throws DOMException {
      }

      @Override
      public String getLocalName() {
         return null;
      }

      @Override
      public boolean hasAttributes() {
         return !this.attr.isEmpty();
      }

      @Override
      public String getBaseURI() {
         return null;
      }

      @Override
      public short compareDocumentPosition(Node other) throws DOMException {
         return 0;
      }

      @Override
      public String getTextContent() throws DOMException {
         return null;
      }

      @Override
      public void setTextContent(String textContent) throws DOMException {
      }

      @Override
      public boolean isSameNode(Node other) {
         return false;
      }

      @Override
      public String lookupPrefix(String namespaceURI) {
         return null;
      }

      @Override
      public boolean isDefaultNamespace(String namespaceURI) {
         return false;
      }

      @Override
      public String lookupNamespaceURI(String prefix) {
         return null;
      }

      @Override
      public boolean isEqualNode(Node arg) {
         return false;
      }

      @Override
      public Object getFeature(String feature, String version) {
         return null;
      }

      @Override
      public Object setUserData(String key, Object data, UserDataHandler handler) {
         return null;
      }

      @Override
      public Object getUserData(String key) {
         return null;
      }

      @Override
      public String getTagName() {
         return null;
      }

      @Override
      public String getAttribute(String name) {
         return this.attr.get(name);
      }

      @Override
      public void setAttribute(String name, String value) throws DOMException {
         this.attr.put(name, value);
      }

      @Override
      public void removeAttribute(String name) throws DOMException {
         this.attr.remove(name);
      }

      @Override
      public Attr getAttributeNode(String name) {
         return null;
      }

      @Override
      public Attr setAttributeNode(Attr newAttr) throws DOMException {
         return null;
      }

      @Override
      public Attr removeAttributeNode(Attr oldAttr) throws DOMException {
         return null;
      }

      @Override
      public NodeList getElementsByTagName(String name) {
         return null;
      }

      @Override
      public String getAttributeNS(String namespaceURI, String localName) throws DOMException {
         return null;
      }

      @Override
      public void setAttributeNS(String namespaceURI, String qualifiedName, String value) throws DOMException {
      }

      @Override
      public void removeAttributeNS(String namespaceURI, String localName) throws DOMException {
      }

      @Override
      public Attr getAttributeNodeNS(String namespaceURI, String localName) throws DOMException {
         return null;
      }

      @Override
      public Attr setAttributeNodeNS(Attr newAttr) throws DOMException {
         return null;
      }

      @Override
      public NodeList getElementsByTagNameNS(String namespaceURI, String localName) throws DOMException {
         return null;
      }

      @Override
      public boolean hasAttribute(String name) {
         return this.attr.containsKey(name);
      }

      @Override
      public boolean hasAttributeNS(String namespaceURI, String localName) throws DOMException {
         return false;
      }

      @Override
      public TypeInfo getSchemaTypeInfo() {
         return null;
      }

      @Override
      public void setIdAttribute(String name, boolean isId) throws DOMException {
      }

      @Override
      public void setIdAttributeNS(String namespaceURI, String localName, boolean isId) throws DOMException {
      }

      @Override
      public void setIdAttributeNode(Attr idAttr, boolean isId) throws DOMException {
      }
   }
}
