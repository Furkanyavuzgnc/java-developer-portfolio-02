// 071-DuplicateFileFinderApp.java
// Author: Furkan Yavuz Genç
// Description: The console interface of the duplicate finder. It only
// reports files and never deletes anything.

import finder.DemoFolder;
import finder.DuplicateFinder;
import finder.DuplicateGroup;
import finder.ScanReport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Scanner;

public class DuplicateFileFinderApp {

    private static final int MAX_GROUPS = 20;

    public static void main(String[] args) {

        System.out.println("===== DUPLICATE FILE FINDER =====");
        System.out.println("This program only shows duplicates. It never deletes files.");

        if (args.length > 0) {
            scan(String.join(" ", args), 1);
            return;
        }

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.print("\nFolder to scan ('demo' for an example, 'exit' to stop): ");

            if (!scanner.hasNextLine()) {
                break;
            }

            String folder = scanner.nextLine().trim();

            if (folder.equals("exit")) {
                break;
            }

            if (folder.equals("demo")) {
                try {
                    folder = DemoFolder.create().toString();
                } catch (IOException e) {
                    System.out.println("Error: The demo folder could not be created.");
                    continue;
                }
            }

            scan(folder, readMinimumSize(scanner));
        }

        System.out.println("Goodbye!");
    }

    private static long readMinimumSize(Scanner scanner) {

        System.out.print("Ignore files smaller than (KB, Enter = 0): ");

        try {
            return Long.parseLong(scanner.nextLine().trim()) * 1024;
        } catch (RuntimeException e) {
            // Empty or invalid input means that no file is ignored.
            return 1;
        }
    }

    private static void scan(String name, long minimumSize) {

        try {
            Path folder = Path.of(name);

            if (!Files.isDirectory(folder)) {
                System.out.println("Error: This folder does not exist.");
                return;
            }

            long start = System.nanoTime();
            ScanReport report = new DuplicateFinder(minimumSize).scan(folder);
            long milliseconds = (System.nanoTime() - start) / 1_000_000;

            printReport(folder, report, milliseconds);
        } catch (InvalidPathException e) {
            System.out.println("Error: This is not a valid folder name.");
        } catch (IOException e) {
            System.out.println("Error: The folder could not be read. " + e.getMessage());
        }
    }

    private static void printReport(Path folder, ScanReport report, long milliseconds) {

        int number = 1;

        for (DuplicateGroup group : report.groups()) {

            if (number > MAX_GROUPS) {
                System.out.println("\n... and " + (report.groups().size() - MAX_GROUPS) + " more groups.");
                break;
            }

            System.out.println("\nGroup " + number++ + ": " + group.files().size() + " files with "
                    + formatSize(group.fileSize()) + " each");
            group.files().forEach(file -> System.out.println("  " + folder.relativize(file)));
        }

        System.out.println("\nScanned files        : " + report.scannedFiles());
        System.out.println("With a shared size   : " + report.sameSizeFiles());
        System.out.println("Completely compared  : " + report.fullyHashedFiles());
        System.out.println("Duplicate groups     : " + report.groups().size());
        System.out.println("Wasted space         : " + formatSize(report.wastedBytes()));
        System.out.println("Time                 : " + milliseconds + " ms");

        if (!report.unreadable().isEmpty()) {
            System.out.println("Not readable         : " + report.unreadable().size() + " files or folders");
        }
    }

    private static String formatSize(long bytes) {

        String[] units = {"bytes", "KB", "MB", "GB", "TB"};
        double size = bytes;
        int unit = 0;

        while (size >= 1024 && unit < units.length - 1) {
            size /= 1024;
            unit++;
        }

        return unit == 0 ? bytes + " bytes" : String.format(Locale.ROOT, "%.1f %s", size, units[unit]);
    }
}
