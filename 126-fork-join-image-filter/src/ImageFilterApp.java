// 126-ImageFilterApp.java
// Author: Furkan Yavuz Genç
// Description: The console menu.

import filter.Filters;
import filter.ImageFilter;
import filter.Pixels;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.ForkJoinPool;

public class ImageFilterApp {

    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("===== FORK/JOIN IMAGE FILTER =====");

        try {
            while (true) {

                System.out.println("\n1. Create a Sample Image");
                System.out.println("2. Apply a Filter");
                System.out.println("3. Benchmark");
                System.out.println("4. Exit");

                switch (readLine("Enter your choice: ")) {
                    case "1" -> save(SampleImage.create(900, 560), readLine("Save as (.png): "));
                    case "2" -> applyFilter();
                    case "3" -> benchmark();
                    case "4" -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid choice! Please select 1-4.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
        }
    }

    private static void applyFilter() {

        String name = readLine("Image: ");
        BufferedImage image;

        try {
            image = ImageIO.read(new File(name));
        } catch (IOException e) {
            image = null;
        }

        if (image == null) {
            System.out.println("Error: This image cannot be read.");
            return;
        }

        List<ImageFilter> filters = Filters.all();
        System.out.println("Filters: " + String.join(", ", filters.stream().map(ImageFilter::name).toList()));
        String wanted = readLine("Filter: ").toLowerCase(Locale.ROOT);

        for (ImageFilter filter : filters) {
            if (filter.name().equals(wanted)) {
                long start = System.nanoTime();
                Pixels result = filter.apply(Pixels.of(image), ForkJoinPool.commonPool());
                System.out.println("Finished after " + (System.nanoTime() - start) / 1_000_000 + " ms.");
                save(result.toImage(), readLine("Save as (.png): "));
                return;
            }
        }

        System.out.println("Error: There is no filter with this name.");
    }

    private static void save(BufferedImage image, String name) {

        File file = new File(name);

        if (!name.toLowerCase(Locale.ROOT).endsWith(".png") || file.exists()) {
            System.out.println("Error: Please enter a new name that ends with .png.");
            return;
        }

        try {
            ImageIO.write(image, "png", file);
            System.out.println("Saved: " + file.getAbsolutePath());
        } catch (IOException e) {
            System.out.println("Error: The file cannot be written.");
        }
    }

    // The same work with one thread and with all processors.
    private static void benchmark() {

        Pixels image = Pixels.of(SampleImage.create(2400, 1600));
        int processors = Runtime.getRuntime().availableProcessors();
        System.out.printf("%n%-10s %12s %12s %10s%n", "Filter", "1 thread", processors + " threads", "Speedup");

        try (ForkJoinPool single = new ForkJoinPool(1); ForkJoinPool all = new ForkJoinPool(processors)) {
            for (ImageFilter filter : Filters.all()) {

                double slow = measure(filter, image, single);
                double fast = measure(filter, image, all);
                boolean equal = Arrays.equals(filter.apply(image, single).data(), filter.apply(image, all).data());

                System.out.printf(Locale.ROOT, "%-10s %9.1f ms %9.1f ms %9.1fx%s%n", filter.name(), slow, fast,
                        slow / fast, equal ? "" : "  DIFFERENT RESULTS!");
            }
        }
    }

    // The best of several runs. The first ones are slow, because the JVM has
    // not yet compiled the code.
    private static double measure(ImageFilter filter, Pixels image, ForkJoinPool pool) {
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 5; i++) {
            long start = System.nanoTime();
            filter.apply(image, pool);
            best = Math.min(best, (System.nanoTime() - start) / 1e6);
        }
        return best;
    }

    private static String readLine(String prompt) {

        System.out.print(prompt);
        return scanner.nextLine().trim();
    }
}
