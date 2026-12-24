// 076-GamePanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the game, reads the keyboard and moves the snake with a
// timer.

package ui;

import snake.Cell;
import snake.Direction;
import snake.HighScores;
import snake.SnakeGame;

import javax.swing.AbstractAction;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.util.List;
import java.util.Random;

public class GamePanel extends JPanel {

    private static final int CELL = 24;
    private static final int HEADER = 40;

    private static final Color BACKGROUND = new Color(24, 32, 28);
    private static final Color BOARD = new Color(33, 45, 39);
    private static final Color SNAKE = new Color(120, 200, 90);
    private static final Color HEAD = new Color(180, 240, 130);
    private static final Color FOOD = new Color(230, 80, 70);
    private static final Color WALL = new Color(120, 120, 130);

    private enum State {
        READY, RUNNING, PAUSED, OVER
    }

    private final HighScores highScores;
    private final Timer timer = new Timer(150, _ -> tick());

    private SnakeGame game = new SnakeGame(new Random());
    private State state = State.READY;

    public GamePanel(HighScores highScores) {

        this.highScores = highScores;

        setPreferredSize(new Dimension(SnakeGame.WIDTH * CELL, SnakeGame.HEIGHT * CELL + HEADER));
        setBackground(BACKGROUND);

        bindTurn(Direction.UP, "UP", "W");
        bindTurn(Direction.DOWN, "DOWN", "S");
        bindTurn(Direction.LEFT, "LEFT", "A");
        bindTurn(Direction.RIGHT, "RIGHT", "D");
        bind("SPACE", this::pressSpace);
    }

    private void bindTurn(Direction direction, String... keys) {
        for (String key : keys) {
            bind(key, () -> game.turn(direction));
        }
    }

    // Key bindings work without clicking on the panel first.
    private void bind(String key, Runnable action) {

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private void pressSpace() {

        switch (state) {
            case READY, PAUSED -> {
                state = State.RUNNING;
                timer.start();
            }
            case RUNNING -> {
                state = State.PAUSED;
                timer.stop();
            }
            case OVER -> {
                game = new SnakeGame(new Random());
                state = State.RUNNING;
                timer.setDelay(game.delay());
                timer.start();
            }
        }

        repaint();
    }

    private void tick() {

        game.move();
        timer.setDelay(game.delay());

        if (game.isOver()) {
            timer.stop();
            state = State.OVER;
            repaint();
            saveHighScore();
        }

        repaint();
    }

    private void saveHighScore() {

        if (highScores.isHighScore(game.score())) {

            String name = JOptionPane.showInputDialog(this,
                    "New high score: " + game.score() + "\nYour name:", "Player");

            // The dialog returns null when it was cancelled.
            if (name != null) {
                highScores.add(name, game.score());
            }
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.drawString("Score: " + game.score() + "     Level: " + game.level()
                + "     Length: " + game.body().size(), 12, 26);

        // From here on, y = 0 is the first row of the board.
        g.translate(0, HEADER);
        g.setColor(BOARD);
        g.fillRect(0, 0, getWidth(), SnakeGame.HEIGHT * CELL);

        g.setColor(WALL);
        for (Cell wall : game.walls()) {
            g.fillRect(wall.x() * CELL + 1, wall.y() * CELL + 1, CELL - 2, CELL - 2);
        }

        g.setColor(FOOD);
        g.fillOval(game.food().x() * CELL + 3, game.food().y() * CELL + 3, CELL - 6, CELL - 6);

        List<Cell> body = game.body();
        for (int i = body.size() - 1; i >= 0; i--) {
            g.setColor(i == 0 ? HEAD : SNAKE);
            g.fillRoundRect(body.get(i).x() * CELL + 1, body.get(i).y() * CELL + 1, CELL - 2, CELL - 2, 10, 10);
        }

        switch (state) {
            case READY -> drawMessage(g, "Press SPACE to start", "Arrow keys or WASD to move");
            case PAUSED -> drawMessage(g, "Paused", "Press SPACE to continue");
            case OVER -> drawGameOver(g);
            case RUNNING -> { }
        }
    }

    private void drawGameOver(Graphics2D g) {

        String[] lines = new String[highScores.entries().size() + 2];
        lines[0] = "Game over! Press SPACE to play again";
        lines[1] = highScores.entries().isEmpty() ? "" : "Best scores:";

        for (int i = 2; i < lines.length; i++) {
            HighScores.Entry entry = highScores.entries().get(i - 2);
            lines[i] = (i - 1) + ". " + entry.name() + "  " + entry.score();
        }

        drawMessage(g, lines);
    }

    // Draw centered lines on a dark, transparent background.
    private void drawMessage(Graphics2D g, String... lines) {

        int boardHeight = SnakeGame.HEIGHT * CELL;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, getWidth(), boardHeight);
        g.setColor(Color.WHITE);

        int y = boardHeight / 2 - lines.length * 14;

        for (int i = 0; i < lines.length; i++) {
            g.setFont(new Font(Font.SANS_SERIF, i == 0 ? Font.BOLD : Font.PLAIN, i == 0 ? 24 : 17));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(lines[i], (getWidth() - metrics.stringWidth(lines[i])) / 2, y);
            y += 30;
        }
    }
}
