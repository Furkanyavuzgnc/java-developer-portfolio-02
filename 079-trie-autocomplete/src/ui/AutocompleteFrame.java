// 079-AutocompleteFrame.java
// Author: Furkan Yavuz Genç
// Description: A window with a text area that suggests words while the user
// is typing.

package ui;

import autocomplete.Suggestion;
import autocomplete.TextLearner;
import autocomplete.Trie;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

public class AutocompleteFrame extends JFrame {

    private static final int MAX_SUGGESTIONS = 8;

    private final Trie trie = new Trie();
    private final TextLearner learner = new TextLearner(trie);

    private final JTextArea textArea = new JTextArea();
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private final JLabel status = new JLabel();

    private List<Suggestion> suggestions = List.of();

    public AutocompleteFrame() {

        super("079 - Trie Autocomplete");
        learner.learnExample();

        Font font = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
        textArea.setFont(font);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        list.setFont(font);

        // The caret moves after every change, so this one listener is enough.
        textArea.addCaretListener(_ -> updateSuggestions());

        bind("TAB", "accept", this::acceptSuggestion);
        bind("ctrl DOWN", "next", () -> moveSelection(1));
        bind("ctrl UP", "previous", () -> moveSelection(-1));

        JScrollPane listPane = new JScrollPane(list);
        listPane.setPreferredSize(new Dimension(230, 300));
        listPane.setBorder(BorderFactory.createTitledBorder("Suggestions"));

        JButton learnButton = new JButton("Learn from my text");
        learnButton.addActionListener(_ -> {
            textArea.getText().lines().forEach(learner::learnLine);
            updateSuggestions();
        });

        JButton fileButton = new JButton("Learn from a file...");
        fileButton.addActionListener(_ -> learnFile());

        JPanel bottom = new JPanel();
        bottom.add(learnButton);
        bottom.add(fileButton);
        bottom.add(status);

        add(new JLabel("  Type here. TAB accepts a word, Ctrl+Up and Ctrl+Down change the selection."),
                BorderLayout.NORTH);
        add(new JScrollPane(textArea), BorderLayout.CENTER);
        add(listPane, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(780, 440);
        setLocationRelativeTo(null);
        updateSuggestions();
    }

    private void bind(String key, String name, Runnable action) {

        textArea.getInputMap().put(KeyStroke.getKeyStroke(key), name);
        textArea.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    // Find the letters directly before the caret.
    private String currentPrefix() {

        String text = textArea.getText();
        int end = textArea.getCaretPosition();
        int start = end;

        while (start > 0 && Character.isLetter(text.charAt(start - 1))) {
            start--;
        }

        return text.substring(start, end);
    }

    private void updateSuggestions() {

        String prefix = currentPrefix();
        suggestions = prefix.isEmpty() ? List.of() : trie.suggest(prefix, MAX_SUGGESTIONS);

        model.clear();
        suggestions.forEach(suggestion -> model.addElement(suggestion.word() + "  (" + suggestion.weight() + ")"));
        list.setSelectedIndex(suggestions.isEmpty() ? -1 : 0);
        status.setText(trie.size() + " words known  ");
    }

    private void moveSelection(int step) {
        if (!suggestions.isEmpty()) {
            list.setSelectedIndex(Math.floorMod(list.getSelectedIndex() + step, suggestions.size()));
        }
    }

    // Replace the prefix with the complete word and remember the choice.
    private void acceptSuggestion() {

        int index = list.getSelectedIndex();

        if (index < 0) {
            textArea.replaceSelection("    ");
            return;
        }

        String word = suggestions.get(index).word();
        int caret = textArea.getCaretPosition();

        trie.add(word, 1);
        textArea.replaceRange(word + " ", caret - currentPrefix().length(), caret);
    }

    private void learnFile() {

        JFileChooser chooser = new JFileChooser();

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            learner.learnFile(chooser.getSelectedFile().toPath());
        } catch (IOException | UncheckedIOException e) {
            // Files.lines throws an unchecked exception for text that is not UTF-8.
            JOptionPane.showMessageDialog(this, "This is not a readable UTF-8 text file.");
        }

        updateSuggestions();
    }
}
