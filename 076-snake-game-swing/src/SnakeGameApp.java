// 076-SnakeGameApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the snake game window.

import snake.HighScores;
import ui.GamePanel;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.nio.file.Path;

public class SnakeGameApp {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("076 - Snake");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(new GamePanel(new HighScores(Path.of("snake-scores.txt"))));
            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
