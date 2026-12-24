// 093-EditorFrame.java
// Author: Furkan Yavuz Genç
// Description: The editor window. All changes of the text area are
// redirected to commands.

package ui;

import editor.DeleteCommand;
import editor.EditCommand;
import editor.History;
import editor.InsertCommand;
import editor.TextBuffer;
import editor.TextTools;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.UnaryOperator;

public class EditorFrame extends JFrame {

    private final JTextArea textArea = new JTextArea();
    private final DefaultListModel<String> historyModel = new DefaultListModel<>();
    private final JMenuItem undoItem = new JMenuItem("Undo");
    private final JMenuItem redoItem = new JMenuItem("Redo");

    private TextBuffer buffer = new TextBuffer();
    private History history = new History(buffer);

    // True while the program itself changes the text area.
    private boolean synchronizing;
    private int expectedCaret;

    public EditorFrame() {

        super("093 - Text Editor");

        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 16));
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        ((AbstractDocument) textArea.getDocument()).setDocumentFilter(new CommandFilter());

        textArea.addCaretListener(event -> {
            if (!synchronizing && event.getDot() != expectedCaret) {
                history.breakMerging();
            }
        });

        JList<String> historyList = new JList<>(historyModel);
        historyList.setEnabled(false);
        JScrollPane historyPane = new JScrollPane(historyList);
        historyPane.setPreferredSize(new Dimension(170, 0));
        historyPane.setBorder(BorderFactory.createTitledBorder("Undo steps"));

        add(new JScrollPane(textArea), BorderLayout.CENTER);
        add(historyPane, BorderLayout.EAST);
        setJMenuBar(createMenu());

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                if (mayDiscardChanges()) {
                    dispose();
                }
            }
        });

        setSize(820, 520);
        setLocationRelativeTo(null);
        updateState();
    }

    // Swing asks this filter before every change. The change is converted to a
    // command, so typing, pasting and cutting all use the same history.
    private final class CommandFilter extends DocumentFilter {

        @Override
        public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
                throws BadLocationException {
            replace(bypass, offset, 0, text, attributes);
        }

        @Override
        public void remove(FilterBypass bypass, int offset, int length) throws BadLocationException {
            replace(bypass, offset, length, "", null);
        }

        @Override
        public void replace(FilterBypass bypass, int offset, int length, String text, AttributeSet attributes)
                throws BadLocationException {

            if (synchronizing) {
                bypass.replace(offset, length, text, attributes);
                return;
            }

            String inserted = text == null ? "" : text;

            if (length == 0 && inserted.isEmpty()) {
                return;
            }

            EditCommand command = length == 0 ? new InsertCommand(offset, inserted)
                    : inserted.isEmpty() ? new DeleteCommand(offset, buffer.substring(offset, offset + length))
                    : TextTools.replaceRange(buffer, offset, offset + length, inserted, "Overwriting");

            expectedCaret = command.caretAfterExecute();
            history.execute(command);
            bypass.replace(offset, length, inserted, attributes);
            updateState();
        }
    }

    private JMenuBar createMenu() {

        JMenu file = new JMenu("File");
        file.add(item("New", "ctrl N", this::newText));
        file.add(item("Open...", "ctrl O", this::open));
        file.add(item("Save As...", "ctrl S", this::save));

        JMenu edit = new JMenu("Edit");
        configure(undoItem, "ctrl Z", () -> restore(history.undo()));
        configure(redoItem, "ctrl Y", () -> restore(history.redo()));
        edit.add(undoItem);
        edit.add(redoItem);
        edit.addSeparator();
        edit.add(item("Replace All...", "ctrl R", this::replaceAll));
        edit.add(item("Upper Case", "ctrl U", () -> transform(text -> text.toUpperCase(Locale.ROOT), "Upper Case")));
        edit.add(item("Lower Case", "ctrl L", () -> transform(text -> text.toLowerCase(Locale.ROOT), "Lower Case")));

        JMenuBar bar = new JMenuBar();
        bar.add(file);
        bar.add(edit);
        return bar;
    }

    private static JMenuItem item(String title, String key, Runnable action) {
        return configure(new JMenuItem(title), key, action);
    }

    private static JMenuItem configure(JMenuItem item, String key, Runnable action) {
        item.setAccelerator(KeyStroke.getKeyStroke(key));
        item.addActionListener(_ -> action.run());
        return item;
    }

    // Copy the text of the buffer into the text area.
    private void restore(int caret) {

        synchronizing = true;

        try {
            textArea.setText(buffer.toString());
            textArea.setCaretPosition(caret);
        } finally {
            synchronizing = false;
        }

        updateState();
    }

    private void updateState() {

        historyModel.clear();
        historyModel.addAll(history.undoNames());

        undoItem.setEnabled(history.canUndo());
        redoItem.setEnabled(history.canRedo());
        undoItem.setText(history.canUndo() ? "Undo " + history.undoNames().getFirst() : "Undo");
        redoItem.setText(history.canRedo() ? "Redo " + history.redoName() : "Redo");
        setTitle((history.isModified() ? "* " : "") + "093 - Text Editor");
    }

    private void run(EditCommand command) {
        history.breakMerging();
        history.execute(command);
        history.breakMerging();
        restore(command.caretAfterExecute());
    }

    private void replaceAll() {

        String search = JOptionPane.showInputDialog(this, "Search for:");

        if (search == null || search.isEmpty()) {
            return;
        }

        String replacement = JOptionPane.showInputDialog(this, "Replace with:");

        if (replacement != null) {
            TextTools.replaceAll(buffer, search, replacement).ifPresentOrElse(this::run,
                    () -> JOptionPane.showMessageDialog(this, "The text was not found."));
        }
    }

    // Change the selected text, or everything when nothing is selected.
    private void transform(UnaryOperator<String> function, String name) {

        boolean selected = textArea.getSelectionStart() != textArea.getSelectionEnd();
        int start = selected ? textArea.getSelectionStart() : 0;
        int end = selected ? textArea.getSelectionEnd() : buffer.length();

        TextTools.transform(buffer, start, end, function, name).ifPresent(this::run);
    }

    private void newText() {
        if (mayDiscardChanges()) {
            load("");
        }
    }

    private void load(String text) {

        buffer = new TextBuffer();

        // Windows files use \r\n, but text areas only work with \n.
        buffer.insert(0, text.replace("\r\n", "\n"));
        history = new History(buffer);
        restore(0);
    }

    private void open() {

        JFileChooser chooser = new JFileChooser();

        if (mayDiscardChanges() && chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                load(Files.readString(chooser.getSelectedFile().toPath()));
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "The file could not be read as UTF-8 text.");
            }
        }
    }

    private void save() {

        JFileChooser chooser = new JFileChooser();

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path file = chooser.getSelectedFile().toPath();

        if (Files.exists(file) && JOptionPane.showConfirmDialog(this, "Replace " + file.getFileName() + "?",
                "Save", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            Files.writeString(file, buffer.toString());
            history.markSaved();
            updateState();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "The file could not be saved: " + e.getMessage());
        }
    }

    private boolean mayDiscardChanges() {
        return !history.isModified() || JOptionPane.showConfirmDialog(this, "Discard the unsaved changes?",
                "Unsaved changes", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
}
