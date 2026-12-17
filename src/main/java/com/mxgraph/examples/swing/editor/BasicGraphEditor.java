package com.mxgraph.examples.swing.editor;

import com.mxgraph.swing.mxGraphComponent;
import javax.swing.JFrame;
import javax.swing.JMenuBar;
import javax.swing.JPanel;

/**
 * Compile stand-in for the JGraphX examples classes. The graph API itself comes from jgraphx.
 */
public class BasicGraphEditor extends JPanel {
    public BasicGraphEditor(String appTitle, mxGraphComponent component) {
        this.add(component);
    }

    public JFrame createFrame(JMenuBar menuBar) {
        JFrame frame = new JFrame();
        frame.setJMenuBar(menuBar);
        frame.setContentPane(this);
        return frame;
    }
}
