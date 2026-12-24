// 147-CollectionCommands.java
// Author: Furkan Yavuz Genç
// Description: Commands for lists, hashes and sets.

package command;

import resp.Reply;
import store.Database;
import store.Value.Hash;
import store.Value.Items;
import store.Value.Members;

import java.util.ArrayList;
import java.util.List;

final class CollectionCommands {

    private CollectionCommands() {
    }

    static void register(Commands commands) {
        registerLists(commands);
        registerHashes(commands);
        registerSets(commands);
    }

    // ----- Lists -----

    private static void registerLists(Commands commands) {

        commands.add("LPUSH", 2, Commands.UNLIMITED, (database, arguments) -> push(database, arguments, true));
        commands.add("RPUSH", 2, Commands.UNLIMITED, (database, arguments) -> push(database, arguments, false));
        commands.add("LPOP", 1, 1, (database, keys) -> pop(database, keys.getFirst(), true));
        commands.add("RPOP", 1, 1, (database, keys) -> pop(database, keys.getFirst(), false));

        commands.add("LLEN", 1, 1, (database, keys) -> {
            Items list = Commands.find(database, keys.getFirst(), Items.class);
            return new Reply.Int(list == null ? 0 : list.items().size());
        });

        // Negative numbers count from the end: LRANGE key 0 -1 = everything
        commands.add("LRANGE", 3, 3, (database, arguments) -> {
            long first = Commands.number(arguments.get(1));
            long last = Commands.number(arguments.get(2));
            Items list = Commands.find(database, arguments.getFirst(), Items.class);
            if (list == null) {
                return Reply.of(List.of());
            }
            int size = list.items().size();
            long from = Math.max(0, first < 0 ? first + size : first);
            long to = Math.min(size - 1, last < 0 ? last + size : last);
            return Reply.of(list.items().stream().skip(from).limit(Math.max(0, to - from + 1)).toList());
        });
    }

    private static Reply push(Database database, List<String> arguments, boolean left) {
        Items list = Commands.findOrCreate(database, arguments.getFirst(), Items.class, Items::new);
        for (String item : arguments.subList(1, arguments.size())) {
            if (left) {
                list.items().addFirst(item);
            } else {
                list.items().addLast(item);
            }
        }
        database.changed(Commands.join(left ? "LPUSH" : "RPUSH", arguments));
        return new Reply.Int(list.items().size());
    }

    private static Reply pop(Database database, String key, boolean left) {
        Items list = Commands.find(database, key, Items.class);
        if (list == null) {
            return Reply.NULL;
        }
        String item = left ? list.items().removeFirst() : list.items().removeLast();
        Commands.removeIfEmpty(database, key, list);
        database.changed(left ? "LPOP" : "RPOP", key);
        return new Reply.Bulk(item);
    }

    // ----- Hashes -----

    private static void registerHashes(Commands commands) {

        commands.add("HSET", 3, Commands.UNLIMITED, (database, arguments) -> {
            if (arguments.size() % 2 == 0) {
                throw new CommandException("ERR wrong number of arguments for 'hset' command");
            }
            Hash hash = Commands.findOrCreate(database, arguments.getFirst(), Hash.class, Hash::new);
            int added = 0;
            for (int i = 1; i < arguments.size(); i += 2) {
                if (hash.fields().put(arguments.get(i), arguments.get(i + 1)) == null) {
                    added++;
                }
            }
            database.changed(Commands.join("HSET", arguments));
            return new Reply.Int(added);
        });

        commands.add("HGET", 2, 2, (database, arguments) -> {
            Hash hash = Commands.find(database, arguments.getFirst(), Hash.class);
            return new Reply.Bulk(hash == null ? null : hash.fields().get(arguments.getLast()));
        });

        commands.add("HGETALL", 1, 1, (database, keys) -> {
            Hash hash = Commands.find(database, keys.getFirst(), Hash.class);
            List<String> result = new ArrayList<>();
            if (hash != null) {
                hash.fields().forEach((field, value) -> {
                    result.add(field);
                    result.add(value);
                });
            }
            return Reply.of(result);
        });

        commands.add("HDEL", 2, Commands.UNLIMITED, (database, arguments) -> {
            String key = arguments.getFirst();
            Hash hash = Commands.find(database, key, Hash.class);
            int removed = 0;
            if (hash != null) {
                for (String field : arguments.subList(1, arguments.size())) {
                    if (hash.fields().remove(field) != null) {
                        removed++;
                    }
                }
                Commands.removeIfEmpty(database, key, hash);
            }
            if (removed > 0) {
                database.changed(Commands.join("HDEL", arguments));
            }
            return new Reply.Int(removed);
        });

        commands.add("HLEN", 1, 1, (database, keys) -> {
            Hash hash = Commands.find(database, keys.getFirst(), Hash.class);
            return new Reply.Int(hash == null ? 0 : hash.fields().size());
        });
    }

    // ----- Sets -----

    private static void registerSets(Commands commands) {

        commands.add("SADD", 2, Commands.UNLIMITED, (database, arguments) -> {
            Members set = Commands.findOrCreate(database, arguments.getFirst(), Members.class, Members::new);
            int before = set.members().size();
            set.members().addAll(arguments.subList(1, arguments.size()));
            int added = set.members().size() - before;
            if (added > 0) {
                database.changed(Commands.join("SADD", arguments));
            }
            return new Reply.Int(added);
        });

        commands.add("SREM", 2, Commands.UNLIMITED, (database, arguments) -> {
            String key = arguments.getFirst();
            Members set = Commands.find(database, key, Members.class);
            int removed = 0;
            if (set != null) {
                for (String member : arguments.subList(1, arguments.size())) {
                    if (set.members().remove(member)) {
                        removed++;
                    }
                }
                Commands.removeIfEmpty(database, key, set);
            }
            if (removed > 0) {
                database.changed(Commands.join("SREM", arguments));
            }
            return new Reply.Int(removed);
        });

        commands.add("SMEMBERS", 1, 1, (database, keys) -> {
            Members set = Commands.find(database, keys.getFirst(), Members.class);
            return Reply.of(set == null ? List.of() : set.members());
        });

        commands.add("SISMEMBER", 2, 2, (database, arguments) -> {
            Members set = Commands.find(database, arguments.getFirst(), Members.class);
            return Reply.of(set != null && set.members().contains(arguments.getLast()));
        });

        commands.add("SCARD", 1, 1, (database, keys) -> {
            Members set = Commands.find(database, keys.getFirst(), Members.class);
            return new Reply.Int(set == null ? 0 : set.members().size());
        });
    }
}
