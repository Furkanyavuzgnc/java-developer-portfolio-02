// 150-SafetyChecker.java
// Author: Furkan Yavuz Genç
// Description: Sees all servers at the same time and notices if one of the
// promises of Raft is broken.

package raft;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

final class SafetyChecker {

    // term: the period in which the entry became final
    private record Final(Entry entry, int term) {
    }

    private final List<Final> finals = new ArrayList<>();
    private final Map<Integer, Integer> leaders = new HashMap<>();

    // How far has each server been checked? A new object means a restart.
    private final Map<Server, Integer> checked = new WeakHashMap<>();

    void check(Server[] servers) {
        for (Server server : servers) {
            if (server != null) {
                checkFinalEntries(server);
            }
        }
        for (Server server : servers) {
            if (server != null && server.role() == Server.Role.LEADER) {
                checkLeader(server);
            }
        }
    }

    // Two servers never have different final entries at the same place.
    private void checkFinalEntries(Server server) {
        for (int index = checked.getOrDefault(server, 0) + 1; index <= server.committed(); index++) {
            Entry entry = server.entry(index);
            if (index > finals.size()) {
                finals.add(new Final(entry, server.term()));
            } else if (!finals.get(index - 1).entry.equals(entry)) {
                throw new IllegalStateException("The entry " + index + " is different: "
                        + finals.get(index - 1).entry + " and " + entry);
            }
            checked.put(server, index);
        }
    }

    private void checkLeader(Server leader) {

        Integer known = leaders.putIfAbsent(leader.term(), leader.id());

        if (known == null) {
            // A new leader has all entries that became final in earlier terms.
            for (int i = 0; i < finals.size(); i++) {
                Final expected = finals.get(i);
                if (expected.term < leader.term()
                        && (i >= leader.lastIndex() || !leader.entry(i + 1).equals(expected.entry))) {
                    throw new IllegalStateException("The leader of term " + leader.term() + " misses the entry "
                            + (i + 1) + ".");
                }
            }
        } else if (known != leader.id()) {
            throw new IllegalStateException("Term " + leader.term() + " has two leaders: " + known + " and "
                    + leader.id());
        }
    }

    List<Entry> finalEntries() {
        return finals.stream().map(Final::entry).toList();
    }

    int elections() {
        return leaders.size();
    }
}
