// 056-CipherToolkitApp.java
// Author: Furkan Yavuz Genç
// Description: A console menu for encrypting and decrypting text with
// classic ciphers and for breaking the Caesar cipher.

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class CipherToolkitApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("Classic ciphers are for learning only. They do not protect real data.");

        try {
            boolean running = true;

            while (running) {
                showMenu();
                running = runChoice(readLine("Enter your choice: "));
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void showMenu() {

        System.out.println("\n===== CLASSIC CIPHER TOOLKIT =====");
        System.out.println("1. Encrypt Text");
        System.out.println("2. Decrypt Text");
        System.out.println("3. Break a Caesar Cipher");
        System.out.println("4. Show Letter Frequencies");
        System.out.println("5. Exit");
    }

    private static boolean runChoice(String choice) {

        try {
            switch (choice) {
                case "1" -> {
                    Cipher cipher = chooseCipher();
                    System.out.println(cipher.name() + ": "
                            + cipher.encrypt(readLine("Text to encrypt: ")));
                }
                case "2" -> {
                    Cipher cipher = chooseCipher();
                    System.out.println(cipher.name() + ": "
                            + cipher.decrypt(readLine("Text to decrypt: ")));
                }
                case "3" -> breakCaesar();
                case "4" -> CaesarBreaker.printFrequencies(readLine("Text: "));
                case "5" -> {
                    return false;
                }
                default -> System.out.println("Invalid choice! Please select 1-5.");
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: The shift must be a whole number.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }

        return true;
    }

    // The rest of the program only knows the Cipher interface.
    private static Cipher chooseCipher() {

        System.out.println("1. Caesar   2. Vigenere   3. Atbash");

        return switch (readLine("Choose a cipher: ")) {
            case "1" -> new CaesarCipher(Integer.parseInt(readLine("Shift: ")));
            case "2" -> new VigenereCipher(readLine("Keyword: "));
            case "3" -> new AtbashCipher();
            default -> throw new IllegalArgumentException("There is no such cipher.");
        };
    }

    private static void breakCaesar() {

        List<CaesarBreaker.Guess> guesses = CaesarBreaker.guess(readLine("Encrypted text: "));

        System.out.println("\nMost likely results:");

        for (CaesarBreaker.Guess guess : guesses.subList(0, 3)) {
            System.out.println("  shift " + guess.shift() + ": " + guess.text());
        }

        System.out.println("Longer texts give more reliable results.");
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
