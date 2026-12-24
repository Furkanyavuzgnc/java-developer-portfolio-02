// 147-Commands.java
// Author: Furkan Yavuz Genç
// Description: The table of all commands that work with the data.

package command;

import resp.Reply;
import store.Database;
import store.Value;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

public final class Commands {

    @FunctionalInterface
    interface Handler {
        // arguments: without the name of the command
        Reply execute(Database database, List<String> arguments);
    }

    private record Command(int minimum, int maximum, Handler handler) {
    }

    static final int UNLIMITED = Integer.MAX_VALUE;

    private final Map<String, Command> commands = new HashMap<>();
    private final Database database;

    public Commands(Database database) {
        this.database = database;
        KeyCommands.register(this);
        TextCommands.register(this);
        CollectionCommands.register(this);
    }

    void add(String name, int minimum, int maximum, Handler handler) {
        commands.put(name, new Command(minimum, maximum, handler));
    }

    // Checks the name and the number of arguments. Transactions do this before
    // they store a command.
    public void check(List<String> command) {
        String name = command.getFirst().toUpperCase(Locale.ROOT);
        Command found = commands.get(name);
        if (found == null) {
            throw new CommandException("ERR unknown command '" + printable(command.getFirst()) + "'");
        }
        if (command.size() - 1 < found.minimum || command.size() - 1 > found.maximum) {
            throw new CommandException("ERR wrong number of arguments for '" + name.toLowerCase(Locale.ROOT)
                    + "' command");
        }
    }

    public Reply execute(List<String> command) {
        try {
            check(command);
            return commands.get(command.getFirst().toUpperCase(Locale.ROOT)).handler
                    .execute(database, command.subList(1, command.size()));
        } catch (CommandException e) {
            return new Reply.Error(e.getMessage());
        }
    }

    // A line break inside of an error would look like a new reply.
    private static String printable(String text) {
        return text.substring(0, Math.min(50, text.length())).replaceAll("[^ -~]", "?");
    }

    // ----- Helpers for all commands -----

    // Returns null if the key does not exist.
    static <V extends Value> V find(Database database, String key, Class<V> type) {
        Value value = database.get(key);
        if (value != null && !type.isInstance(value)) {
            throw new CommandException("WRONGTYPE Operation against a key holding the wrong kind of value");
        }
        return type.cast(value);
    }

    static <V extends Value> V findOrCreate(Database database, String key, Class<V> type, Supplier<V> creator) {
        V value = find(database, key, type);
        if (value == null) {
            value = creator.get();
            database.put(key, value);
        }
        return value;
    }

    static void removeIfEmpty(Database database, String key, Value value) {
        if (value.isEmpty()) {
            database.remove(key);
        }
    }

    static long number(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            throw new CommandException("ERR value is not an integer or out of range");
        }
    }

    // For the log: the name and all arguments
    static List<String> join(String name, List<String> arguments) {
        List<String> result = new ArrayList<>(arguments.size() + 1);
        result.add(name);
        result.addAll(arguments);
        return result;
    }
}
