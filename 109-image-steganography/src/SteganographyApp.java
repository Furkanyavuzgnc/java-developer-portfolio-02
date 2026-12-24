// 109-SteganographyApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

import stego.SampleImage;
import stego.StegoException;
import stego.Steganography;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class SteganographyApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== IMAGE STEGANOGRAPHY =====");

        try {
            while (true) {

                System.out.println("\n1. Create a Sample Image");
                System.out.println("2. Hide a Message");
                System.out.println("3. Read a Message");
                System.out.println("4. Compare Two Images");
                System.out.println("5. Save a Picture of the Lowest Bits");
                System.out.println("6. Exit");

                try {
                    switch (readLine("Enter your choice: ")) {
                        case "1" -> save(SampleImage.create(), readLine("Save as (.png): "));
                        case "2" -> hide();
                        case "3" -> {
                            BufferedImage image = load(readLine("Image: "));
                            byte[] data = Steganography.reveal(image, readLine("Key (can be empty): "));
                            System.out.println("Message: " + new String(data, StandardCharsets.UTF_8));
                        }
                        case "4" -> compare();
                        case "5" -> save(Steganography.lowestBits(load(readLine("Image: "))),
                                readLine("Save as (.png): "));
                        case "6" -> {
                            System.out.println("Goodbye!");
                            return;
                        }
                        default -> System.out.println("Invalid choice! Please select 1-6.");
                    }
                } catch (StegoException | IOException e) {
                    System.out.println("Error: " + e.getMessage());
                } catch (InvalidPathException e) {
                    System.out.println("Error: This is not a valid file name.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void hide() throws IOException, StegoException {

        BufferedImage image = load(readLine("Image: "));
        System.out.println("The image has space for " + Steganography.capacity(image) + " bytes.");

        byte[] message = readLine("Message: ").getBytes(StandardCharsets.UTF_8);
        String key = readLine("Key (can be empty): ");
        save(Steganography.hide(image, message, key), readLine("Save as (.png): "));
    }

    private static void compare() throws IOException, StegoException {

        BufferedImage first = load(readLine("First image: "));
        BufferedImage second = load(readLine("Second image: "));

        if (first.getWidth() != second.getWidth() || first.getHeight() != second.getHeight()) {
            throw new StegoException("The images have different sizes.");
        }

        long values = 3L * first.getWidth() * first.getHeight();
        long changes = Steganography.countChanges(first, second);
        System.out.printf(Locale.ROOT, "%d of %d color values are different (%.2f%%).%n",
                changes, values, 100.0 * changes / values);
    }

    private static BufferedImage load(String name) throws IOException, StegoException {

        Path file = Path.of(name);

        if (!Files.isRegularFile(file)) {
            throw new StegoException("The file does not exist: " + name);
        }

        BufferedImage image = ImageIO.read(file.toFile());

        if (image == null) {
            throw new StegoException("This is not a supported image.");
        }

        return image;
    }

    // JPEG changes the colors when saving and would destroy the message. PNG
    // keeps every bit.
    private static void save(BufferedImage image, String name) throws IOException, StegoException {

        if (!name.toLowerCase(Locale.ROOT).endsWith(".png")) {
            throw new StegoException("The name must end with .png.");
        }

        Path file = Path.of(name);

        if (Files.exists(file)) {
            throw new StegoException("The file already exists: " + name);
        }

        ImageIO.write(image, "png", file.toFile());
        System.out.println("Saved: " + file.toAbsolutePath());
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
