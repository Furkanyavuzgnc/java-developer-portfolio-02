// 079-TrieAutocompleteApp.java
// Author: Furkan Yavuz Genç
// Description: Starts the autocomplete window.

import ui.AutocompleteFrame;

import javax.swing.SwingUtilities;

public class TrieAutocompleteApp {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AutocompleteFrame().setVisible(true));
    }
}
