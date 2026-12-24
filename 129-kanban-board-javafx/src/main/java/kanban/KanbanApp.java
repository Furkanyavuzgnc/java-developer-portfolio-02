// 129-KanbanApp.java
// Author: Furkan Yavuz Genç
// Description: Connects storage, view model and view.

package kanban;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import kanban.storage.BoardStore;
import kanban.view.BoardView;
import kanban.viewmodel.BoardViewModel;

import java.nio.file.Path;

public class KanbanApp extends Application {

    @Override
    public void start(Stage stage) {
        BoardStore store = new BoardStore(Path.of(System.getProperty("board", "board.txt")));
        stage.setTitle("129 - Kanban Board");
        stage.setScene(new Scene(new BoardView(new BoardViewModel(store)), 980, 620));
        stage.show();
    }
}
