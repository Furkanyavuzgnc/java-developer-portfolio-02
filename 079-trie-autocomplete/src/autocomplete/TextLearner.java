// 079-TextLearner.java
// Author: Furkan Yavuz Genç
// Description: Reads text and teaches the trie how often each word is used.

package autocomplete;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class TextLearner {

    // Words with at least three letters. An apostrophe may be inside.
    private static final Pattern WORD = Pattern.compile("\\p{L}{2,}(?:'\\p{L}+)?\\p{L}*");

    private static final String EXAMPLE_TEXT = """
            Java is a programming language. A programmer writes a program and the program runs on the
            Java virtual machine. The compiler translates the source code into bytecode. A class describes
            objects, and an object is an instance of a class. An interface describes what a class can do.
            Interfaces make programs flexible. Collections store objects: a list keeps the order, a set
            contains no duplicates and a map connects keys with values. Streams process collections.
            A thread is a path of execution. Threads can share memory, therefore they need locks.
            An exception interrupts the normal program. The programmer handles exceptions with try and catch.
            Interesting problems need patience. Practice makes programming easier. Programming is practice.
            A trie stores words by their prefix. The prefix is the beginning of a word. Searching a prefix
            in a trie is fast, because the search visits only the letters of the prefix.
            """;

    private final Trie trie;

    public TextLearner(Trie trie) {
        this.trie = trie;
    }

    public void learnExample() {
        EXAMPLE_TEXT.lines().forEach(this::learnLine);
    }

    // The stream reads line by line, so large books are no problem.
    public void learnFile(Path file) throws IOException {
        try (Stream<String> lines = Files.lines(file)) {
            lines.forEach(this::learnLine);
        }
    }

    public void learnLine(String line) {

        Matcher matcher = WORD.matcher(line);

        while (matcher.find()) {
            trie.add(matcher.group().toLowerCase(Locale.ROOT), 1);
        }
    }
}
