// 126-Filters.java
// Author: Furkan Yavuz Genç
// Description: All available filters.

package filter;

import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.function.IntUnaryOperator;

public final class Filters {

    private Filters() {
    }

    public static List<ImageFilter> all() {
        return List.of(
                blur(8),
                new KernelFilter("sharpen", new double[][]{{0, -1, 0}, {-1, 5, -1}, {0, -1, 0}}),
                new KernelFilter("emboss", new double[][]{{-2, -1, 0}, {-1, 1, 1}, {0, 1, 2}}),
                new EdgeFilter(),
                new MedianFilter(2),
                gray());
    }

    // One pixel after another, without looking at the neighbours.
    private record SimpleFilter(String name, IntUnaryOperator change) implements ImageFilter {

        @Override
        public Pixels apply(Pixels source, ForkJoinPool pool) {
            Pixels result = Pixels.empty(source.width(), source.height());
            pool.invoke(RowTask.forImage(source, row -> {
                for (int i = row * source.width(); i < (row + 1) * source.width(); i++) {
                    result.data()[i] = change.applyAsInt(source.data()[i]);
                }
            }));
            return result;
        }
    }

    // The eye sees green brighter than red and blue.
    public static ImageFilter gray() {
        return new SimpleFilter("gray", color -> Colors.gray(Colors.brightness(color)));
    }

    public static ImageFilter blur(int radius) {
        return new BlurFilter(radius);
    }
}
