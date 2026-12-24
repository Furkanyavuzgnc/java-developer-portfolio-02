// 098-Launcher.java
// Author: Furkan Yavuz Genç
// Description: The class to run. It does not extend Application, so it also
// works from the classpath.

package game2048;

import javafx.application.Application;

public class Launcher {

    public static void main(String[] args) {
        Application.launch(Game2048App.class, args);
    }
}
