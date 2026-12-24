// 144-SheetTableModel.java
// Author: Furkan Yavuz Genç
// Description: Connects the sheet with the JTable.

package ui;

import sheet.History;
import sheet.Ref;
import sheet.Sheet;

import javax.swing.table.AbstractTableModel;
import java.util.Map;

class SheetTableModel extends AbstractTableModel {

    private Sheet sheet = new Sheet();
    private History history = new History(sheet);

    @Override
    public int getRowCount() {
        return Ref.ROWS;
    }

    @Override
    public int getColumnCount() {
        return Ref.COLUMNS;
    }

    @Override
    public String getColumnName(int column) {
        return String.valueOf((char) ('A' + column));
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return true;
    }

    @Override
    public Object getValueAt(int row, int column) {
        return sheet.value(new Ref(column, row));
    }

    @Override
    public void setValueAt(Object input, int row, int column) {
        Ref ref = new Ref(column, row);
        if (!sheet.input(ref).equals(input)) {
            change(Map.of(ref, input.toString()));
        }
    }

    String input(int row, int column) {
        return sheet.input(new Ref(column, row));
    }

    Map<Ref, String> inputs() {
        return sheet.inputs();
    }

    // Other cells can have a new value too, so everything is painted again.
    void change(Map<Ref, String> inputs) {
        history.change(inputs);
        repaint();
    }

    void undo() {
        history.undo();
        repaint();
    }

    void redo() {
        history.redo();
        repaint();
    }

    void replaceAll(Map<Ref, String> inputs) {
        sheet = new Sheet();
        history = new History(sheet);
        sheet.setAll(inputs);
        repaint();
    }

    // Unlike fireTableDataChanged, this keeps the selection.
    private void repaint() {
        fireTableRowsUpdated(0, Ref.ROWS - 1);
    }
}
