// 101-HuffmanCompressorApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu for compressing files and showing the codes
// of a text.

import huffman.HuffmanCompressor;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class HuffmanCompressorApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final HuffmanCompressor compressor = new HuffmanCompressor();

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== HUFFMAN FILE COMPRESSOR =====");
                System.out.println("1. Show the Codes of a Text");
                System.out.println("2. Compress a File");
                System.out.println("3. Restore a File");
                System.out.println("4. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> showCodes();
                        case "2" -> compress();
                        case "3" -> restore();
                        case "4" -> running = false;
                        default -> System.out.println("Invalid choice! Please select 1-4.");
                    }
                } catch (NoSuchFileException e) {
                    System.out.println("Error: The file does not exist: " + e.getFile());
                } catch (FileAlreadyExistsException e) {
                    System.out.println("Error: The file already exists: " + e.getFile());
                } catch (IOException e) {
                    System.out.println("Error: " + e.getMessage());
                } catch (InvalidPathException e) {
                    System.out.println("Error: This is not a valid file name.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void showCodes() throws IOException {

        String text = readLine("Text: ");

        if (text.isEmpty()) {
            System.out.println("Error: The text is empty.");
            return;
        }

        Map<Character, String> codes = HuffmanCompressor.codesFor(text);
        int bits = 0;

        System.out.printf("%n%-6s %6s  %s%n", "Letter", "Count", "Code");

        for (Map.Entry<Character, String> entry : codes.entrySet()) {
            long count = text.chars().filter(symbol -> symbol == entry.getKey()).count();
            bits += (int) count * entry.getValue().length();
            System.out.printf("'%s' %8d  %s%n", entry.getKey(), count, entry.getValue());
        }

        System.out.println("The text needs " + bits + " bits instead of " + text.length() * 8 + ".");
    }

    private static void compress() throws IOException {

        Path source = Path.of(readLine("File: "));
        Path target = Path.of(source + ".huf");
        requireNew(target);

        compressor.compress(source, target);

        long before = Files.size(source);
        long after = Files.size(target);
        System.out.println("Created " + target);
        System.out.printf(Locale.ROOT, "%d -> %d bytes (%.1f%%)%n", before, after,
                before == 0 ? 0 : 100.0 * after / before);

        if (after >= before) {
            System.out.println("The file did not become smaller. Images and archives are already compressed.");
        }
    }

    private static void restore() throws IOException {

        Path source = Path.of(readLine("File (.huf): "));
        Path target = Path.of(readLine("Name of the restored file: "));

        requireNew(target);

        try {
            compressor.decompress(source, target);
        } catch (IOException e) {
            // Do not leave an incomplete file behind.
            Files.deleteIfExists(target);
            throw e;
        }

        System.out.println("Restored " + Files.size(target) + " bytes. The checksum is correct.");
    }

    // Never overwrite a file without asking.
    private static void requireNew(Path target) throws IOException {
        if (Files.exists(target)) {
            throw new FileAlreadyExistsException(target.toString());
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
