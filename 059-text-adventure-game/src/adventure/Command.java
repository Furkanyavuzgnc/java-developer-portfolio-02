// 059-Command.java
// Author: Furkan Yavuz Genç
// Description: Splits the input of the player into an action and a target,
// for example "take the lantern" or simply "n".

package adventure;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public record Command(Action action, String target) {

    public enum Action {
        GO, LOOK, TAKE, DROP, USE, EXAMINE, INVENTORY, HELP, QUIT, UNKNOWN
    }

    // Different words can mean the same action.
    private static final Map<String, Action> WORDS = Map.ofEntries(
            Map.entry("go", Action.GO), Map.entry("walk", Action.GO),
            Map.entry("look", Action.LOOK), Map.entry("l", Action.LOOK),
            Map.entry("take", Action.TAKE), Map.entry("get", Action.TAKE),
            Map.entry("drop", Action.DROP),
            Map.entry("use", Action.USE),
            Map.entry("examine", Action.EXAMINE), Map.entry("x", Action.EXAMINE),
            Map.entry("inventory", Action.INVENTORY), Map.entry("i", Action.INVENTORY),
            Map.entry("help", Action.HELP),
            Map.entry("quit", Action.QUIT), Map.entry("exit", Action.QUIT));

    public static Command parse(String input) {

        String text = input.trim().toLowerCase(Locale.ROOT);

        // A direction alone is a short form of "go <direction>".
        if (findDirection(text).isPresent()) {
            return new Command(Action.GO, text);
        }

        String[] parts = text.split("\\s+", 2);
        Action action = WORDS.getOrDefault(parts[0], Action.UNKNOWN);

        // Ignore the word "the", so that natural sentences work.
        String target = parts.length < 2 ? "" : parts[1].replaceFirst("^the\\s+", "");

        return new Command(action, target);
    }

    // Accept full names and first letters: "north" or "n".
    public static Optional<Direction> findDirection(String text) {

        for (Direction direction : Direction.values()) {

            String name = direction.name().toLowerCase(Locale.ROOT);

            if (text.equals(name) || text.equals(name.substring(0, 1))) {
                return Optional.of(direction);
            }
        }

        return Optional.empty();
    }
}
