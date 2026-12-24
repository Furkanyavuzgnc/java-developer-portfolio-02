// 107-SpellChecker.java
// Author: Furkan Yavuz Genç
// Description: Finds unknown words in a text and suggests similar words.

package spelling;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SpellChecker {

    // Letters with an optional apostrophe inside, for example "don't".
    private static final Pattern WORD = Pattern.compile("\\p{L}+(?:['’]\\p{L}+)*");

    // Line and column start with 1, like in an editor.
    public record Mistake(int line, int column, String word, List<String> suggestions) {
    }

    private final Set<String> words = new HashSet<>();
    private final BkTree tree = new BkTree();

    public void load(Path file) throws IOException {
        for (String line : Files.readAllLines(file)) {
            if (!line.isBlank()) {
                add(line.strip());
            }
        }
    }

    public boolean add(String word) {
        String normal = normalize(word);
        tree.add(normal);
        return words.add(normal);
    }

    private static String normalize(String word) {
        return word.toLowerCase(Locale.ROOT).replace('’', '\'');
    }

    public boolean isKnown(String word) {

        String normal = normalize(word);

        // "teacher's" is correct if "teacher" is known.
        return words.contains(normal)
                || normal.endsWith("'s") && words.contains(normal.substring(0, normal.length() - 2));
    }

    // Short words allow only one mistake. Otherwise almost everything would match.
    public List<String> suggest(String word, int limit) {

        String normal = normalize(word);
        int distance = normal.length() <= 4 ? 1 : 2;

        // Two swapped letters in a short word have the Levenshtein distance 2.
        // The search is therefore wider and is filtered afterwards.
        return tree.search(normal, 2).words().stream()
                .filter(found -> EditDistance.withSwaps(normal, found) <= distance)
                .sorted(Comparator.<String>comparingInt(found -> EditDistance.withSwaps(normal, found))
                        // The first letter is seldom wrong.
                        .thenComparing(found -> found.charAt(0) != normal.charAt(0))
                        .thenComparing(Comparator.naturalOrder()))
                .limit(limit)
                .map(found -> copyCase(word, found))
                .toList();
    }

    // "Wether" -> "Whether", "WETHER" -> "WHETHER"
    private static String copyCase(String original, String suggestion) {

        if (original.length() > 1 && original.equals(original.toUpperCase(Locale.ROOT))) {
            return suggestion.toUpperCase(Locale.ROOT);
        }
        if (Character.isUpperCase(original.charAt(0))) {
            return suggestion.substring(0, 1).toUpperCase(Locale.ROOT) + suggestion.substring(1);
        }

        return suggestion;
    }

    public List<Mistake> check(List<String> lines) {

        List<Mistake> mistakes = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {

            Matcher matcher = WORD.matcher(lines.get(i));

            while (matcher.find()) {
                if (!isKnown(matcher.group())) {
                    mistakes.add(new Mistake(i + 1, matcher.start() + 1, matcher.group(),
                            suggest(matcher.group(), 4)));
                }
            }
        }

        return mistakes;
    }

    public BkTree tree() {
        return tree;
    }
}
