// 085-CommandLine.java
// Author: Furkan Yavuz Genç
// Description: Splits a command into words. Quotes keep spaces together.

package shell;

import vfs.VfsException;

import java.util.ArrayList;
import java.util.List;

final class CommandLine {

    private CommandLine() {
    }

    static List<String> split(String line) {

        List<String> words = new ArrayList<>();
        StringBuilder word = new StringBuilder();
        boolean quoted = false;
        boolean started = false;

        for (char symbol : line.toCharArray()) {

            if (symbol == '"') {
                quoted = !quoted;
                started = true;
            } else if (Character.isWhitespace(symbol) && !quoted) {
                if (started) {
                    words.add(word.toString());
                    word.setLength(0);
                    started = false;
                }
            } else {
                word.append(symbol);
                started = true;
            }
        }

        if (quoted) {
            throw new VfsException("The closing quote is missing.");
        }
        if (started) {
            words.add(word.toString());
        }

        return words;
    }
}
