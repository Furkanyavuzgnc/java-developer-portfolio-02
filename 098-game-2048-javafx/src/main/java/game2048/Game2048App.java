// 098-Game2048App.java
// Author: Furkan Yavuz Genç
// Description: The JavaFX application.

package game2048;

import game2048.ui.GameView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Game2048App extends Application {

    @Override
    public void start(Stage stage) {

        GameView view = new GameView();

        stage.setTitle("098 - 2048");
        stage.setScene(new Scene(view));
        stage.setResizable(false);
        stage.show();
        view.requestFocus();
    }
}
