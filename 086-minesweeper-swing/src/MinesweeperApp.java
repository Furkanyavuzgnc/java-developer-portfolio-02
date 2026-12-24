// 086-MinesweeperApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the minesweeper window.

import ui.MinesweeperFrame;

import javax.swing.SwingUtilities;

public class MinesweeperApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MinesweeperFrame().setVisible(true));
    }
}
