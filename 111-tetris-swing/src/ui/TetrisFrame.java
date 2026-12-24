// 111-TetrisFrame.java
// Author: Furkan Yavuz Genç
// Description: The window, the keyboard and the clock of the game.

package ui;

import tetris.Game;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Random;

public class TetrisFrame extends JFrame {

    private final GamePanel panel = new GamePanel();
    private final Timer timer = new Timer(800, _ -> step());

    private Game game;
    private boolean paused;

    public TetrisFrame() {

        super("111 - Tetris");

        add(panel, BorderLayout.CENTER);
        add(new JLabel("Arrows: move, turn, down   Z: turn left   Space: drop   C: hold   P: pause",
                JLabel.CENTER), BorderLayout.SOUTH);

        bind("LEFT", () -> game.moveLeft());
        bind("RIGHT", () -> game.moveRight());
        bind("UP", () -> game.rotate(true));
        bind("Z", () -> game.rotate(false));
        bind("DOWN", () -> game.softDrop());
        bind("C", () -> game.hold());
        bind("SPACE", () -> {
            game.hardDrop();
            // The next piece gets the full time for its first step.
            timer.restart();
        });

        bindAlways("P", () -> setPaused(!paused));
        bindAlways("ENTER", () -> {
            if (game.isOver()) {
                newGame();
            }
        });

        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent event) {
                setPaused(true);
            }
        });

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        newGame();
    }

    // Keys that only work while the game is running.
    private void bind(String key, Runnable action) {
        bindAlways(key, () -> {
            if (!paused && !game.isOver()) {
                action.run();
                refresh();
            }
        });
    }

    private void bindAlways(String key, Runnable action) {
        panel.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        panel.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void newGame() {
        game = new Game(new Random());
        paused = false;
        timer.start();
        refresh();
    }

    private void setPaused(boolean value) {
        if (!game.isOver()) {
            paused = value;
            refresh();
        }
    }

    private void step() {
        if (!paused) {
            game.tick();
            refresh();
        }
    }

    private void refresh() {

        if (game.isOver()) {
            timer.stop();
        }

        timer.setDelay(game.delayMillis());
        panel.show(game, paused);
    }
}
