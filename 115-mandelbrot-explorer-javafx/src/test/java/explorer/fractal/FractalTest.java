// 115-FractalTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the calculation without a window.

package explorer.fractal;

import explorer.fractal.Fractal.Julia;
import explorer.fractal.Fractal.Mandelbrot;
import explorer.fractal.Renderer.Job;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Random;
import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FractalTest {

    private static final Fractal MANDELBROT = new Mandelbrot();

    @ParameterizedTest
    @CsvSource({"0,0", "-1,0", "-0.1,0.1", "-1.3,0", "-2,0", "0.25,0", "-0.125,0.744"})
    void knownPointsInside(double x, double y) {
        assertEquals(Fractal.INSIDE, MANDELBROT.iterations(x, y, 2000));
    }

    @ParameterizedTest
    @CsvSource({"1,0", "0.3,0", "-2.01,0", "0,1.1", "-0.75,0.1"})
    void knownPointsOutside(double x, double y) {
        assertTrue(MANDELBROT.iterations(x, y, 2000) >= 0);
    }

    // The shortcut for the large areas must not change the result. The Julia
    // calculation started at zero is the same formula without the shortcut.
    @Test
    void shortcutIsCorrect() {
        Random random = new Random(115);
        for (int i = 0; i < 20_000; i++) {
            double x = random.nextDouble() * 3 - 2;
            double y = random.nextDouble() * 3 - 1.5;
            assertEquals(new Julia(x, y).iterations(0, 0, 500), MANDELBROT.iterations(x, y, 500));
        }
    }

    @Test
    void thePointBelowTheMouseStaysWhileZooming() {
        View zoomed = View.START.zoom(1.4, 100, 500, 800, 600);
        assertEquals(View.START.x(100, 800), zoomed.x(100, 800), 1e-12);
        assertEquals(View.START.y(500, 600), zoomed.y(500, 600), 1e-12);
        assertEquals(1.4, zoomed.magnification(), 1e-9);
    }

    @Test
    void movingFollowsTheMouse() {
        View moved = View.START.move(30, -20);
        assertEquals(View.START.x(100, 800), moved.x(130, 800), 1e-12);
        assertEquals(View.START.y(100, 600), moved.y(80, 600), 1e-12);
    }

    // The set is symmetric to the real axis, and so must be the picture.
    @Test
    void pictureIsSymmetric() {

        int[] pixels = Renderer.render(new Job(MANDELBROT, View.START, 160, 100, 300, Palette.FIRE), 1, () -> false);

        for (int y = 0; y < 50; y++) {
            int[] top = new int[160];
            int[] bottom = new int[160];
            System.arraycopy(pixels, y * 160, top, 0, 160);
            System.arraycopy(pixels, (99 - y) * 160, bottom, 0, 160);
            assertArrayEquals(top, bottom);
        }
    }

    @Test
    void roughPictureFillsAllPixels() {
        int[] pixels = Renderer.render(new Job(MANDELBROT, View.START, 101, 53, 50, Palette.GRAY), 6, () -> false);
        for (int pixel : pixels) {
            assertEquals(0xFF, pixel >>> 24);
        }
    }

    @Test
    void renderingCanBeCancelled() {
        Job job = new Job(MANDELBROT, View.START, 400, 400, 1000, Palette.OCEAN);
        assertThrows(CancellationException.class, () -> Renderer.render(job, 1, () -> true));
    }
}
