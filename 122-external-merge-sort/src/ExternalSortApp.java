// 122-ExternalSortApp.java
// Author: Furkan Yavuz Genç
// Description: The command line program.

import sorting.ExternalMergeSort;
import sorting.SortOptions;
import sorting.SortReport;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class ExternalSortApp {

    private static final String HELP = """
            Usage: java -cp out ExternalSortApp [options] <source> <target>
              -n            Sort by number instead of text
              -r            Reverse order
              -i            Ignore upper and lower case
              -u            Remove repeated lines
              -m <MB>       Memory for lines (default: 64)
              -f <files>    Maximum number of files to merge at once (default: 64)
            Create a test file: java -cp out ExternalSortApp --create <file> <million lines>""";

    public static void main(String[] args) {
        try {
            if (args.length == 0) {
                System.out.println("===== EXTERNAL MERGE SORT =====");
                System.out.println(HELP);
                runExample();
            } else if (args[0].equals("--create") && args.length == 3 && args[2].matches("[1-9]\\d?")) {
                createFile(Path.of(args[1]), Integer.parseInt(args[2]) * 1_000_000);
            } else {
                sort(args);
            }
        } catch (NoSuchFileException e) {
            System.out.println("Error: The file or folder does not exist: " + e.getFile());
        } catch (CharacterCodingException e) {
            System.out.println("Error: Only UTF-8 text files can be sorted.");
        } catch (IOException | InvalidPathException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void sort(String[] args) throws IOException {

        List<String> files = new ArrayList<>();
        boolean numeric = false;
        boolean reverse = false;
        boolean ignoreCase = false;
        boolean unique = false;
        int memory = 64;
        int open = 64;

        try {
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "-n" -> numeric = true;
                    case "-r" -> reverse = true;
                    case "-i" -> ignoreCase = true;
                    case "-u" -> unique = true;
                    case "-m" -> memory = Integer.parseInt(args[++i]);
                    case "-f" -> open = Integer.parseInt(args[++i]);
                    default -> files.add(args[i]);
                }
            }

            if (files.size() == 2) {
                run(new SortOptions(numeric, reverse, ignoreCase, unique, memory * 1024L * 1024, open),
                        Path.of(files.get(0)), Path.of(files.get(1)));
                return;
            }
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            // Show the help below.
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
            return;
        }

        System.out.println(HELP);
    }

    private static void run(SortOptions options, Path source, Path target) throws IOException {
        SortReport report = new ExternalMergeSort(options).sort(source, target);
        System.out.printf(Locale.ROOT, "%,d lines read, %,d written, %d sorted runs, %d merge rounds, %,d ms%n",
                report.linesRead(), report.linesWritten(), report.runs(), report.mergeRounds(), report.millis());
    }

    private static void runExample() throws IOException {

        Path source = Path.of("data", "numbers.txt");
        Path target = Path.of("data", "sorted.txt");
        Files.createDirectories(source.getParent());

        System.out.println("\nExample with 1 MB of memory:");
        createFile(source, 200_000);
        run(new SortOptions(true, false, false, false, 1024 * 1024, 8), source, target);

        try (var lines = Files.lines(target)) {
            System.out.println("The first lines: " + lines.limit(5).toList());
        }
    }

    private static void createFile(Path file, int lines) throws IOException {

        Random random = new Random();

        try (BufferedWriter writer = Files.newBufferedWriter(file)) {
            for (int i = 0; i < lines; i++) {
                writer.write(Integer.toString(random.nextInt()));
                writer.write('\n');
            }
        }

        System.out.printf(Locale.ROOT, "Created %s with %,d lines (%,d KB).%n", file, lines, Files.size(file) / 1024);
    }
}
