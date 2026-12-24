// 141-GameState.java
// Author: Furkan Yavuz Genç
// Description: Is the game over, and why?

package chess;

public enum GameState {

    RUNNING(""),
    CHECKMATE("Checkmate"),
    STALEMATE("Draw: stalemate"),
    FIFTY_MOVES("Draw: 50 moves without a capture or a pawn move"),
    REPETITION("Draw: the same position for the third time"),
    INSUFFICIENT_MATERIAL("Draw: nobody can win with these pieces");

    private final String text;

    GameState(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }

    public static GameState of(Board board) {

        // Checkmate with the last possible move counts before the other rules.
        if (MoveGenerator.legalMoves(board).length == 0) {
            return board.isCheck() ? CHECKMATE : STALEMATE;
        }
        if (board.quietMoves() >= 100) {
            return FIFTY_MOVES;
        }
        if (board.repetitions() >= 2) {
            return REPETITION;
        }

        return hasEnoughMaterial(board) ? RUNNING : INSUFFICIENT_MATERIAL;
    }

    // Not enough: two kings with at most one knight or bishop, or only bishops
    // on squares of the same color.
    static boolean hasEnoughMaterial(Board board) {

        int knights = 0;
        int lightBishops = 0;
        int darkBishops = 0;

        for (int i = 0; i < 64; i++) {
            switch (Math.abs(board.piece(i))) {
                case Piece.PAWN, Piece.ROOK, Piece.QUEEN -> {
                    return true;
                }
                case Piece.KNIGHT -> knights++;
                case Piece.BISHOP -> {
                    if ((i / 8 + i % 8) % 2 == 0) {
                        darkBishops++;
                    } else {
                        lightBishops++;
                    }
                }
                default -> {
                    // A king or an empty square
                }
            }
        }

        return knights + lightBishops + darkBishops > 1 && !(knights == 0 && (lightBishops == 0 || darkBishops == 0));
    }
}
