// 141-ChessApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the window.

import ui.ChessFrame;

import javax.swing.SwingUtilities;

public class ChessApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ChessFrame().setVisible(true));
    }
}
