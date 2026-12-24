// 103-AvlVisualizerApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the window.

import ui.AvlFrame;

import javax.swing.SwingUtilities;

public class AvlVisualizerApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AvlFrame().setVisible(true));
    }
}
