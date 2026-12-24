// 150-RaftApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the window.

import ui.RaftFrame;

import javax.swing.SwingUtilities;

public class RaftApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new RaftFrame().setVisible(true));
    }
}
