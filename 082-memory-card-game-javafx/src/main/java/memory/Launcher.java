// 082-Launcher.java
// Author: Furkan Yavuz Genç
// Description: The class to run. Java refuses to start a class that extends
// Application directly when JavaFX is on the classpath.

package memory;

import javafx.application.Application;

public class Launcher {

    public static void main(String[] args) {
        Application.launch(MemoryGameApp.class, args);
    }
}
