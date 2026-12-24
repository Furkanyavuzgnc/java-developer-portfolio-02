// 086-MinesweeperFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with the level selection, the mine counter, the
// timer and the best times.

package ui;

import minesweeper.Level;
import minesweeper.Minefield;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.Random;
import java.util.prefs.Preferences;

public class MinesweeperFrame extends JFrame {

    private final JComboBox<Level> levelBox = new JComboBox<>(Level.values());
    private final JLabel status = new JLabel();
    private final Timer timer = new Timer(1000, _ -> tick());

    // Preferences are saved by Java for the current user, no file is needed.
    private final Preferences bestTimes = Preferences.userRoot().node("java-portfolio/minesweeper");

    private Minefield minefield = createMinefield();
    private final FieldPanel panel = new FieldPanel(minefield, this::afterMove);
    private int seconds;

    public MinesweeperFrame() {

        super("086 - Minesweeper");

        JButton newGame = new JButton("New game");
        newGame.addActionListener(_ -> startGame());
        levelBox.addActionListener(_ -> startGame());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(levelBox);
        top.add(newGame);

        JPanel center = new JPanel();
        center.add(panel);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(status);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        updateStatus();
        pack();
        setLocationRelativeTo(null);
    }

    private Minefield createMinefield() {
        return new Minefield((Level) levelBox.getSelectedItem(), new Random());
    }

    private void startGame() {

        timer.stop();
        seconds = 0;
        minefield = createMinefield();
        panel.setMinefield(minefield);
        updateStatus();
        pack();
    }

    private void afterMove() {

        if (minefield.state() == Minefield.State.RUNNING && !timer.isRunning()) {
            timer.start();
        }

        if (minefield.isOver()) {

            // The timer still runs only for the move that ended the game.
            boolean justFinished = timer.isRunning();
            timer.stop();

            if (justFinished && minefield.state() == Minefield.State.WON) {
                saveBestTime();
            }
        }

        updateStatus();
    }

    private void tick() {
        seconds++;
        updateStatus();
    }

    private void saveBestTime() {

        String key = minefield.level().name();

        if (seconds < bestTimes.getInt(key, Integer.MAX_VALUE)) {
            bestTimes.putInt(key, seconds);
        }
    }

    private void updateStatus() {

        int best = bestTimes.getInt(minefield.level().name(), -1);

        String text = switch (minefield.state()) {
            case READY -> "Left click opens a field, right click sets a flag.";
            case RUNNING -> "Mines: " + minefield.remainingMines() + "   Time: " + seconds + " s";
            case WON -> "You won in " + seconds + " s!";
            case LOST -> "Boom! You lost after " + seconds + " s.";
        };

        status.setText(text + (best >= 0 ? "   Best: " + best + " s" : ""));
    }
}
