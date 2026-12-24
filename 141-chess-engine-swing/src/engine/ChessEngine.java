// 141-ChessEngine.java
// Author: Furkan Yavuz Genç
// Description: The computer player: searches for the best move with alpha-
// beta pruning.

package engine;

import chess.Board;
import chess.Move;
import chess.MoveGenerator;

import java.util.Arrays;

/*
 * Every position is as good as the best move for the player who has to move, and
 * the value for the opponent is the negative one (negamax).
 *
 * Alpha-beta: if I already have a move that wins a knight, and in the next move
 * the opponent can capture my queen, I do not need to look for even worse
 * answers. With good moves first, about the square root of all positions is
 * enough, so the computer can look twice as far.
 */
public final class ChessEngine {

    // score: from the view of the player who has to move
    public record Result(int move, int score, int depth, long positions) {

        // Positive: checkmate in so many moves, negative: gets checkmated, 0: no
        public int mateIn() {
            int distance = MATE - Math.abs(score);
            return distance > 100 ? 0 : Integer.signum(score) * (distance + 1) / 2;
        }
    }

    static final int MATE = 30_000;
    private static final int INFINITY = 31_000;
    private static final int MAX_PLY = 64;

    private final TranspositionTable table = new TranspositionTable();

    // Quiet moves that were good in another position at the same distance
    private final int[][] killers = new int[MAX_PLY + 1][2];
    // How often was a move from here to there successful?
    private final int[][] history = new int[64][64];

    private Board board;
    private long positions;
    private long endTime;
    private int bestAtRoot;
    private volatile boolean cancelled;

    private static final class Stopped extends RuntimeException {
        private Stopped() {
            super(null, null, false, false);
        }
    }

    // Iterative deepening: first look 1 move ahead, then 2, 3 ... This is not a
    // waste, because the results of one round give a good order for the next.
    // There must be at least one legal move.
    public Result findMove(Board position, int maxDepth, long millis) {

        board = new Board(position);
        positions = 0;
        cancelled = false;
        endTime = System.nanoTime() + millis * 1_000_000;

        for (int[] row : history) {
            Arrays.fill(row, 0);
        }

        int[] moves = MoveGenerator.legalMoves(board);
        Result result = new Result(moves[0], 0, 0, 0);

        for (int depth = 1; depth <= Math.min(maxDepth, MAX_PLY / 2); depth++) {

            bestAtRoot = Move.NONE;

            try {
                int score = search(depth, 0, -INFINITY, INFINITY);
                result = new Result(bestAtRoot, score, depth, positions);
            } catch (Stopped e) {
                // The last complete round counts.
                break;
            }

            // A forced end was found, or there is no choice.
            if (Math.abs(result.score) > MATE - depth || moves.length == 1) {
                break;
            }
        }

        return new Result(result.move, result.score, result.depth, positions);
    }

    // Can be called by another thread.
    public void cancel() {
        cancelled = true;
    }

    private void count() {
        // Asking for the time is slow, so do it only sometimes.
        if ((++positions & 1023) == 0 && (cancelled || System.nanoTime() > endTime)) {
            throw new Stopped();
        }
    }

    // ply: the distance from the current position of the game
    // alpha: we already have a move with this value
    // beta: with a higher value, the opponent would avoid this position
    private int search(int depth, int ply, int alpha, int beta) {

        count();

        // One repetition is enough: who repeated once can do it again.
        if (ply > 0 && (board.repetitions() > 0 || isFiftyMoveDraw())) {
            return 0;
        }

        boolean check = board.isCheck();

        if (depth <= 0 && !check || ply >= MAX_PLY) {
            return searchCaptures(ply, alpha, beta);
        }

        long entry = table.find(board.hash());
        int known = entry == 0 ? Move.NONE : TranspositionTable.move(entry);

        if (entry != 0 && ply > 0 && TranspositionTable.depth(entry) >= Math.max(0, depth)) {
            int score = fromTable(TranspositionTable.score(entry), ply);
            int kind = TranspositionTable.kind(entry);
            if (kind == TranspositionTable.EXACT || kind == TranspositionTable.LOWER && score >= beta
                    || kind == TranspositionTable.UPPER && score <= alpha) {
                return score;
            }
        }

        int[] moves = MoveGenerator.legalMoves(board);

        if (moves.length == 0) {
            // An early checkmate is better than a late one.
            return check ? ply - MATE : 0;
        }

        int[] order = rate(moves, known, ply);
        int best = -INFINITY;
        int bestMove = Move.NONE;
        int start = alpha;

        for (int i = 0; i < moves.length; i++) {

            int move = pickNext(moves, order, i);
            boolean quiet = isQuiet(move);
            board.make(move);
            int score;

            try {
                // The first move is probably the best one. For the others we
                // only ask "is it better?", and search again if it is.
                if (i == 0) {
                    score = -search(depth - 1, ply + 1, -beta, -alpha);
                } else {
                    score = -search(depth - 1, ply + 1, -alpha - 1, -alpha);
                    if (score > alpha && score < beta) {
                        score = -search(depth - 1, ply + 1, -beta, -alpha);
                    }
                }
            } finally {
                board.undo();
            }

            if (score > best) {
                best = score;
                bestMove = move;
                if (ply == 0) {
                    bestAtRoot = move;
                }
            }

            alpha = Math.max(alpha, score);

            if (alpha >= beta) {
                if (quiet) {
                    remember(move, depth, ply);
                }
                break;
            }
        }

        int kind = best >= beta ? TranspositionTable.LOWER
                : best > start ? TranspositionTable.EXACT : TranspositionTable.UPPER;
        table.store(board.hash(), Math.max(0, depth), toTable(best, ply), kind, bestMove);
        return best;
    }

