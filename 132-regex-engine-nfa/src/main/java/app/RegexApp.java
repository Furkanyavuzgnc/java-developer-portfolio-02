// 132-RegexApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

package app;

import regex.Match;
import regex.Regex;
import regex.RegexSyntaxException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.regex.Pattern;

public class RegexApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static Regex regex = Regex.compile("(\\w+)@(\\w+)\\.com");

    public static void main(String[] args) {

        System.out.println("===== REGEX ENGINE =====");

        try {
            while (true) {

                System.out.println("\nPattern: " + regex);
                System.out.println("1. Change the Pattern");
                System.out.println("2. Test a Complete Text");
                System.out.println("3. Find All Matches");
                System.out.println("4. Show the Automaton");
                System.out.println("5. Race Against java.util.regex");
                System.out.println("6. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> changePattern();
                    case "2" -> testText();
                    case "3" -> findAll();
                    case "4" -> regex.describe().forEach(System.out::println);
                    case "5" -> race();
                    case "6" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-6.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void changePattern() {
        String pattern = readLine("New pattern: ");
        try {
            regex = Regex.compile(pattern);
        } catch (RegexSyntaxException e) {
            System.out.println("  " + pattern);
            System.out.println("  " + " ".repeat(e.position()) + "^");
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void testText() {
        regex.match(readLine("Text: ")).ifPresentOrElse(match -> {
            System.out.println("The pattern matches.");
            printGroups(match);
        }, () -> System.out.println("The pattern does not match."));
    }

    private static void findAll() {

        String text = readLine("Text: ");
        List<Match> matches = regex.findAll(text);

        System.out.println(matches.size() + " matches");

        for (Match match : matches) {
            System.out.println("  " + match.start() + "-" + match.end() + ": \"" + match.value() + "\"");
            printGroups(match);
        }
    }

    private static void printGroups(Match match) {
        for (int i = 1; i <= match.groupCount(); i++) {
            System.out.println("    group " + i + ": " + (match.group(i) == null ? "-" : "\"" + match.group(i) + "\""));
        }
    }

    // For each a? there are two possibilities. Only the very last combination
    // that java.util.regex tries is the correct one: all of them empty.
    private static void race() {

        System.out.println("\nn times a?, then n times a. For n = 3: a?a?a?aaa with the text aaa");
        System.out.printf("%7s %14s %18s%n", "n", "This engine", "java.util.regex");

        for (int n = 5; n <= 25; n += 4) {
            String text = "a".repeat(n);
            Regex own = Regex.compile("a?".repeat(n) + text);
            Pattern java = Pattern.compile("a?".repeat(n) + text);
            long start = System.nanoTime();
            own.matches(text);
            long middle = System.nanoTime();
            java.matcher(text).matches();
            long end = System.nanoTime();
            System.out.printf("%7d %11d us %15d us%n", n, (middle - start) / 1000, (end - middle) / 1000);
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine();
    }
}
