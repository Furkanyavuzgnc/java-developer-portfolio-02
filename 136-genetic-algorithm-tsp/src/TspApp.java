// 136-TspApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the window.

import ui.TspFrame;

import javax.swing.SwingUtilities;

public class TspApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TspFrame().setVisible(true));
    }
}
