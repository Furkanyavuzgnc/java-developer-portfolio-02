// 125-BoidsApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the window.

import ui.BoidsFrame;

import javax.swing.SwingUtilities;

public class BoidsApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new BoidsFrame().setVisible(true));
    }
}
