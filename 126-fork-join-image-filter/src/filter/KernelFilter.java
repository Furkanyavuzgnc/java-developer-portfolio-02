// 126-KernelFilter.java
// Author: Furkan Yavuz Genç
// Description: Calculates every pixel from the pixels around it. A small
// matrix contains the weights.

package filter;

import java.util.concurrent.ForkJoinPool;

record KernelFilter(String name, double[][] kernel) implements ImageFilter {

    @Override
    public Pixels apply(Pixels source, ForkJoinPool pool) {

        Pixels result = Pixels.empty(source.width(), source.height());
        int radius = kernel.length / 2;

        pool.invoke(RowTask.forImage(source, y -> {
            for (int x = 0; x < source.width(); x++) {

                double red = 0;
                double green = 0;
                double blue = 0;

                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        int color = source.at(x + dx, y + dy);
                        double weight = kernel[dy + radius][dx + radius];
                        red += weight * (color >> 16 & 255);
                        green += weight * (color >> 8 & 255);
                        blue += weight * (color & 255);
                    }
                }

                result.data()[y * source.width() + x] = Colors.rgb(red, green, blue);
            }
        }));

        return result;
    }
}
