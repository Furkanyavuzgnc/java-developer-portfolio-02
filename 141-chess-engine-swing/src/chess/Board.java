// 141-Board.java
// Author: Furkan Yavuz Genç
// Description: A position with all information that the rules need. Moves
// can be made and taken back.

package chess;

import java.util.Arrays;

public final class Board {

    public static final String START = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    static final int WHITE_SHORT = 1;
    static final int WHITE_LONG = 2;
    static final int BLACK_SHORT = 4;
    static final int BLACK_LONG = 8;

    // If a piece leaves or reaches one of these squares, some castling rights
    // are lost. This also covers captured rooks.
    private static final int[] RIGHTS_KEPT = new int[64];

    static {
        Arrays.fill(RIGHTS_KEPT, 15);
        RIGHTS_KEPT[0] = ~WHITE_LONG;
        RIGHTS_KEPT[4] = ~(WHITE_SHORT | WHITE_LONG);
        RIGHTS_KEPT[7] = ~WHITE_SHORT;
        RIGHTS_KEPT[56] = ~BLACK_LONG;
        RIGHTS_KEPT[60] = ~(BLACK_SHORT | BLACK_LONG);
        RIGHTS_KEPT[63] = ~BLACK_SHORT;
    }

    private final int[] squares = new int[64];

    // 1 = White, -1 = Black. Multiplied with a piece, own pieces are positive.
    private int side = 1;
    private int castling;

    // The square behind a pawn that has just moved two steps, or -1
    private int enPassant = -1;

    // Moves without a capture or a pawn move, for the 50-move rule
    private int quietMoves;
    private int whiteKing;
    private int blackKing;
    private long hash;

    // Everything that cannot be calculated backwards. The hashes are also used
    // to find repetitions.
    private int moveCount;
    private final int firstMoveNumber;
    private long[] hashes = new long[256];
    private int[] moves = new int[256];
    private int[] captured = new int[256];
    private int[] states = new int[256];

    public Board() {
        this(START);
    }

    // The usual text format for positions (Forsyth-Edwards Notation)
    public Board(String fen) {

        String[] parts = fen.trim().split("\\s+");
        String[] rows = parts[0].split("/");

        if (parts.length < 4 || rows.length != 8 || !parts[1].matches("[wb]")) {
            throw new IllegalArgumentException("This is not a valid position: " + fen);
        }

        for (int row = 0; row < 8; row++) {
            int file = 0;
            for (char c : rows[row].toCharArray()) {
                if (c >= '1' && c <= '8') {
                    file += c - '0';
                } else if (file < 8) {
                    squares[(7 - row) * 8 + file++] = Piece.fromLetter(c);
                }
            }
            if (file != 8) {
                throw new IllegalArgumentException("A row needs 8 squares: " + rows[row]);
            }
        }

        side = parts[1].equals("w") ? 1 : -1;
        whiteKing = findKing(1);
        blackKing = findKing(-1);

        // Only rights that fit to the position, otherwise a missing rook could
        // be moved.
        castling = right(parts[2], 'K', WHITE_SHORT, 4, 7, 1) | right(parts[2], 'Q', WHITE_LONG, 4, 0, 1)
                | right(parts[2], 'k', BLACK_SHORT, 60, 63, -1) | right(parts[2], 'q', BLACK_LONG, 60, 56, -1);

        if (parts[3].matches("[a-h][36]")) {
            int square = parts[3].charAt(0) - 'a' + (parts[3].charAt(1) - '1') * 8;
            enPassant = canCaptureEnPassant(square, side) ? square : -1;
        }

        quietMoves = parts.length > 4 ? Integer.parseInt(parts[4]) : 0;
        firstMoveNumber = 2 * (parts.length > 5 ? Integer.parseInt(parts[5]) : 1) - (side == 1 ? 2 : 1);
        hash = calculateHash();
    }

    // A copy for the thread of the computer player, including the history.
    public Board(Board other) {
        System.arraycopy(other.squares, 0, squares, 0, 64);
        side = other.side;
        castling = other.castling;
        enPassant = other.enPassant;
        quietMoves = other.quietMoves;
        whiteKing = other.whiteKing;
        blackKing = other.blackKing;
        hash = other.hash;
        moveCount = other.moveCount;
        firstMoveNumber = other.firstMoveNumber;
        hashes = other.hashes.clone();
        moves = other.moves.clone();
        captured = other.captured.clone();
        states = other.states.clone();
    }

    private int right(String text, char letter, int right, int king, int rook, int color) {
        return text.indexOf(letter) >= 0 && squares[king] == color * Piece.KING
                && squares[rook] == color * Piece.ROOK ? right : 0;
    }

    private int findKing(int color) {
        int found = -1;
        for (int i = 0; i < 64; i++) {
            if (squares[i] == color * Piece.KING) {
                if (found >= 0) {
                    throw new IllegalArgumentException("There are two kings of the same color.");
                }
                found = i;
            }
        }
        if (found < 0) {
            throw new IllegalArgumentException("A king is missing.");
        }
        return found;
    }

    // Is there a pawn of this color that could capture on this square?
    private boolean canCaptureEnPassant(int square, int color) {
        int file = square % 8;
        int behind = square - 8 * color;
        return file > 0 && squares[behind - 1] == color * Piece.PAWN
                || file < 7 && squares[behind + 1] == color * Piece.PAWN;
    }

    long calculateHash() {
        long result = Zobrist.CASTLING[castling] ^ (side == 1 ? 0 : Zobrist.BLACK_TO_MOVE)
                ^ (enPassant < 0 ? 0 : Zobrist.EN_PASSANT[enPassant % 8]);
        for (int i = 0; i < 64; i++) {
            if (squares[i] != 0) {
                result ^= Zobrist.PIECES[squares[i] + 6][i];
            }
        }
        return result;
    }

