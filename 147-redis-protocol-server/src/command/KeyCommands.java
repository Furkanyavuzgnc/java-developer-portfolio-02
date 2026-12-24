// 147-KeyCommands.java
// Author: Furkan Yavuz Genç
// Description: Commands for all types: DEL, EXPIRE, KEYS ...

package command;

import resp.Reply;
import store.Database;
import store.Value;

import java.util.List;

final class KeyCommands {

    private KeyCommands() {
    }

    static void register(Commands commands) {

        commands.add("DEL", 1, Commands.UNLIMITED, (database, keys) -> {
            int count = 0;
            for (String key : keys) {
                if (database.remove(key)) {
                    database.changed("DEL", key);
                    count++;
                }
            }
            return new Reply.Int(count);
        });

        commands.add("EXISTS", 1, Commands.UNLIMITED, (database, keys) ->
                new Reply.Int(keys.stream().filter(key -> database.get(key) != null).count()));

        commands.add("TYPE", 1, 1, (database, keys) -> {
            Value value = database.get(keys.getFirst());
            return new Reply.Simple(value == null ? "none" : value.typeName());
        });

        commands.add("KEYS", 1, 1, (database, arguments) -> Reply.of(database.keys().stream()
                .filter(key -> Glob.matches(arguments.getFirst(), key)).toList()));

        commands.add("DBSIZE", 0, 0, (database, _) -> new Reply.Int(database.keys().size()));

        commands.add("FLUSHALL", 0, 0, (database, _) -> {
            database.clear();
            database.changed("FLUSHALL");
            return Reply.OK;
        });

        // "In 10 seconds" would be wrong when the log is read tomorrow. So the
        // log always contains the absolute time.
        commands.add("EXPIRE", 2, 2, (database, arguments) ->
                expire(database, arguments.getFirst(), database.now(), arguments.getLast(), 1_000));
        commands.add("PEXPIRE", 2, 2, (database, arguments) ->
                expire(database, arguments.getFirst(), database.now(), arguments.getLast(), 1));
        commands.add("PEXPIREAT", 2, 2, (database, arguments) ->
                expire(database, arguments.getFirst(), 0, arguments.getLast(), 1));

        commands.add("TTL", 1, 1, (database, keys) -> remaining(database, keys.getFirst(), 1_000));
        commands.add("PTTL", 1, 1, (database, keys) -> remaining(database, keys.getFirst(), 1));

        commands.add("PERSIST", 1, 1, (database, keys) -> {
            String key = keys.getFirst();
            if (database.get(key) == null || database.expiry(key) == null) {
                return Reply.of(false);
            }
            database.setExpiry(key, null);
            database.changed("PERSIST", key);
            return Reply.of(true);
        });
    }

    static long expiryTime(long start, String text, long unit) {
        try {
            return Math.addExact(start, Math.multiplyExact(Commands.number(text), unit));
        } catch (ArithmeticException e) {
            throw new CommandException("ERR invalid expire time");
        }
    }

    private static Reply expire(Database database, String key, long start, String text, long unit) {
        long time = expiryTime(start, text, unit);
        if (database.get(key) == null) {
            return Reply.of(false);
        }
        database.setExpiry(key, time);
        database.changed("PEXPIREAT", key, String.valueOf(time));
        return Reply.of(true);
    }

    // -2: the key does not exist, -1: it never expires
    private static Reply remaining(Database database, String key, long unit) {
        if (database.get(key) == null) {
            return new Reply.Int(-2);
        }
        Long time = database.expiry(key);
        return new Reply.Int(time == null ? -1 : (time - database.now() + unit / 2) / unit);
    }
}
