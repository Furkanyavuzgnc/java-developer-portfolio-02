// 126-EdgeFilter.java
// Author: Furkan Yavuz Genç
// Description: The Sobel operator shows where the brightness changes.

package filter;

import java.util.concurrent.ForkJoinPool;

final class EdgeFilter implements ImageFilter {

    @Override
    public String name() {
        return "edges";
    }

    @Override
    public Pixels apply(Pixels source, ForkJoinPool pool) {

        Pixels result = Pixels.empty(source.width(), source.height());

        pool.invoke(RowTask.forImage(source, y -> {
            for (int x = 0; x < source.width(); x++) {

                double topLeft = Colors.brightness(source.at(x - 1, y - 1));
                double top = Colors.brightness(source.at(x, y - 1));
                double topRight = Colors.brightness(source.at(x + 1, y - 1));
                double left = Colors.brightness(source.at(x - 1, y));
                double right = Colors.brightness(source.at(x + 1, y));
                double bottomLeft = Colors.brightness(source.at(x - 1, y + 1));
                double bottom = Colors.brightness(source.at(x, y + 1));
                double bottomRight = Colors.brightness(source.at(x + 1, y + 1));

                double horizontal = topRight + 2 * right + bottomRight - topLeft - 2 * left - bottomLeft;
                double vertical = bottomLeft + 2 * bottom + bottomRight - topLeft - 2 * top - topRight;
                result.data()[y * source.width() + x] = Colors.gray(Math.hypot(horizontal, vertical));
            }
        }));

        return result;
    }
}