    // ----- Making moves -----

    private void put(int square, int piece) {
        int old = squares[square];
        if (old != 0) {
            hash ^= Zobrist.PIECES[old + 6][square];
        }
        if (piece != 0) {
            hash ^= Zobrist.PIECES[piece + 6][square];
        }
        squares[square] = piece;
        if (piece == Piece.KING) {
            whiteKing = square;
        } else if (piece == -Piece.KING) {
            blackKing = square;
        }
    }

    // The move must come from the MoveGenerator.
    public void make(int move) {

        int from = Move.from(move);
        int to = Move.to(move);
        int piece = squares[from];
        int type = Math.abs(piece);

        if (moveCount == hashes.length) {
            hashes = Arrays.copyOf(hashes, 2 * moveCount);
            moves = Arrays.copyOf(moves, 2 * moveCount);
            captured = Arrays.copyOf(captured, 2 * moveCount);
            states = Arrays.copyOf(states, 2 * moveCount);
        }

        hashes[moveCount] = hash;
        moves[moveCount] = move;
        captured[moveCount] = squares[to];
        states[moveCount] = castling | enPassant + 1 << 4 | quietMoves << 11;
        moveCount++;

        hash ^= Zobrist.CASTLING[castling] ^ (enPassant < 0 ? 0 : Zobrist.EN_PASSANT[enPassant % 8]);
        quietMoves = type == Piece.PAWN || squares[to] != 0 ? 0 : quietMoves + 1;

        put(from, Piece.EMPTY);
        put(to, Move.promotion(move) == 0 ? piece : side * Move.promotion(move));

        if (type == Piece.PAWN && to == enPassant) {
            put(to - 8 * side, Piece.EMPTY);
        }
        if (type == Piece.KING && Math.abs(to - from) == 2) {
            // Castling: the rook jumps over the king.
            put(to > from ? from + 3 : from - 4, Piece.EMPTY);
            put((from + to) / 2, side * Piece.ROOK);
        }

        castling &= RIGHTS_KEPT[from] & RIGHTS_KEPT[to];
        side = -side;
        enPassant = type == Piece.PAWN && Math.abs(to - from) == 16 && canCaptureEnPassant((from + to) / 2, side)
                ? (from + to) / 2 : -1;
        hash ^= Zobrist.CASTLING[castling] ^ (enPassant < 0 ? 0 : Zobrist.EN_PASSANT[enPassant % 8])
                ^ Zobrist.BLACK_TO_MOVE;
    }

    public void undo() {

        moveCount--;
        int move = moves[moveCount];
        int from = Move.from(move);
        int to = Move.to(move);
        side = -side;
        int state = states[moveCount];
        castling = state & 15;
        enPassant = (state >> 4 & 127) - 1;
        quietMoves = state >> 11;

        int piece = Move.promotion(move) == 0 ? squares[to] : side * Piece.PAWN;
        put(from, piece);
        put(to, captured[moveCount]);

        if (Math.abs(piece) == Piece.PAWN && to == enPassant) {
            put(to - 8 * side, -side * Piece.PAWN);
        }
        if (Math.abs(piece) == Piece.KING && Math.abs(to - from) == 2) {
            put((from + to) / 2, Piece.EMPTY);
            put(to > from ? from + 3 : from - 4, side * Piece.ROOK);
        }

        hash = hashes[moveCount];
    }

    // How often did this position already exist in the game?
    public int repetitions() {
        int count = 0;
        // Positions before a capture or a pawn move can never come back.
        for (int i = moveCount - 2; i >= 0 && i >= moveCount - quietMoves; i -= 2) {
            if (hashes[i] == hash) {
                count++;
            }
        }
        return count;
    }

    // ----- Information -----

    public int piece(int square) {
        return squares[square];
    }

    public int side() {
        return side;
    }

    int castling() {
        return castling;
    }

    int enPassant() {
        return enPassant;
    }

    public int quietMoves() {
        return quietMoves;
    }

    public long hash() {
        return hash;
    }

    public int king(int color) {
        return color == 1 ? whiteKing : blackKing;
    }

    public int moveCount() {
        return moveCount;
    }

    public int lastMove() {
        return moveCount == 0 ? Move.NONE : moves[moveCount - 1];
    }

    public boolean isCheck() {
        return MoveGenerator.isAttacked(this, king(side), -side);
    }

    public String toFen() {

        StringBuilder text = new StringBuilder();

        for (int rank = 7; rank >= 0; rank--) {
            int empty = 0;
            for (int file = 0; file < 8; file++) {
                int piece = squares[rank * 8 + file];
                if (piece == 0) {
                    empty++;
                    continue;
                }
                text.append(empty > 0 ? String.valueOf(empty) : "").append(Piece.letter(piece));
                empty = 0;
            }
            text.append(empty > 0 ? String.valueOf(empty) : "").append(rank > 0 ? "/" : "");
        }

        String rights = ((castling & WHITE_SHORT) != 0 ? "K" : "") + ((castling & WHITE_LONG) != 0 ? "Q" : "")
                + ((castling & BLACK_SHORT) != 0 ? "k" : "") + ((castling & BLACK_LONG) != 0 ? "q" : "");

        return text + (side == 1 ? " w " : " b ") + (rights.isEmpty() ? "-" : rights) + " "
                + (enPassant < 0 ? "-" : Move.square(enPassant)) + " " + quietMoves + " "
                + ((firstMoveNumber + moveCount) / 2 + 1);
    }
}
