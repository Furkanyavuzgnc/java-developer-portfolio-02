// 092-TotpAuthenticatorApp.java
// Author: Furkan Yavuz Genç
// Description: A console program that plays both sides: the authenticator
// app and the login of a website.

import totp.Base32;
import totp.LoginGuard;
import totp.SetupLink;
import totp.Totp;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class TotpAuthenticatorApp {

    private static final Scanner scanner = new Scanner(System.in);
    private static final Totp totp = new Totp();

    // The secret is random and is forgotten when the program ends.
    private static byte[] secret = LoginGuard.newSecret();
    private static LoginGuard guard = new LoginGuard(totp, secret, Clock.systemUTC());

    public static void main(String[] args) {

        try {
            boolean running = true;

            while (running) {

                System.out.println("\n===== TOTP AUTHENTICATOR =====");
                System.out.println("1. Show the Current Code");
                System.out.println("2. Log In with a Code");
                System.out.println("3. Show the Secret for an App");
                System.out.println("4. Use Another Secret");
                System.out.println("5. Check the RFC 6238 Examples");
                System.out.println("6. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> showCode();
                        case "2" -> logIn();
                        case "3" -> {
                            System.out.println("Secret: " + Base32.encode(secret));
                            System.out.println("Link  : " + SetupLink.create("Java Portfolio", "demo", secret, totp));
                        }
                        case "4" -> changeSecret();
                        case "5" -> checkExamples();
                        case "6" -> running = false;
                        default -> System.out.println("Invalid choice! Please select 1-6.");
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }

        System.out.println("Goodbye!");
    }

    private static void showCode() {

        Instant now = Instant.now();
        String code = totp.codeAt(secret, now);
        System.out.println("Code: " + code.substring(0, 3) + " " + code.substring(3)
                + "  (valid for " + totp.secondsLeft(now) + " more seconds)");
    }

    private static void logIn() {

        System.out.println(switch (guard.check(readLine("Code: "))) {
            case ACCEPTED -> "Welcome! The code is correct.";
            case WRONG_CODE -> "The code is wrong.";
            case ALREADY_USED -> "This code was already used. Please wait for the next one.";
            case LOCKED -> "Too many attempts. Please wait one minute.";
        });
    }

    private static void changeSecret() {

        String text = readLine("Base32 secret (Enter = new random secret): ");
        byte[] newSecret = text.isEmpty() ? LoginGuard.newSecret() : Base32.decode(text);

        if (newSecret.length < 10) {
            throw new IllegalArgumentException("The secret must have at least 16 letters.");
        }

        secret = newSecret;
        guard = new LoginGuard(totp, secret, Clock.systemUTC());
        System.out.println("The secret was changed.");
    }

    // The official test values of the standard. This secret is public.
    private static void checkExamples() {

        byte[] example = "12345678901234567890".getBytes();
        Totp eightDigits = new Totp(Totp.Algorithm.SHA1, 8, Duration.ofSeconds(30));

        long[] seconds = {59, 1111111109, 1111111111, 1234567890, 2000000000, 20000000000L};
        String[] expected = {"94287082", "07081804", "14050471", "89005924", "69279037", "65353130"};

        for (int i = 0; i < seconds.length; i++) {
            Instant time = Instant.ofEpochSecond(seconds[i]);
            String code = eightDigits.codeAt(example, time);
            System.out.println(time + "  " + code + "  " + (code.equals(expected[i]) ? "OK" : "WRONG"));
        }
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
