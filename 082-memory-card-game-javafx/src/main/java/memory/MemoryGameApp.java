// 082-MemoryGameApp.java
// Author: Furkan Yavuz Genç
// Description: The JavaFX application that opens the window.

package memory;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import memory.ui.GameView;

public class MemoryGameApp extends Application {

    @Override
    public void start(Stage stage) {

        GameView view = new GameView();
        view.setOnResize(stage::sizeToScene);

        stage.setTitle("082 - Memory Card Game");
        stage.setScene(new Scene(view));
        stage.setMinWidth(520);
        stage.show();
    }
}
