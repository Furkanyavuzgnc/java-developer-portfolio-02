// 115-Renderer.java
// Author: Furkan Yavuz Genç
// Description: Calculates the pixels of a picture with all processor cores.

package explorer.fractal;

import java.util.concurrent.CancellationException;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

public final class Renderer {

    public record Job(Fractal fractal, View view, int width, int height, int maxIterations, Palette palette) {
    }

    private Renderer() {
    }

    // Every row is independent, so no locks are needed. Rows inside of the set
    // are slow and others are fast; the parallel stream balances the work.
    // "step" calculates only one point for step * step pixels.
    public static int[] render(Job job, int step, BooleanSupplier cancelled) {

        int[] pixels = new int[job.width() * job.height()];

        IntStream.range(0, Math.ceilDiv(job.height(), step)).parallel().forEach(row -> {

            // Nobody needs this picture anymore if the user has moved on.
            if (cancelled.getAsBoolean()) {
                throw new CancellationException();
            }

            renderRow(job, step, row * step, pixels);
        });

        return pixels;
    }

    private static void renderRow(Job job, int step, int top, int[] pixels) {

        double y = job.view().y(top + step / 2.0, job.height());
        int bottom = Math.min(job.height(), top + step);

        for (int left = 0; left < job.width(); left += step) {

            double x = job.view().x(left + step / 2.0, job.width());
            int color = job.palette().color(job.fractal().iterations(x, y, job.maxIterations()));
            int right = Math.min(job.width(), left + step);

            for (int row = top; row < bottom; row++) {
                for (int column = left; column < right; column++) {
                    pixels[row * job.width() + column] = color;
                }
            }
        }
    }
}
