// 150-Storage.java
// Author: Furkan Yavuz Genç
// Description: The data on the disk of a server. It survives a crash.

package raft;

import java.util.ArrayList;
import java.util.List;

public final class Storage {

    static final int NOBODY = -1;

    private int term;
    private int votedFor = NOBODY;
    private final List<Entry> log = new ArrayList<>();

    int term() {
        return term;
    }

    int votedFor() {
        return votedFor;
    }

    // The vote belongs to the term, so a new term starts without a vote.
    void startTerm(int newTerm, int vote) {
        term = newTerm;
        votedFor = vote;
    }

    void vote(int candidate) {
        votedFor = candidate;
    }

    // The numbers of the entries begin with 1, as in the description of Raft.
    // 0 means "before the first entry".
    int lastIndex() {
        return log.size();
    }

    int termAt(int index) {
        return index == 0 ? 0 : log.get(index - 1).term();
    }

    Entry entry(int index) {
        return log.get(index - 1);
    }

    void append(Entry entry) {
        log.add(entry);
    }

    void removeFrom(int index) {
        log.subList(index - 1, log.size()).clear();
    }

    // All entries after the index, but not more than the limit
    List<Entry> entriesAfter(int index, int limit) {
        return List.copyOf(log.subList(index, Math.min(log.size(), index + limit)));
    }

    // For showing and checking
    List<Entry> entries() {
        return List.copyOf(log);
    }
}
