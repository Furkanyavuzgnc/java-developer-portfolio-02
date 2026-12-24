// 114-TextDiffApp.java
// Author: Furkan Yavuz Genç
// Description: The command line program.

import diff.Edit;
import diff.Edit.Kind;
import diff.MyersDiff;
import output.SideBySide;
import output.TextFile;
import output.UnifiedFormat;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class TextDiffApp {

    private static final String HELP = """
            Usage: java -cp out TextDiffApp [options] <old file> <new file>
              --side          Show both files next to each other
              --context <n>   Number of unchanged lines around a change (default: 3)""";

    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("===== TEXT DIFF TOOL =====");
            System.out.println(HELP);
            System.out.println("\nExample with the files in the folder data:\n");
            compare(List.of("data/recipe-old.txt", "data/recipe-new.txt"), false, 1);
            System.out.println("\nThe same with --side:\n");
            compare(List.of("data/recipe-old.txt", "data/recipe-new.txt"), true, 1);
            return;
        }

        List<String> files = new ArrayList<>();
        boolean side = false;
        int context = 3;

        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--side")) {
                side = true;
            } else if (args[i].equals("--context") && i + 1 < args.length && args[i + 1].matches("\\d{1,4}")) {
                context = Integer.parseInt(args[++i]);
            } else if (args[i].startsWith("--")) {
                System.out.println(HELP);
                return;
            } else {
                files.add(args[i]);
            }
        }

        if (files.size() != 2) {
            System.out.println(HELP);
            return;
        }

        compare(files, side, context);
    }

    private static void compare(List<String> files, boolean side, int context) {
        try {
            TextFile oldFile = TextFile.read(Path.of(files.get(0)));
            TextFile newFile = TextFile.read(Path.of(files.get(1)));
            List<Edit> edits = MyersDiff.compare(oldFile.lines(), newFile.lines());

            long deleted = edits.stream().filter(edit -> edit.kind() == Kind.DELETE).count();
            long inserted = edits.stream().filter(edit -> edit.kind() == Kind.INSERT).count();

            if (deleted + inserted == 0) {
                System.out.println("The files are equal.");
                return;
            }

            System.out.print(side ? SideBySide.create(oldFile, newFile, edits)
                    : UnifiedFormat.create(oldFile, newFile, edits, context));
            System.out.println("\n" + deleted + " lines deleted, " + inserted + " lines inserted");
        } catch (NoSuchFileException e) {
            System.out.println("Error: The file does not exist: " + e.getFile());
        } catch (CharacterCodingException e) {
            System.out.println("Error: Only UTF-8 text files can be compared.");
        } catch (IOException | InvalidPathException e) {
            System.out.println("Error: The files cannot be read.");
        }
    }
}
