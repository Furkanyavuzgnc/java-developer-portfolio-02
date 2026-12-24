// 108-ProcessFile.java
// Author: Furkan Yavuz Genç
// Description: Reads processes from a text file.

package scheduling;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ProcessFile {

    private ProcessFile() {
    }

    public static List<ProcessSpec> read(Path file) throws IOException {

        List<ProcessSpec> processes = new ArrayList<>();
        Set<String> names = new HashSet<>();
        int number = 0;

        for (String line : Files.readAllLines(file)) {

            number++;
            String content = line.strip();

            if (content.isEmpty() || content.startsWith("#")) {
                continue;
            }

            String[] parts = content.split("\\s+");

            try {
                if (parts.length != 4) {
                    throw new IllegalArgumentException("Expected: name arrival burst priority");
                }
                if (!names.add(parts[0])) {
                    throw new IllegalArgumentException("The name " + parts[0] + " is used twice.");
                }
                processes.add(new ProcessSpec(parts[0], Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2]), Integer.parseInt(parts[3])));
            } catch (NumberFormatException e) {
                throw new IOException("Line " + number + ": arrival, burst and priority must be numbers.");
            } catch (IllegalArgumentException e) {
                throw new IOException("Line " + number + ": " + e.getMessage());
            }
        }

        if (processes.isEmpty()) {
            throw new IOException("The file contains no processes.");
        }

        return processes;
    }
}
