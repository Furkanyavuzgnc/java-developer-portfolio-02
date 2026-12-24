// 144-CsvFile.java
// Author: Furkan Yavuz Genç
// Description: Saves the inputs of all cells as a CSV file.

package sheet;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class CsvFile {

    private CsvFile() {
    }

    public static void save(Map<Ref, String> inputs, Path file) throws IOException {

        int rows = inputs.keySet().stream().mapToInt(Ref::row).max().orElse(-1) + 1;
        int columns = inputs.keySet().stream().mapToInt(Ref::column).max().orElse(-1) + 1;
        StringBuilder text = new StringBuilder();

        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                text.append(column > 0 ? "," : "").append(quote(inputs.getOrDefault(new Ref(column, row), "")));
            }
            text.append('\n');
        }

        Files.writeString(file, text);
    }

    private static String quote(String input) {
        return input.matches("(?s).*[\",\r\n].*") ? '"' + input.replace("\"", "\"\"") + '"' : input;
    }

    public static Map<Ref, String> load(Path file) throws IOException {

        String text = Files.readString(file);
        Map<Ref, String> result = new HashMap<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        int column = 0;
        int row = 0;

        for (int i = 0; i <= text.length(); i++) {

            char c = i < text.length() ? text.charAt(i) : '\n';

            if (quoted && i < text.length()) {
                if (c != '"') {
                    cell.append(c);
                } else if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    cell.append(c);
                    i++;
                } else {
                    quoted = false;
                }
            } else if (c == '"' && cell.isEmpty()) {
                quoted = true;
            } else if (c == ',' || c == '\n') {
                if (!cell.isEmpty()) {
                    if (!Ref.exists(column, row)) {
                        throw new IOException("The file has more than " + Ref.COLUMNS + " columns or " + Ref.ROWS
                                + " rows.");
                    }
                    result.put(new Ref(column, row), cell.toString());
                }
                cell.setLength(0);
                column = c == ',' ? column + 1 : 0;
                row += c == '\n' ? 1 : 0;
            } else if (c != '\r') {
                cell.append(c);
            }
        }

        return result;
    }
}
