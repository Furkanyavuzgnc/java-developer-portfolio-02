// 141-ChessFrame.java
// Author: Furkan Yavuz Genç
// Description: The window. The computer thinks in its own thread.

package ui;

import chess.Board;
import chess.GameState;
import chess.Move;
import chess.Notation;
import engine.ChessEngine;
import engine.ChessEngine.Result;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

public class ChessFrame extends JFrame {

    private enum Level {
        BEGINNER("Beginner", 1, 500),
        EASY("Easy", 3, 1_000),
        MEDIUM("Medium", 5, 2_000),
        STRONG("Strong", 30, 4_000);

        private final String text;
        private final int depth;
        private final int millis;

        Level(String text, int depth, int millis) {
            this.text = text;
            this.depth = depth;
            this.millis = millis;
        }

        @Override
        public String toString() {
            return text;
        }
    }

    private final BoardPanel panel = new BoardPanel(this::userMoves);
    private final JTextArea moveList = new JTextArea(18, 16);
    private final JLabel status = new JLabel(" ");
    private final JLabel thinking = new JLabel(" ");
    private final JComboBox<Level> level = new JComboBox<>(Level.values());

    private Board board = new Board();
    private final List<String> moves = new ArrayList<>();
    private int userSide = 1;

    // The current search, or null. Results of an old search are ignored.
    private ChessEngine engine;

    public ChessFrame() {

        super("141 - Chess");
        level.setSelectedItem(Level.MEDIUM);

        JButton white = new JButton("New game as White");
        white.addActionListener(_ -> newGame(1));
        JButton black = new JButton("New game as Black");
        black.addActionListener(_ -> newGame(-1));
        JButton undo = new JButton("Take back");
        undo.addActionListener(_ -> takeBack());

        JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 6));
        buttons.add(level);
        buttons.add(white);
        buttons.add(black);
        buttons.add(undo);
        buttons.add(status);
        buttons.add(thinking);

        moveList.setEditable(false);
        JPanel right = new JPanel(new BorderLayout(0, 10));
        // A fixed width: long messages must not make the board smaller.
        right.setPreferredSize(new Dimension(290, 0));
        right.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        right.add(buttons, BorderLayout.NORTH);
        right.add(new JScrollPane(moveList), BorderLayout.CENTER);

        add(panel, BorderLayout.CENTER);
        add(right, BorderLayout.EAST);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);
        pack();
        setLocationRelativeTo(null);
        update();
    }

    private void newGame(int side) {
        stopThinking();
        userSide = side;
        board = new Board();
        moves.clear();
        panel.setFlipped(side < 0);
        next();
    }

    private void stopThinking() {
        if (engine != null) {
            engine.cancel();
            engine = null;
        }
        thinking.setText(" ");
    }

    // Takes back the last move of the user and the answer to it.
    private void takeBack() {
        stopThinking();
        int count = board.side() == userSide ? 2 : 1;
        if (moves.size() >= count) {
            for (int i = 0; i < count; i++) {
                board.undo();
                moves.removeLast();
            }
        }
        next();
    }

    private void userMoves(int move) {
        make(move);
        next();
    }

    private void make(int move) {
        moves.add(Notation.of(board, move));
        board.make(move);
    }

    private void next() {
        update();
        if (GameState.of(board) == GameState.RUNNING && board.side() != userSide) {
            think();
        }
    }

    private void think() {

        Level selected = (Level) level.getSelectedItem();
        ChessEngine current = new ChessEngine();
        Board copy = new Board(board);
        engine = current;
        thinking.setText("Thinking...");

        new SwingWorker<Result, Void>() {

            @Override
            protected Result doInBackground() {
                return current.findMove(copy, selected.depth, selected.millis);
            }

            @Override
            protected void done() {
                if (engine != current) {
                    // The user has started a new game or taken back a move.
                    return;
                }
                engine = null;
                try {
                    Result result = get();
                    make(result.move());
                    update();
                    thinking.setText(describe(result));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    thinking.setText("Error: " + e.getCause());
                }
            }
        }.execute();
    }

    private static String describe(Result result) {
        String value = result.mateIn() == 0 ? String.format(Locale.ROOT, "%+.2f", result.score() / 100.0)
                : (result.mateIn() > 0 ? "mate in " : "loses in ") + Math.abs(result.mateIn());
        return String.format(Locale.ROOT, "Depth %d, %,d positions, %s", result.depth(), result.positions(), value);
    }

    private void update() {

        GameState state = GameState.of(board);
        panel.show(board, state == GameState.RUNNING && board.side() == userSide);

        String side = board.side() == 1 ? "White" : "Black";
        status.setText(switch (state) {
            case RUNNING -> side + " to move" + (board.isCheck() ? " (check)" : "");
            case CHECKMATE -> "Checkmate, " + (board.side() == 1 ? "Black" : "White") + " wins!";
            default -> state.text();
        });

        StringBuilder text = new StringBuilder();
        for (int i = 0; i < moves.size(); i++) {
            text.append(i % 2 == 0 ? String.format("%3d. %-8s", i / 2 + 1, moves.get(i)) : moves.get(i) + "\n");
        }
        moveList.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        moveList.setText(text.toString());
    }
}
