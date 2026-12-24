// 126-BlurFilter.java
// Author: Furkan Yavuz Genç
// Description: Gaussian blur. The horizontal and the vertical direction are
// calculated separately.

package filter;

import java.util.concurrent.ForkJoinPool;

/*
 * With radius 8, a square kernel has 17 x 17 = 289 weights. Two passes with 17
 * weights each give the same result with much less work.
 */
final class BlurFilter implements ImageFilter {

    private final int radius;
    private final float[] weights;

    BlurFilter(int radius) {

        if (radius < 1 || radius > 100) {
            throw new IllegalArgumentException("The radius must be between 1 and 100.");
        }

        this.radius = radius;
        this.weights = new float[2 * radius + 1];

        double sigma = Math.max(0.5, radius / 2.5);
        double sum = 0;

        for (int i = -radius; i <= radius; i++) {
            sum += Math.exp(-i * i / (2 * sigma * sigma));
        }
        // The sum of all weights must be 1, or the image gets darker.
        for (int i = -radius; i <= radius; i++) {
            weights[i + radius] = (float) (Math.exp(-i * i / (2 * sigma * sigma)) / sum);
        }
    }

    @Override
    public String name() {
        return "blur";
    }

    @Override
    public Pixels apply(Pixels source, ForkJoinPool pool) {

        int width = source.width();
        int height = source.height();

        // The result between the passes keeps its decimal places. Rounding
        // twice would make smooth areas uneven.
        float[] between = new float[width * height * 3];

        pool.invoke(RowTask.forImage(source, y -> {
            for (int x = 0; x < width; x++) {

                float red = 0;
                float green = 0;
                float blue = 0;

                for (int i = -radius; i <= radius; i++) {
                    int color = source.at(x + i, y);
                    float weight = weights[i + radius];
                    red += weight * (color >> 16 & 255);
                    green += weight * (color >> 8 & 255);
                    blue += weight * (color & 255);
                }

                int position = (y * width + x) * 3;
                between[position] = red;
                between[position + 1] = green;
                between[position + 2] = blue;
            }
        }));

        // The second pass needs rows above and below, so it can only start when
        // the first pass is completely finished.
        Pixels result = Pixels.empty(width, height);

        pool.invoke(RowTask.forImage(source, y -> {
            for (int x = 0; x < width; x++) {

                float red = 0;
                float green = 0;
                float blue = 0;

                for (int i = -radius; i <= radius; i++) {
                    int position = (Math.clamp(y + i, 0, height - 1) * width + x) * 3;
                    float weight = weights[i + radius];
                    red += weight * between[position];
                    green += weight * between[position + 1];
                    blue += weight * between[position + 2];
                }

                result.data()[y * width + x] = Colors.rgb(red, green, blue);
            }
        }));

        return result;
    }
}
