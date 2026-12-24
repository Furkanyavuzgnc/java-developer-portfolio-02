// 126-RowTask.java
// Author: Furkan Yavuz Genç
// Description: Splits the rows of an image recursively until the parts are
// small enough.

package filter;

import java.util.concurrent.RecursiveAction;

/*
 *                 rows 0-1000
 *              /              \
 *        rows 0-500        rows 500-1000
 *        /       \           /        \
 *      ...       ...       ...        ...
 *
 * A thread without work "steals" a waiting part from another thread. Slow and
 * fast parts are therefore distributed automatically.
 */
final class RowTask extends RecursiveAction {

    @FunctionalInterface
    interface RowAction {
        void process(int row);
    }

    // Very small tasks would need more time for the administration than for
    // the work itself.
    private static final int MIN_PIXELS = 20_000;

    private final int from;
    private final int to;
    private final int minRows;
    private final RowAction action;

    private RowTask(int from, int to, int minRows, RowAction action) {
        this.from = from;
        this.to = to;
        this.minRows = minRows;
        this.action = action;
    }

    static RowTask forImage(Pixels image, RowAction action) {
        return new RowTask(0, image.height(), Math.max(1, MIN_PIXELS / image.width()), action);
    }

    @Override
    protected void compute() {

        if (to - from <= minRows) {
            for (int row = from; row < to; row++) {
                action.process(row);
            }
            return;
        }

        int middle = (from + to) >>> 1;

        // invokeAll waits for both halves. While waiting, the thread works on
        // other tasks.
        invokeAll(new RowTask(from, middle, minRows, action), new RowTask(middle, to, minRows, action));
    }
}
