// 111-TetrisApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the game window.

import ui.TetrisFrame;

import javax.swing.SwingUtilities;

public class TetrisApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new TetrisFrame().setVisible(true));
    }
}
