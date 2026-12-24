// 149-LumiApp.java
// Author: Furkan Yavuz Genç
// Description: Runs a file, shows its bytecode or starts the interactive
// mode.

import lumi.Lumi;
import lumi.LumiException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class LumiApp {

    public static void main(String[] args) {

        boolean show = args.length == 2 && args[0].equals("--bytecode");

        if (args.length == 0) {
            interactive();
        } else if (args.length == 1 || show) {
            run(Path.of(args[args.length - 1]), show);
        } else {
            System.out.println("Usage: LumiApp [--bytecode] <file>");
        }
    }

    private static void run(Path file, boolean show) {
        try {
            String source = Files.readString(file);
            Lumi lumi = new Lumi(System.out::println);
            if (show) {
                System.out.print(lumi.disassemble(source));
            } else {
                lumi.run(source);
            }
        } catch (IOException e) {
            System.out.println("The file cannot be read: " + e.getMessage());
        } catch (LumiException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void interactive() {

        System.out.println("===== LUMI =====");
        System.out.println("Examples: let a = 6 * 7; a + 1, fn double(x) { return x * 2 }, double(21)");
        System.out.println("Commands: :run <file>, :bytecode <code>, :exit");

        Lumi lumi = new Lumi(System.out::println);
        Scanner scanner = new Scanner(System.in);

        while (true) {

            System.out.print("> ");

            if (!scanner.hasNextLine()) {
                System.out.println();
                return;
            }

            String line = scanner.nextLine().strip();

            try {
                if (line.equals(":exit")) {
                    System.out.println("Goodbye!");
                    return;
                } else if (line.startsWith(":run ")) {
                    run(Path.of(line.substring(5).strip()), false);
                } else if (line.startsWith(":bytecode ")) {
                    System.out.print(lumi.disassemble(line.substring(10)));
                } else {
                    String result = lumi.run(line);
                    if (result != null) {
                        System.out.println(result);
                    }
                }
            } catch (LumiException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}
