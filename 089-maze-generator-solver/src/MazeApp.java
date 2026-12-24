// 089-MazeApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the maze window.

import ui.MazeFrame;

import javax.swing.SwingUtilities;

public class MazeApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MazeFrame().setVisible(true));
    }
}
