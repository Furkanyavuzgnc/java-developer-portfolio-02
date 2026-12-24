// 147-Database.java
// Author: Furkan Yavuz Genç
// Description: All keys with their values and expiry times. It is only used
// by one thread.

package store;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

public final class Database {

    private record Expiry(long time, String key) {
    }

    private final Map<String, Value> values = new HashMap<>();
    private final Map<String, Long> expiries = new HashMap<>();

    // The next key to expire is first. After changing an expiry time, the old
    // entry stays here and is ignored later.
    private final PriorityQueue<Expiry> queue = new PriorityQueue<>(Comparator.comparingLong(Expiry::time));

    private final LongSupplier clock;

    // Receives every change as a command. Repeating all commands gives the
    // same database.
    private Consumer<List<String>> log = _ -> {
    };

    // While loading, nothing expires: the log contains a DEL at the right place.
    private boolean loading;

    public Database(LongSupplier clock) {
        this.clock = clock;
    }

    public void setLog(Consumer<List<String>> newLog) {
        log = newLog;
    }

    public void setLoading(boolean value) {
        loading = value;
    }

    public long now() {
        return clock.getAsLong();
    }

    // To be called after every change
    public void changed(String... command) {
        log.accept(List.of(command));
    }

    public void changed(List<String> command) {
        log.accept(command);
    }

    // ----- Values -----

    // Returns null if the key does not exist.
    public Value get(String key) {
        expireIfNecessary(key);
        return values.get(key);
    }

    // Keeps an existing expiry time.
    public void put(String key, Value value) {
        values.put(key, value);
    }

    public boolean remove(String key) {
        expireIfNecessary(key);
        expiries.remove(key);
        return values.remove(key) != null;
    }

    public Set<String> keys() {
        removeExpired(Integer.MAX_VALUE);
        return values.keySet();
    }

    public void clear() {
        values.clear();
        expiries.clear();
        queue.clear();
    }

    // ----- Expiry -----

    // Milliseconds since 1970, or null
    public Long expiry(String key) {
        return expiries.get(key);
    }

    public void setExpiry(String key, Long time) {
        if (time == null) {
            expiries.remove(key);
        } else {
            expiries.put(key, time);
            queue.add(new Expiry(time, key));
            if (queue.size() > 2 * expiries.size() + 1_000) {
                // Too many old entries
                queue.clear();
                expiries.forEach((other, otherTime) -> queue.add(new Expiry(otherTime, other)));
            }
        }
    }

    private void expireIfNecessary(String key) {
        Long time = expiries.get(key);
        if (time != null && time <= now() && !loading) {
            values.remove(key);
            expiries.remove(key);
            changed("DEL", key);
        }
    }

    // Keys that nobody asks for must also be removed at some time. The limit
    // prevents that other clients have to wait.
    public void removeExpired(int limit) {
        if (loading) {
            return;
        }
        long now = now();
        for (int i = 0; i < limit && !queue.isEmpty() && queue.peek().time <= now; i++) {
            expireIfNecessary(queue.poll().key);
        }
    }

    // The shortest list of commands that creates this database
    public void snapshot(Consumer<List<String>> target) {
        for (String key : keys()) {
            switch (values.get(key)) {
                case Value.Text(var text) -> target.accept(List.of("SET", key, text));
                case Value.Items(var items) -> items.forEach(item -> target.accept(List.of("RPUSH", key, item)));
                case Value.Hash(var fields) ->
                        fields.forEach((field, text) -> target.accept(List.of("HSET", key, field, text)));
                case Value.Members(var members) ->
                        members.forEach(member -> target.accept(List.of("SADD", key, member)));
            }
            if (expiries.containsKey(key)) {
                target.accept(List.of("PEXPIREAT", key, expiries.get(key).toString()));
            }
        }
    }
}
