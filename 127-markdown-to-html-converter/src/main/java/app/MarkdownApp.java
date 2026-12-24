// 127-MarkdownApp.java
// Author: Furkan Yavuz Genç
// Description: The command line program.

package app;

import markdown.Markdown;
import markdown.Markdown.HeadingInfo;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

public class MarkdownApp {

    public static void main(String[] args) {

        System.out.println("===== MARKDOWN TO HTML CONVERTER =====");

        if (args.length > 2) {
            System.out.println("Usage: <markdown file> [<html file>]");
            return;
        }

        String source = args.length > 0 ? args[0] : "examples/sample.md";
        String target = args.length > 1 ? args[1] : source.replaceFirst("\\.(md|markdown|txt)$", "") + ".html";

        try {
            Path file = Path.of(source);
            String text = Files.readString(file);
            Files.writeString(Path.of(target), Markdown.convertToPage(text, file.getFileName().toString()));

            System.out.println("Table of contents:");

            for (HeadingInfo heading : Markdown.convert(text).headings()) {
                System.out.println("  ".repeat(heading.level()) + heading.title() + "  (#" + heading.id() + ")");
            }

            System.out.println("Created: " + Path.of(target).toAbsolutePath());
        } catch (NoSuchFileException e) {
            System.out.println("Error: The file or folder does not exist: " + e.getFile());
        } catch (CharacterCodingException e) {
            System.out.println("Error: The file is not UTF-8 text.");
        } catch (IOException | InvalidPathException e) {
            System.out.println("Error: The file cannot be read or written.");
        }
    }
}
