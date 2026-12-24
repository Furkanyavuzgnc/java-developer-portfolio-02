// 063-HexDumpViewerApp.java
// Author: Furkan Yavuz Genç
// Description: A console viewer for binary files with paging, searching,
// text extraction and comparison. The file can be given as an argument.

import hexdump.BinaryFile;
import hexdump.HexFormatter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

public class HexDumpViewerApp {

    private static final int LINES_PER_PAGE = 16;
    private static final int MAX_RESULTS = 20;

    private static BinaryFile file;
    private static long offset;

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.println("===== HEX DUMP VIEWER =====");
        showHelp();

        if (args.length > 0) {
            execute("open " + String.join(" ", args));
        }

        while (true) {

            System.out.print("\n> ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String command = scanner.nextLine().trim();

            if (command.equals("exit")) {
                break;
            }

            execute(command);
        }

        System.out.println("Goodbye!");
    }

    private static void showHelp() {

        System.out.println("""
                Commands:
                  open <file>          open a file and show its first page
                  next, back           show the next or previous page
                  goto <hex offset>    jump to an offset, for example: goto 1F0
                  find <text>          search for text
                  findhex <bytes>      search for bytes, for example: findhex 0D 0A
                  strings              show readable text inside the file
                  compare <file>       find the first difference to another file
                  help, exit""");
    }

    private static void execute(String line) {

        String[] parts = line.split("\\s+", 2);
        String argument = parts.length == 2 ? parts[1] : "";

        try {
            switch (parts[0]) {
                case "" -> { }
                case "help" -> showHelp();
                case "open" -> open(argument);
                case "next" -> showPage(offset + pageSize());
                case "back" -> showPage(Math.max(0, offset - pageSize()));
                case "goto" -> showPage(Long.parseLong(argument, 16));
                case "find" -> search(argument.getBytes(StandardCharsets.UTF_8));
                case "findhex" -> search(HexFormatter.parseHex(argument));
                case "strings" -> requireFile().strings(MAX_RESULTS)
                        .forEach(text -> System.out.println("  " + text));
                case "compare" -> compare(argument);
                default -> System.out.println("Unknown command. Type 'help'.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: The offset must be a hex number, for example 1F0.");
        } catch (InvalidPathException e) {
            System.out.println("Error: This is not a valid file name.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (IOException e) {
            System.out.println("Error: The file could not be read. " + e.getMessage());
        }
    }

    private static void open(String name) throws IOException {

        file = new BinaryFile(Path.of(name));
        System.out.println("File: " + file.path().getFileName());
        System.out.println("Size: " + file.size() + " bytes");
        System.out.println("Type: " + file.type());
        showPage(0);
    }

    private static void showPage(long newOffset) throws IOException {

        if (newOffset < 0) {
            throw new IllegalArgumentException("The offset cannot be negative.");
        }

        List<String> lines = requireFile().dump(newOffset, LINES_PER_PAGE);

        if (lines.isEmpty()) {
            System.out.println("There is nothing to show at this position.");
            return;
        }

        offset = newOffset;
        lines.forEach(System.out::println);
    }

    private static void search(byte[] pattern) throws IOException {

        if (pattern.length == 0) {
            throw new IllegalArgumentException("Please enter what you want to find.");
        }

        List<Long> offsets = requireFile().find(pattern, MAX_RESULTS);

        System.out.println(offsets.isEmpty() ? "Not found."
                : "Found at (first " + MAX_RESULTS + " results at most):");
        offsets.forEach(position -> System.out.printf("  %08X%n", position));
    }

    private static void compare(String name) throws IOException {

        long difference = requireFile().compare(new BinaryFile(Path.of(name)));

        System.out.println(difference == -1 ? "Both files are identical."
                : String.format("The first difference is at offset %08X.", difference));
    }

    private static int pageSize() {
        return LINES_PER_PAGE * HexFormatter.BYTES_PER_LINE;
    }

    private static BinaryFile requireFile() {

        if (file == null) {
            throw new IllegalStateException("Please open a file first.");
        }

        return file;
    }
}
