// 110-JsonToolApp.java
// Author: Furkan Yavuz Genç
// Description: A small command line tool that uses the library.

package demo;

import json.Json;
import json.JsonException;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.NoSuchElementException;

public class JsonToolApp {

    private static final String HELP = """
            Usage:
              check  <file>          Check a file and report the first mistake
              pretty <file>          Print the file with line breaks
              small  <file>          Print the file without spaces
              get    <file> <path>   Print one value, for example books[0].title""";

    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("===== JSON PARSER =====");
            System.out.println(HELP);
            System.out.println("\nExample: get data/example.json books[0]");
            run("get", "data/example.json", "books[0]");
            System.out.println("\nExample with a mistake: {\"a\": 1,}");
            try {
                Json.parse("{\"a\": 1,}");
            } catch (JsonException e) {
                System.out.println(e.getMessage());
            }
            return;
        }

        run(args);
    }

    private static void run(String... args) {

        int expected = args[0].equals("get") ? 3 : 2;

        if (args.length != expected) {
            System.out.println(HELP);
            return;
        }

        try {
            Json value = Json.parse(Files.readString(Path.of(args[1])));

            switch (args[0]) {
                case "check" -> System.out.println("The file is valid JSON.");
                case "pretty" -> System.out.println(value.toPrettyJson(2));
                case "small" -> System.out.println(value.toJson());
                case "get" -> System.out.println(value.at(args[2]).toPrettyJson(2));
                default -> System.out.println(HELP);
            }
        } catch (NoSuchFileException | InvalidPathException e) {
            System.out.println("Error: The file does not exist: " + args[1]);
        } catch (CharacterCodingException e) {
            System.out.println("Error: The file is not UTF-8 text.");
        } catch (IOException e) {
            System.out.println("Error: The file cannot be read.");
        } catch (JsonException | NoSuchElementException | IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}
