// 123-SignatureToolApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

import signing.FileSigner;
import signing.FileSigner.Result;
import signing.Keys;
import signing.SigningException;

import java.io.Console;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class SignatureToolApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== DIGITAL SIGNATURE TOOL =====");

        try {
            while (true) {

                System.out.println("\n1. Create a Key Pair");
                System.out.println("2. Sign a File");
                System.out.println("3. Verify a Signature");
                System.out.println("4. Show the Fingerprint of a Public Key");
                System.out.println("5. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> createKeys();
                        case "2" -> sign();
                        case "3" -> verify();
                        case "4" -> System.out.println(Keys.fingerprint(
                                Keys.loadPublic(Path.of(readLine("Public key: ")))));
                        case "5" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Invalid choice! Please select 1-5.");
                    }
                } catch (SigningException e) {
                    System.out.println("Error: " + e.getMessage());
                } catch (NoSuchFileException e) {
                    System.out.println("Error: The file does not exist: " + e.getFile());
                } catch (FileAlreadyExistsException e) {
                    System.out.println("Error: The file already exists and is not replaced: " + e.getFile());
                } catch (IOException | InvalidPathException e) {
                    System.out.println("Error: The file cannot be used: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void createKeys() throws IOException, SigningException {

        String name = readLine("Name of the key (for example anna): ");

        if (!name.matches("[A-Za-z0-9_-]{1,40}")) {
            throw new SigningException("Only letters, digits, - and _ are allowed.");
        }

        Path folder = Files.createDirectories(Path.of("keys"));
        Path privateFile = folder.resolve(name + ".key");
        Path publicFile = folder.resolve(name + ".pub");

        if (Files.exists(publicFile)) {
            throw new FileAlreadyExistsException(publicFile.toString());
        }

        char[] password = readPassword("Password for the private key: ");

        try {
            KeyPair keys = Keys.create();
            Keys.savePrivate(keys.getPrivate(), password, privateFile);
            Keys.savePublic(keys.getPublic(), publicFile);
            System.out.println("Private key: " + privateFile + " (keep it secret)");
            System.out.println("Public key:  " + publicFile + " (give it to others)");
            System.out.println("Fingerprint: " + Keys.fingerprint(keys.getPublic()));
        } finally {
            Arrays.fill(password, ' ');
        }
    }

    private static void sign() throws IOException, SigningException {

        Path file = Path.of(readLine("File: "));
        Path keyFile = Path.of(readLine("Private key: "));
        char[] password = readPassword("Password: ");

        try {
            PrivateKey key = Keys.loadPrivate(keyFile, password);
            Path signature = signatureOf(file);
            FileSigner.sign(file, key, signature, Instant.now());
            System.out.println("Signature: " + signature);
        } finally {
            Arrays.fill(password, ' ');
        }
    }

    private static void verify() throws IOException, SigningException {

        Path file = Path.of(readLine("File: "));
        var key = Keys.loadPublic(Path.of(readLine("Public key: ")));

        switch (FileSigner.verify(file, signatureOf(file), key)) {
            case Result.Valid(var time) -> {
                System.out.println("VALID. The file is unchanged since it was signed.");
                System.out.println("Claimed time of the signature: " + time);
                System.out.println("Fingerprint of the key: " + Keys.fingerprint(key));
            }
            case Result.Invalid(var reason) -> System.out.println("NOT VALID! " + reason);
        }
    }

    private static Path signatureOf(Path file) {
        return Path.of(file + ".sig");
    }

    // A real terminal hides the password. The console of an IDE cannot do this.
    private static char[] readPassword(String prompt) {

        Console console = System.console();

        if (console != null && console.isTerminal()) {
            char[] password = console.readPassword(prompt);
            if (password == null) {
                throw new NoSuchElementException();
            }
            return password;
        }

        System.out.println("(Warning: the password is visible while typing.)");
        System.out.print(prompt);
        return scanner.nextLine().toCharArray();
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
