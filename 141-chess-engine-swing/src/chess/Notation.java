// 141-Notation.java
// Author: Furkan Yavuz Genç
// Description: Writes moves in the usual short form, for example "Nf3",
// "exd5" or "O-O".

package chess;

public final class Notation {

    private Notation() {
    }

    // The board must still show the position before the move.
    public static String of(Board board, int move) {

        int from = Move.from(move);
        int to = Move.to(move);
        int type = Math.abs(board.piece(from));
        StringBuilder text = new StringBuilder();

        if (type == Piece.KING && Math.abs(to - from) == 2) {
            text.append(to > from ? "O-O" : "O-O-O");
        } else {
            boolean capture = board.piece(to) != 0 || type == Piece.PAWN && from % 8 != to % 8;
            if (type == Piece.PAWN) {
                text.append(capture ? Move.square(from).substring(0, 1) : "");
            } else {
                text.append(Piece.letter(type)).append(origin(board, from, to));
            }
            text.append(capture ? "x" : "").append(Move.square(to));
            if (Move.promotion(move) != 0) {
                text.append('=').append(Piece.letter(Move.promotion(move)));
            }
        }

        board.make(move);
        if (board.isCheck()) {
            text.append(MoveGenerator.legalMoves(board).length == 0 ? "#" : "+");
        }
        board.undo();

        return text.toString();
    }

    // If two knights can reach the same square, the file, the rank or both of
    // them are added.
    private static String origin(Board board, int from, int to) {

        boolean another = false;
        boolean sameFile = false;
        boolean sameRank = false;

        for (int move : MoveGenerator.legalMoves(board)) {
            int other = Move.from(move);
            if (Move.to(move) == to && other != from && board.piece(other) == board.piece(from)) {
                another = true;
                sameFile |= other % 8 == from % 8;
                sameRank |= other / 8 == from / 8;
            }
        }

        String square = Move.square(from);
        if (!another) {
            return "";
        }
        if (!sameFile) {
            return square.substring(0, 1);
        }
        return sameRank ? square : square.substring(1);
    }
}