    // Stopping in the middle of an exchange would give nonsense, for example
    // "I won a pawn" although the queen is lost in the next move. So all
    // captures are searched until the position is quiet.
    private int searchCaptures(int ply, int alpha, int beta) {

        count();

        int standing = Evaluation.of(board);

        // Nobody is forced to capture.
        if (standing >= beta || ply >= 2 * MAX_PLY) {
            return standing;
        }

        int best = standing;
        alpha = Math.max(alpha, standing);
        int[] moves = MoveGenerator.legalCaptures(board);
        int[] order = rate(moves, Move.NONE, MAX_PLY);

        for (int i = 0; i < moves.length; i++) {

            board.make(pickNext(moves, order, i));
            int score;

            try {
                score = -searchCaptures(ply + 1, -beta, -alpha);
            } finally {
                board.undo();
            }

            best = Math.max(best, score);
            alpha = Math.max(alpha, score);
            if (alpha >= beta) {
                break;
            }
        }

        return best;
    }

    private boolean isFiftyMoveDraw() {
        return board.quietMoves() >= 100 && MoveGenerator.legalMoves(board).length > 0;
    }

    // ----- Order of the moves -----

    private boolean isQuiet(int move) {
        return board.piece(Move.to(move)) == 0 && Move.promotion(move) == 0;
    }

    private int[] rate(int[] moves, int known, int ply) {

        int[] result = new int[moves.length];
        int[] killer = killers[Math.min(ply, MAX_PLY)];

        for (int i = 0; i < moves.length; i++) {

            int move = moves[i];
            int victim = Math.abs(board.piece(Move.to(move)));

            if (move == known) {
                result[i] = 2_000_000_000;
            } else if (victim != 0 || Move.promotion(move) != 0) {
                // A valuable victim and a cheap attacker first
                result[i] = 1_500_000_000 + 10 * (Evaluation.VALUES[victim] + Evaluation.VALUES[Move.promotion(move)])
                        - Math.abs(board.piece(Move.from(move)));
            } else if (move == killer[0] || move == killer[1]) {
                result[i] = 1_400_000_000;
            } else {
                result[i] = history[Move.from(move)][Move.to(move)];
            }
        }

        return result;
    }

    // Sorting everything is unnecessary, because often one move is enough.
    private static int pickNext(int[] moves, int[] order, int start) {
        int best = start;
        for (int i = start + 1; i < moves.length; i++) {
            if (order[i] > order[best]) {
                best = i;
            }
        }
        int move = moves[best];
        moves[best] = moves[start];
        moves[start] = move;
        int rating = order[best];
        order[best] = order[start];
        order[start] = rating;
        return move;
    }

    private void remember(int move, int depth, int ply) {
        int[] killer = killers[Math.min(ply, MAX_PLY)];
        if (killer[0] != move) {
            killer[1] = killer[0];
            killer[0] = move;
        }
        int[] row = history[Move.from(move)];
        row[Move.to(move)] = Math.min(1_000_000_000, row[Move.to(move)] + depth * depth);
    }

    // ----- Checkmates in the table -----

    // "Mate in 3 from the start" and "mate in 3 from here" are different. The
    // table stores the distance from the position itself.
    private static int toTable(int score, int ply) {
        return score > MATE - 200 ? score + ply : score < 200 - MATE ? score - ply : score;
    }

    private static int fromTable(int score, int ply) {
        return score > MATE - 200 ? score - ply : score < 200 - MATE ? score + ply : score;
    }
}
