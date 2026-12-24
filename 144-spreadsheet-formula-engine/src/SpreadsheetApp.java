// 144-SpreadsheetApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the window with an example.

import ui.SheetFrame;

import javax.swing.SwingUtilities;
import java.nio.file.Files;
import java.nio.file.Path;

public class SpreadsheetApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            SheetFrame frame = new SheetFrame();
            Path sample = Path.of("samples", "budget.csv");
            if (Files.exists(sample)) {
                frame.open(sample);
            }
            frame.setVisible(true);
        });
    }
}
