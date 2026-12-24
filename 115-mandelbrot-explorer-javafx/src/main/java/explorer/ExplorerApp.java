// 115-ExplorerApp.java
// Author: Furkan Yavuz Genç
// Description: The window with the Mandelbrot set and a preview of the
// matching Julia set.

package explorer;

import explorer.fractal.Fractal.Julia;
import explorer.fractal.Fractal.Mandelbrot;
import explorer.fractal.Palette;
import explorer.fractal.View;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class ExplorerApp extends Application {

    private static final Map<String, View> PLACES = new LinkedHashMap<>();

    static {
        PLACES.put("Complete set", View.START);
        PLACES.put("Seahorse valley", new View(-0.7453, 0.1127, 6e-6));
        PLACES.put("Elephant valley", new View(0.2850, 0.0100, 1.6e-5));
        PLACES.put("Small copy", new View(-1.7687, 0.0017, 2.4e-5));
        PLACES.put("Spirals", new View(-0.761574, -0.0847596, 1.2e-7));
    }

    private final FractalCanvas mandelbrot = new FractalCanvas(new Mandelbrot());
    private final FractalCanvas julia = new FractalCanvas(new Julia(-0.8, 0.156));
    private final Label status = new Label("Calculating ...");
    private final Deque<View> history = new ArrayDeque<>();

    @Override
    public void start(Stage stage) {

        ComboBox<String> places = new ComboBox<>();
        places.getItems().addAll(PLACES.keySet());
        places.setPromptText("Interesting places");
        places.setOnAction(_ -> goTo(PLACES.get(places.getValue())));

        ComboBox<Palette> palettes = new ComboBox<>();
        palettes.getItems().addAll(Palette.values());
        palettes.setValue(Palette.OCEAN);
        palettes.setOnAction(_ -> {
            mandelbrot.setPalette(palettes.getValue());
            julia.setPalette(palettes.getValue());
        });

        Button back = new Button("Back");
        back.setOnAction(_ -> {
            if (!history.isEmpty()) {
                mandelbrot.setView(history.pop());
            }
        });

        HBox controls = new HBox(10, places, palettes, back,
                new Label("Wheel: zoom   Drag: move   Right click: Julia set for this point"));
        controls.setPadding(new Insets(8));
        controls.setStyle("-fx-alignment: center-left;");

        julia.setPrefSize(280, 220);
        julia.setView(new View(0, 0, 0.012));
        VBox side = new VBox(8, new Label("Julia set"), julia);
        side.setPadding(new Insets(0, 8, 8, 8));

        // Without a minimum size, the canvas could not become smaller again.
        mandelbrot.setMinSize(0, 0);
        mandelbrot.setOnRendered((view, millis) -> status.setText(String.format(Locale.ROOT,
                "x = %.12f   y = %.12f   magnification %.3g   %d iterations   %d ms",
                view.centerX(), view.centerY(), view.magnification(), view.suggestedIterations(), millis)));
        mandelbrot.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.SECONDARY) {
                View view = mandelbrot.view();
                julia.setFractal(new Julia(view.x(event.getX(), mandelbrot.getWidth()),
                        view.y(event.getY(), mandelbrot.getHeight())));
            }
        });

        BorderPane root = new BorderPane(mandelbrot);
        root.setTop(controls);
        root.setRight(side);
        root.setBottom(status);
        BorderPane.setMargin(status, new Insets(6, 8, 6, 8));

        stage.setTitle("115 - Mandelbrot Explorer");
        stage.setScene(new Scene(root, 1100, 700));
        stage.show();
    }

    private void goTo(View view) {
        history.push(mandelbrot.view());
        mandelbrot.setView(view);
    }
}
