// 141-BoardPanel.java
// Author: Furkan Yavuz Genç
// Description: Draws the board and handles clicks.

package ui;

import chess.Board;
import chess.Move;
import chess.MoveGenerator;
import chess.Piece;

import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.Arrays;
import java.util.function.IntConsumer;

class BoardPanel extends JPanel {

    private static final int SIZE = 72;
    private static final Color LIGHT = new Color(238, 219, 190);
    private static final Color DARK = new Color(176, 132, 98);
    private static final Color LAST_MOVE = new Color(205, 205, 80, 130);
    private static final Color SELECTED = new Color(90, 150, 90, 170);
    private static final Color CHECK = new Color(220, 60, 50, 170);

    // The filled symbols of Unicode, colored by the program itself
    private static final String SYMBOLS = " \u265F\u265E\u265D\u265C\u265B\u265A";

    private final IntConsumer moveListener;
    private Board board = new Board();
    private boolean flipped;
    private boolean active;
    private int selected = -1;

    BoardPanel(IntConsumer moveListener) {
        this.moveListener = moveListener;
        setPreferredSize(new Dimension(8 * SIZE, 8 * SIZE));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (active && event.getX() < 8 * SIZE && event.getY() < 8 * SIZE) {
                    click(squareAt(event.getX() / SIZE, event.getY() / SIZE));
                }
            }
        });
    }

    // active: the user may move now
    void show(Board newBoard, boolean isActive) {
        board = newBoard;
        active = isActive;
        selected = -1;
        repaint();
    }

    void setFlipped(boolean value) {
        flipped = value;
        repaint();
    }

    private int squareAt(int column, int row) {
        return flipped ? row * 8 + 7 - column : (7 - row) * 8 + column;
    }

    private void click(int square) {

        int[] moves = selected < 0 ? new int[0] : Arrays.stream(MoveGenerator.legalMoves(board))
                .filter(move -> Move.from(move) == selected && Move.to(move) == square).toArray();

        if (moves.length > 0) {
            // Several moves to the same square: a pawn can choose a new piece.
            int move = moves.length == 1 ? moves[0] : choosePromotion(moves);
            selected = -1;
            if (move != Move.NONE) {
                moveListener.accept(move);
            }
        } else {
            boolean own = board.piece(square) * board.side() > 0;
            selected = own && square != selected ? square : -1;
        }

        repaint();
    }

    private int choosePromotion(int[] moves) {
        String[] names = {"Queen", "Rook", "Bishop", "Knight"};
        int choice = JOptionPane.showOptionDialog(this, "Choose the new piece:", "Promotion",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
        return choice < 0 ? Move.NONE : moves[choice];
    }

    @Override
    protected void paintComponent(Graphics graphics) {

        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int[] targets = selected < 0 ? new int[0] : Arrays.stream(MoveGenerator.legalMoves(board))
                .filter(move -> Move.from(move) == selected).map(Move::to).distinct().toArray();
        int last = board.lastMove();
        int king = board.isCheck() ? board.king(board.side()) : -1;

        for (int row = 0; row < 8; row++) {
            for (int column = 0; column < 8; column++) {

                int square = squareAt(column, row);
                int x = column * SIZE;
                int y = row * SIZE;

                g.setColor((row + column) % 2 == 0 ? LIGHT : DARK);
                g.fillRect(x, y, SIZE, SIZE);

                if (last != Move.NONE && (square == Move.from(last) || square == Move.to(last))) {
                    fill(g, x, y, LAST_MOVE);
                }
                if (square == king) {
                    fill(g, x, y, CHECK);
                }
                if (square == selected) {
                    fill(g, x, y, SELECTED);
                }

                drawLabels(g, square, column, row);
                drawPiece(g, board.piece(square), x, y);

                if (Arrays.stream(targets).anyMatch(target -> target == square)) {
                    g.setColor(SELECTED);
                    int dot = board.piece(square) == 0 ? 20 : 28;
                    g.fillOval(x + (SIZE - dot) / 2, y + (SIZE - dot) / 2, dot, dot);
                }
            }
        }
    }

    private static void fill(Graphics2D g, int x, int y, Color color) {
        g.setColor(color);
        g.fillRect(x, y, SIZE, SIZE);
    }

    private static void drawLabels(Graphics2D g, int square, int column, int row) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor((row + column) % 2 == 0 ? DARK : LIGHT);
        if (column == 0) {
            g.drawString(String.valueOf(square / 8 + 1), 3, row * SIZE + 13);
        }
        if (row == 7) {
            g.drawString(String.valueOf((char) ('a' + square % 8)), (column + 1) * SIZE - 10, 8 * SIZE - 4);
        }
    }

    // The outline of the symbol is used as a shape. This way, it can be
    // centered exactly and drawn with two colors.
    private static void drawPiece(Graphics2D g, int piece, int x, int y) {

        if (piece == Piece.EMPTY) {
            return;
        }

        String symbol = String.valueOf(SYMBOLS.charAt(Math.abs(piece)));
        Font font = new Font(Font.SERIF, Font.PLAIN, 58);
        Shape shape = font.createGlyphVector(g.getFontRenderContext(), symbol).getOutline();
        Rectangle2D bounds = shape.getBounds2D();
        Shape centered = AffineTransform.getTranslateInstance(x + SIZE / 2.0 - bounds.getCenterX(),
                y + SIZE / 2.0 - bounds.getCenterY()).createTransformedShape(shape);

        g.setColor(piece > 0 ? new Color(252, 250, 245) : new Color(45, 40, 40));
        g.fill(centered);
        g.setStroke(new BasicStroke(1.3f));
        g.setColor(piece > 0 ? new Color(60, 50, 45) : new Color(20, 18, 18));
        g.draw(centered);
    }
}
