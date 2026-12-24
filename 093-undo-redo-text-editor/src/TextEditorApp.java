// 093-TextEditorApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the text editor.

import ui.EditorFrame;

import javax.swing.SwingUtilities;

public class TextEditorApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EditorFrame().setVisible(true));
    }
}
