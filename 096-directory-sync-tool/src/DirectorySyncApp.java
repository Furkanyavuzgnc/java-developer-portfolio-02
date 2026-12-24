// 096-DirectorySyncApp.java
// Author: Furkan Yavuz Genç
// Description: The command line program: shows the plan first and changes
// files only after a confirmation.

import sync.Action;
import sync.DemoFolders;
import sync.Executor;
import sync.Planner;
import sync.SyncPlan;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class DirectorySyncApp {

    private static final int MAX_LINES = 40;

    public static void main(String[] args) {

        System.out.println("===== DIRECTORY SYNC TOOL =====");

        List<String> arguments = new ArrayList<>(List.of(args));
        boolean delete = arguments.remove("--delete");
        boolean compareContent = arguments.remove("--content");

        try {
            if (arguments.isEmpty()) {
                Path demo = DemoFolders.create();
                System.out.println("No folders were given, so two example folders are used:\n" + demo);
                delete = true;
                arguments.add(demo.resolve("source").toString());
                arguments.add(demo.resolve("target").toString());
            }

            if (arguments.size() != 2) {
                System.out.println("Usage: DirectorySyncApp [--delete] [--content] <source> <target>");
                return;
            }

            Path source = Path.of(arguments.get(0));
            Path target = Path.of(arguments.get(1));

            // A typing mistake must not create a new folder or, with --delete,
            // empty the target.
            if (!Files.isDirectory(source) || !Files.isDirectory(target)) {
                System.out.println("Error: Both folders must exist.");
                return;
            }

            synchronize(new Planner(compareContent, delete).plan(source, target));
        } catch (IOException e) {
            System.out.println("Error: " + e);
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void synchronize(SyncPlan plan) {

        plan.source().skipped().forEach(path -> System.out.println("Skipped: " + path));

        if (plan.actions().isEmpty()) {
            System.out.println("Both folders are already in sync.");
            return;
        }

        System.out.println("\nPlan (nothing has been changed yet):");
        plan.actions().stream().limit(MAX_LINES).forEach(action -> System.out.println("  " + describe(action)));

        if (plan.actions().size() > MAX_LINES) {
            System.out.println("  ... and " + (plan.actions().size() - MAX_LINES) + " more");
        }

        System.out.println("\nNew files: " + plan.count(Action.CopyNew.class)
                + ", updates: " + plan.count(Action.Update.class)
                + ", deleted files: " + plan.count(Action.DeleteFile.class)
                + ", bytes to copy: " + plan.bytesToCopy());
        System.out.print("Change the target folder now? (yes/no): ");

        Scanner scanner = new Scanner(System.in);

        if (!scanner.hasNextLine() || !scanner.nextLine().trim().equalsIgnoreCase("yes")) {
            System.out.println("\nCancelled. Nothing was changed.");
            return;
        }

        List<String> problems = new Executor().execute(plan);
        problems.forEach(problem -> System.out.println("Problem: " + problem));
        System.out.println("Finished: " + (plan.actions().size() - problems.size()) + " of "
                + plan.actions().size() + " steps were successful.");
    }

    private static String describe(Action action) {
        return switch (action) {
            case Action.CreateFolder(Path path) -> "[folder] " + path;
            case Action.CopyNew(Path path, long size) -> "[new]    " + path + " (" + size + " bytes)";
            case Action.Update(Path path, long size, boolean newer) -> "[update] " + path + " (" + size + " bytes)"
                    + (newer ? "  WARNING: the target file is newer!" : "");
            case Action.DeleteFile(Path path) -> "[delete] " + path;
            case Action.DeleteFolder(Path path) -> "[delete] " + path + " (folder)";
        };
    }
}
