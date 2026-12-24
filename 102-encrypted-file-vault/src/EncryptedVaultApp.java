// 102-EncryptedVaultApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu of the vault.

import vault.Vault;
import vault.VaultEntry;
import vault.VaultException;

import java.io.Console;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class EncryptedVaultApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        Path folder = Path.of(args.length > 0 ? args[0] : "my-vault");

        System.out.println("===== ENCRYPTED FILE VAULT =====");
        System.out.println("Vault folder: " + folder.toAbsolutePath());
        System.out.println("If you forget the password, nobody can restore the files.");

        try (Vault vault = unlock(folder)) {
            runMenu(vault);
        } catch (NoSuchElementException e) {
            System.out.println();
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }

        System.out.println("The vault is locked. Goodbye!");
    }

    private static Vault unlock(Path folder) throws IOException {

        if (Vault.exists(folder)) {
            char[] password = readPassword("Password: ");
            try {
                return Vault.open(folder, password);
            } finally {
                Arrays.fill(password, ' ');
            }
        }

        System.out.println("A new vault will be created.");
        char[] password = readNewPassword();

        try {
            return Vault.create(folder, password);
        } finally {
            Arrays.fill(password, ' ');
        }
    }

    private static void runMenu(Vault vault) {

        while (true) {

            System.out.println("\n1. List Files");
            System.out.println("2. Add a File");
            System.out.println("3. Extract a File");
            System.out.println("4. Remove a File");
            System.out.println("5. Change the Password");
            System.out.println("6. Lock and Exit");

            try {
                switch (readLine("Enter your choice: ")) {
                    case "1" -> list(vault);
                    case "2" -> {
                        VaultEntry entry = vault.add(Path.of(readLine("File: ")));
                        System.out.println(entry.name() + " was encrypted. The original file still exists.");
                    }
                    case "3" -> {
                        String name = readLine("Name in the vault: ");
                        vault.extract(name, Path.of(readLine("Save as: ")));
                        System.out.println("The file was decrypted.");
                    }
                    case "4" -> {
                        String name = readLine("Name in the vault: ");
                        if (readLine("Delete it permanently? (yes/no): ").equalsIgnoreCase("yes")) {
                            vault.remove(name);
                            System.out.println("The file was removed.");
                        }
                    }
                    case "5" -> {
                        char[] password = readNewPassword();
                        vault.changePassword(password);
                        Arrays.fill(password, ' ');
                        System.out.println("The password was changed.");
                    }
                    case "6" -> {
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-6.");
                }
            } catch (NoSuchFileException e) {
                System.out.println("Error: The file does not exist: " + e.getFile());
            } catch (FileAlreadyExistsException e) {
                System.out.println("Error: The file already exists: " + e.getFile());
            } catch (InvalidPathException e) {
                System.out.println("Error: This is not a valid file name.");
            } catch (IOException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void list(Vault vault) {

        if (vault.entries().isEmpty()) {
            System.out.println("The vault is empty.");
        }

        for (VaultEntry entry : vault.entries()) {
            System.out.printf("%-30s %12d bytes  %s%n", entry.name(), entry.size(), entry.addedAt());
        }
    }

    private static char[] readNewPassword() throws VaultException {

        char[] first = readPassword("New password (at least " + Vault.MIN_PASSWORD_LENGTH + " characters): ");
        char[] second = readPassword("Repeat the password: ");

        try {
            if (!Arrays.equals(first, second)) {
                Arrays.fill(first, ' ');
                throw new VaultException("The passwords are different.");
            }
            return first;
        } finally {
            Arrays.fill(second, ' ');
        }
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
