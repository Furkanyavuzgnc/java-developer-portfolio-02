// 115-FractalCanvas.java
// Author: Furkan Yavuz Genç
// Description: Shows a fractal. The mouse wheel zooms and dragging moves the
// picture.

package explorer;

import explorer.fractal.Fractal;
import explorer.fractal.Palette;
import explorer.fractal.Renderer;
import explorer.fractal.Renderer.Job;
import explorer.fractal.View;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;

final class FractalCanvas extends Pane {

    private final Canvas canvas = new Canvas();

    // One thread starts the pictures one after another. Each picture itself
    // uses all cores.
    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().name("renderer").factory());

    // Only the picture with the newest number is still interesting.
    private final AtomicLong newest = new AtomicLong();

    private Fractal fractal;
    private View view = View.START;
    private Palette palette = Palette.OCEAN;
    private WritableImage image;
    private View imageView;

    private double lastX;
    private double lastY;

    private BiConsumer<View, Long> onRendered = (_, _) -> {
    };

    FractalCanvas(Fractal fractal) {

        this.fractal = fractal;
        getChildren().add(canvas);
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        canvas.widthProperty().addListener(_ -> render());
        canvas.heightProperty().addListener(_ -> render());

        setOnScroll(event -> {
            if (event.getDeltaY() != 0) {
                double factor = event.getDeltaY() > 0 ? 1.4 : 1 / 1.4;
                setView(view.zoom(factor, event.getX(), event.getY(), getWidth(), getHeight()));
            }
        });
        setOnMousePressed(event -> {
            lastX = event.getX();
            lastY = event.getY();
        });
        setOnMouseDragged(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                setView(view.move(event.getX() - lastX, event.getY() - lastY));
                lastX = event.getX();
                lastY = event.getY();
            }
        });
    }

    void setOnRendered(BiConsumer<View, Long> listener) {
        onRendered = listener;
    }

    void setView(View newView) {
        view = newView;
        // Show the old picture at the new place until the new one is ready.
        drawImage();
        render();
    }

    void setFractal(Fractal newFractal) {
        fractal = newFractal;
        render();
    }

    void setPalette(Palette newPalette) {
        palette = newPalette;
        render();
    }

    View view() {
        return view;
    }

    WritableImage image() {
        return image;
    }

    private void render() {

        int width = (int) getWidth();
        int height = (int) getHeight();

        if (width < 1 || height < 1) {
            return;
        }

        long number = newest.incrementAndGet();
        Job job = new Job(fractal, view, width, height, view.suggestedIterations(), palette);

        executor.execute(() -> {
            // A rough picture first, the exact one follows.
            for (int step : new int[]{6, 1}) {
                long start = System.nanoTime();
                try {
                    int[] pixels = Renderer.render(job, step, () -> newest.get() != number);
                    long millis = (System.nanoTime() - start) / 1_000_000;
                    Platform.runLater(() -> show(job, pixels, number, step == 1 ? millis : -1));
                } catch (CancellationException e) {
                    return;
                }
            }
        });
    }

    // Runs in the JavaFX thread, the only one that may change the window.
    private void show(Job job, int[] pixels, long number, long millis) {

        if (number != newest.get()) {
            return;
        }

        image = new WritableImage(job.width(), job.height());
        image.getPixelWriter().setPixels(0, 0, job.width(), job.height(),
                PixelFormat.getIntArgbInstance(), pixels, 0, job.width());
        imageView = job.view();
        drawImage();

        if (millis >= 0) {
            onRendered.accept(job.view(), millis);
        }
    }

    private void drawImage() {

        var graphics = canvas.getGraphicsContext2D();
        graphics.setFill(Color.gray(0.1));
        graphics.fillRect(0, 0, getWidth(), getHeight());

        if (image != null) {
            double factor = imageView.scale() / view.scale();
            double x = (imageView.centerX() - view.centerX()) / view.scale() + getWidth() / 2;
            double y = (view.centerY() - imageView.centerY()) / view.scale() + getHeight() / 2;
            double width = image.getWidth() * factor;
            double height = image.getHeight() * factor;
            graphics.drawImage(image, x - width / 2, y - height / 2, width, height);
        }
    }
}
