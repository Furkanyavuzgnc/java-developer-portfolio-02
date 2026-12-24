// 144-SheetFrame.java
// Author: Furkan Yavuz Genç
// Description: The window with the table and the formula field.

package ui;

import formula.FormulaCopier;
import sheet.CsvFile;
import sheet.Ref;
import sheet.Value;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class SheetFrame extends JFrame {

    private final SheetTableModel model = new SheetTableModel();
    private final JTable table = new JTable(model);
    private final JLabel position = new JLabel("A1", SwingConstants.CENTER);
    private final JTextField formula = new JTextField();
    private final JFileChooser chooser = new JFileChooser(Path.of("").toAbsolutePath().toFile());

    // The copied inputs and the position of the first one
    private final Map<Ref, String> copied = new HashMap<>();
    private Ref copiedFrom;

    public SheetFrame() {

        super("144 - Spreadsheet");
        setUpTable();

        position.setPreferredSize(new Dimension(50, 26));
        formula.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        formula.addActionListener(_ -> {
            if (table.getSelectedRow() >= 0) {
                model.setValueAt(formula.getText(), table.getSelectedRow(), table.getSelectedColumn());
                table.requestFocusInWindow();
            }
        });

        JPanel buttons = new JPanel();
        buttons.add(button("Open", this::open));
        buttons.add(button("Save", this::save));
        buttons.add(button("Undo", this::undo));
        buttons.add(button("Redo", this::redo));

        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        top.add(position, BorderLayout.WEST);
        top.add(formula, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setRowHeaderView(rowHeader());

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);
        table.changeSelection(0, 0, false, false);
    }

    private JButton button(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(_ -> {
            stopEditing();
            action.run();
        });
        return button;
    }

    private void setUpTable() {

        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setRowHeight(24);
        table.setCellSelectionEnabled(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_INTERVAL_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.putClientProperty("terminateEditOnFocusLost", true);
        table.setDefaultRenderer(Object.class, new ValueRenderer());
        table.setDefaultEditor(Object.class, new InputEditor());

        table.getSelectionModel().addListSelectionListener(_ -> showSelection());
        table.getColumnModel().getSelectionModel().addListSelectionListener(_ -> showSelection());
        model.addTableModelListener(_ -> showSelection());

        key("ctrl C", this::copy);
        key("ctrl V", this::paste);
        key("DELETE", this::delete);
        key("ctrl Z", this::undo);
        key("ctrl Y", this::redo);
    }

    private void key(String key, Runnable action) {
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key), key);
        table.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                action.run();
            }
        });
    }

    private JTable rowHeader() {

        JTable header = new JTable(new DefaultTableModel(Ref.ROWS, 1) {
            @Override
            public Object getValueAt(int row, int column) {
                return row + 1;
            }

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        });

        TableCellRenderer renderer = table.getTableHeader().getDefaultRenderer();
        header.setDefaultRenderer(Object.class, (_, value, _, _, row, column) ->
                renderer.getTableCellRendererComponent(table, value, false, false, row, column));
        header.setRowHeight(table.getRowHeight());
        header.setFocusable(false);
        header.setRowSelectionAllowed(false);
        header.setPreferredScrollableViewportSize(new Dimension(45, 0));
        return header;
    }

    private void showSelection() {
        int row = table.getSelectedRow();
        int column = table.getSelectedColumn();
        if (row >= 0 && column >= 0) {
            position.setText(new Ref(column, row).toString());
            formula.setText(model.input(row, column));
        }
    }

    private void stopEditing() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    // ----- Actions -----

    private void copy() {
        copied.clear();
        copiedFrom = new Ref(table.getSelectedColumn(), table.getSelectedRow());
        for (int row : table.getSelectedRows()) {
            for (int column : table.getSelectedColumns()) {
                copied.put(new Ref(column, row), model.input(row, column));
            }
        }
    }

    // One copied cell fills the complete selection. This is the usual way to
    // use the same formula for many rows.
    private void paste() {

        Map<Ref, String> changes = new HashMap<>();
        int[] rows = copied.size() == 1 ? table.getSelectedRows() : new int[]{table.getSelectedRow()};
        int[] columns = copied.size() == 1 ? table.getSelectedColumns() : new int[]{table.getSelectedColumn()};

        for (int row : rows) {
            for (int column : columns) {
                copied.forEach((ref, input) -> {
                    int down = row - copiedFrom.row();
                    int right = column - copiedFrom.column();
                    if (Ref.exists(ref.column() + right, ref.row() + down)) {
                        changes.put(new Ref(ref.column() + right, ref.row() + down),
                                FormulaCopier.copy(input, right, down));
                    }
                });
            }
        }

        if (!changes.isEmpty()) {
            model.change(changes);
        }
    }

    private void delete() {
        Map<Ref, String> changes = new HashMap<>();
        for (int row : table.getSelectedRows()) {
            for (int column : table.getSelectedColumns()) {
                changes.put(new Ref(column, row), "");
            }
        }
        model.change(changes);
    }

    private void undo() {
        model.undo();
    }

    private void redo() {
        model.redo();
    }

    private void open() {
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            open(chooser.getSelectedFile().toPath());
        }
    }

    public void open(Path file) {
        try {
            model.replaceAll(CsvFile.load(file));
        } catch (IOException e) {
            showError("The file cannot be read: " + e.getMessage());
        }
    }

    private void save() {

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path file = chooser.getSelectedFile().toPath();

        if (file.toFile().exists() && JOptionPane.showConfirmDialog(this, "Replace " + file.getFileName() + "?",
                "Save", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            CsvFile.save(model.inputs(), file);
        } catch (IOException e) {
            showError("The file cannot be written: " + e.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ----- Showing and editing cells -----

    private static class ValueRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus,
                                                       int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            // Texts of the user must not be interpreted as HTML.
            putClientProperty("html.disable", true);
            setHorizontalAlignment(value instanceof Value.Num ? RIGHT
                    : value instanceof Value.Logical || value instanceof Value.Problem ? CENTER : LEFT);
            setForeground(value instanceof Value.Problem ? new Color(190, 30, 30)
                    : selected ? table.getSelectionForeground() : table.getForeground());
            setToolTipText(value instanceof Value.Problem(_, var message) ? message : null);
            return this;
        }
    }

    // The table shows the value, but the user edits the formula.
    private class InputEditor extends DefaultCellEditor {

        private InputEditor() {
            super(new JTextField());
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean selected, int row,
                                                     int column) {
            return super.getTableCellEditorComponent(table, model.input(row, column), selected, row, column);
        }
    }
}
