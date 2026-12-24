// 145-StorageApp.java
// Author: Furkan Yavuz Genç
// Description: A small database console.

import storage.Storage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Random;
import java.util.Scanner;

public class StorageApp {

    private static final String HELP = """
            put <key> <value>      store a value
            get <key>              show a value
            delete <key>           remove a value
            list [from] [to]       show up to 20 entries in order
            commit                 store all changes safely
            rollback               forget all changes since the last commit
            fill <count>           add random entries and measure the time
            stats                  show the size of the tree
            exit                   commit and stop
            """;

    public static void main(String[] args) {

        Path file = Path.of(args.length > 0 ? args[0] : "data.db");
        System.out.println("===== B+ TREE STORAGE =====");

        try (Storage storage = Storage.open(file)) {
            System.out.println("Opened " + file + " with " + storage.size() + " entries.\n\n" + HELP);
            run(storage);
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void run(Storage storage) throws IOException {

        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.print("> ");
            String[] parts;

            try {
                parts = scanner.nextLine().trim().split("\\s+", 3);
            } catch (NoSuchElementException e) {
                System.out.println();
                return;
            }

            String key = parts.length > 1 ? parts[1] : "";

            try {
                switch (parts[0].toLowerCase(Locale.ROOT)) {
                    case "" -> {
                        // Just the next line
                    }
                    case "put" -> {
                        if (parts.length < 3) {
                            System.out.println("Usage: put <key> <value>");
                        } else {
                            Optional<String> old = storage.put(key, parts[2]);
                            System.out.println(old.map(value -> "Replaced: " + value).orElse("Added."));
                        }
                    }
                    case "get" -> System.out.println(storage.get(key).orElse("Not found."));
                    case "delete" -> System.out.println(storage.remove(key).map(value -> "Removed: " + value)
                            .orElse("Not found."));
                    case "list" -> list(storage, key, parts.length > 2 ? parts[2] : null);
                    case "commit" -> {
                        storage.commit();
                        System.out.println("Stored.");
                    }
                    case "rollback" -> {
                        storage.rollback();
                        System.out.println("Back to the last commit with " + storage.size() + " entries.");
                    }
                    case "fill" -> fill(storage, key);
                    case "stats" -> {
                        Storage.Statistics statistics = storage.statistics();
                        System.out.println(statistics.entries() + " entries, " + statistics.height() + " levels, "
                                + statistics.pages() + " pages of 4 KB, " + statistics.diskReads() + " read from disk");
                    }
                    case "exit" -> {
                        storage.commit();
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.print(HELP);
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void list(Storage storage, String from, String to) throws IOException {
        List<Storage.Entry> entries = storage.range(from, to, 20);
        entries.forEach(entry -> System.out.println(entry.key() + " = " + entry.value()));
        System.out.println(entries.size() + " entries shown.");
    }

    private static void fill(Storage storage, String text) throws IOException {

        if (!text.matches("[1-9]\\d{0,5}")) {
            System.out.println("Please enter a number from 1 to 999999.");
            return;
        }

        int count = Integer.parseInt(text);
        Random random = new Random();
        long start = System.nanoTime();

        for (int i = 0; i < count; i++) {
            storage.put(String.format(Locale.ROOT, "key%09d", random.nextInt(1_000_000_000)), "value " + i);
        }

        storage.commit();
        System.out.println("Finished after " + (System.nanoTime() - start) / 1_000_000 + " ms.");
    }
}
