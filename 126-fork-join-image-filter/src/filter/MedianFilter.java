// 126-MedianFilter.java
// Author: Furkan Yavuz Genç
// Description: Removes single wrong pixels. Every color becomes the middle
// value of its surroundings.

package filter;

import java.util.Arrays;
import java.util.concurrent.ForkJoinPool;

record MedianFilter(int radius) implements ImageFilter {

    @Override
    public String name() {
        return "median";
    }

    @Override
    public Pixels apply(Pixels source, ForkJoinPool pool) {

        Pixels result = Pixels.empty(source.width(), source.height());
        int count = (2 * radius + 1) * (2 * radius + 1);

        pool.invoke(RowTask.forImage(source, y -> {

            // One array per row. Tasks must never share changeable data.
            int[] values = new int[count];

            for (int x = 0; x < source.width(); x++) {
                result.data()[y * source.width() + x] = median(source, x, y, 16, values) << 16
                        | median(source, x, y, 8, values) << 8 | median(source, x, y, 0, values);
            }
        }));

        return result;
    }

    private int median(Pixels source, int x, int y, int shift, int[] values) {

        int size = 0;

        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                values[size++] = source.at(x + dx, y + dy) >> shift & 255;
            }
        }

        Arrays.sort(values);
        return values[size / 2];
    }
}
