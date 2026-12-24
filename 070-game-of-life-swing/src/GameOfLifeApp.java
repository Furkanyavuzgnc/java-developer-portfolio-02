// 070-GameOfLifeApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the Game of Life window.

import ui.LifeFrame;

import javax.swing.SwingUtilities;

public class GameOfLifeApp {

    public static void main(String[] args) {

        // Swing components must be created on the event dispatch thread.
        SwingUtilities.invokeLater(() -> new LifeFrame().setVisible(true));
    }
}
