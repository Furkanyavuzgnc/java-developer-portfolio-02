// 107-SpellCheckerApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

import spelling.BkTree;
import spelling.SpellChecker;
import spelling.SpellChecker.Mistake;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class SpellCheckerApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final SpellChecker checker = new SpellChecker();

    public static void main(String[] args) {

        Path dictionary = Path.of(args.length > 0 ? args[0] : "data/words.txt");

        try {
            checker.load(dictionary);
        } catch (IOException e) {
            System.out.println("The dictionary cannot be read: " + dictionary.toAbsolutePath());
            return;
        }

        System.out.println("===== SPELL CHECKER =====");
        System.out.println(checker.tree().size() + " words were loaded.");

        try {
            while (true) {

                System.out.println("\n1. Check a Sentence");
                System.out.println("2. Check a File");
                System.out.println("3. Add a Word for This Session");
                System.out.println("4. Show the Work of the BK-Tree");
                System.out.println("5. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> report(List.of(readLine("Sentence: ")));
                    case "2" -> checkFile();
                    case "3" -> addWord();
                    case "4" -> showWork();
                    case "5" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-5.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void checkFile() {

        String file = readLine("File (empty = data/letter.txt): ");

        try {
            report(Files.readAllLines(Path.of(file.isEmpty() ? "data/letter.txt" : file)));
        } catch (NoSuchFileException | InvalidPathException e) {
            System.out.println("Error: The file does not exist.");
        } catch (IOException e) {
            System.out.println("Error: The file is not a readable UTF-8 text file.");
        }
    }

    private static void report(List<String> lines) {

        List<Mistake> mistakes = checker.check(lines);

        for (Mistake mistake : mistakes) {
            System.out.printf("Line %d, column %d: %s -> %s%n", mistake.line(), mistake.column(), mistake.word(),
                    mistake.suggestions().isEmpty() ? "(no suggestion)" : String.join(", ", mistake.suggestions()));
        }

        System.out.println(mistakes.isEmpty() ? "No mistakes found." : mistakes.size() + " unknown words found.");
    }

    private static void addWord() {

        String word = readLine("Word: ");

        if (!word.matches("\\p{L}+(['’]\\p{L}+)*")) {
            System.out.println("A word must only contain letters.");
            return;
        }

        System.out.println(checker.add(word) ? "The word was added." : "The word is already known.");
    }

    private static void showWork() {

        String word = readLine("Word: ").toLowerCase(Locale.ROOT);

        for (int limit = 0; limit <= 3; limit++) {
            BkTree.Result result = checker.tree().search(word, limit);
            System.out.printf("Distance %d: %3d words found, %d of %d words compared%n",
                    limit, result.words().size(), result.compared(), checker.tree().size());
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
