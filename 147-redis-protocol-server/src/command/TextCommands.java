// 147-TextCommands.java
// Author: Furkan Yavuz Genç
// Description: Commands for simple values: SET, GET, INCR ...

package command;

import resp.Reply;
import store.Database;
import store.Value.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class TextCommands {

    private TextCommands() {
    }

    static void register(Commands commands) {

        commands.add("PING", 0, 1, (_, arguments) ->
                arguments.isEmpty() ? new Reply.Simple("PONG") : new Reply.Bulk(arguments.getFirst()));
        commands.add("ECHO", 1, 1, (_, arguments) -> new Reply.Bulk(arguments.getFirst()));

        commands.add("SET", 2, 6, TextCommands::set);

        commands.add("GET", 1, 1, (database, keys) -> {
            Text value = Commands.find(database, keys.getFirst(), Text.class);
            return new Reply.Bulk(value == null ? null : value.text());
        });

        commands.add("MGET", 1, Commands.UNLIMITED, (database, keys) -> {
            List<Reply> result = new ArrayList<>();
            for (String key : keys) {
                result.add(new Reply.Bulk(database.get(key) instanceof Text(var text) ? text : null));
            }
            return new Reply.Array(result);
        });

        commands.add("MSET", 2, Commands.UNLIMITED, (database, arguments) -> {
            if (arguments.size() % 2 != 0) {
                throw new CommandException("ERR wrong number of arguments for 'mset' command");
            }
            for (int i = 0; i < arguments.size(); i += 2) {
                database.put(arguments.get(i), new Text(arguments.get(i + 1)));
                database.setExpiry(arguments.get(i), null);
            }
            database.changed(Commands.join("MSET", arguments));
            return Reply.OK;
        });

        commands.add("STRLEN", 1, 1, (database, keys) -> {
            Text value = Commands.find(database, keys.getFirst(), Text.class);
            return new Reply.Int(value == null ? 0 : value.text().length());
        });

        commands.add("APPEND", 2, 2, (database, arguments) -> {
            String key = arguments.getFirst();
            Text old = Commands.find(database, key, Text.class);
            String text = (old == null ? "" : old.text()) + arguments.getLast();
            database.put(key, new Text(text));
            database.changed(Commands.join("APPEND", arguments));
            return new Reply.Int(text.length());
        });

        commands.add("INCR", 1, 1, (database, keys) -> add(database, keys.getFirst(), 1));
        commands.add("DECR", 1, 1, (database, keys) -> add(database, keys.getFirst(), -1));
        commands.add("INCRBY", 2, 2, (database, arguments) ->
                add(database, arguments.getFirst(), Commands.number(arguments.getLast())));
    }

    // SET key value [NX | XX] [EX seconds | PX milliseconds | PXAT time | KEEPTTL]
    private static Reply set(Database database, List<String> arguments) {

        String key = arguments.get(0);
        String value = arguments.get(1);
        Boolean mustExist = null;
        Long expiry = null;
        boolean keep = false;

        for (int i = 2; i < arguments.size(); i++) {
            String option = arguments.get(i).toUpperCase(Locale.ROOT);
            switch (option) {
                case "NX", "XX" -> {
                    if (mustExist != null) {
                        throw CommandException.syntax();
                    }
                    mustExist = option.equals("XX");
                }
                case "KEEPTTL" -> keep = true;
                case "EX", "PX", "PXAT" -> {
                    if (expiry != null || ++i == arguments.size()) {
                        throw CommandException.syntax();
                    }
                    expiry = KeyCommands.expiryTime(option.equals("PXAT") ? 0 : database.now(), arguments.get(i),
                            option.equals("EX") ? 1_000 : 1);
                    if (Commands.number(arguments.get(i)) <= 0) {
                        throw new CommandException("ERR invalid expire time in 'set' command");
                    }
                }
                default -> throw CommandException.syntax();
            }
        }

        if (keep && expiry != null) {
            throw CommandException.syntax();
        }

        if (mustExist != null && mustExist != (database.get(key) != null)) {
            return Reply.NULL;
        }

        if (keep) {
            // An expired key must not pass its old time to the new value.
            database.get(key);
            expiry = database.expiry(key);
        }

        database.put(key, new Text(value));
        database.setExpiry(key, expiry);

        if (expiry == null) {
            database.changed("SET", key, value);
        } else {
            database.changed("SET", key, value, "PXAT", expiry.toString());
        }
        return Reply.OK;
    }

    // No other client can come between reading and writing, because all commands
    // are executed by one thread.
    private static Reply add(Database database, String key, long difference) {
        Text old = Commands.find(database, key, Text.class);
        long result;
        try {
            result = Math.addExact(old == null ? 0 : Commands.number(old.text()), difference);
        } catch (ArithmeticException e) {
            throw new CommandException("ERR increment or decrement would overflow");
        }
        database.put(key, new Text(String.valueOf(result)));
        database.changed("INCRBY", key, String.valueOf(difference));
        return new Reply.Int(result);
    }
}
