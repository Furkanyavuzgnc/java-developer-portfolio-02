// 150-Server.java
// Author: Furkan Yavuz Genç
// Description: One server with the rules of Raft.

package raft;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

/*
 * The goal: several servers have the same list of commands, although messages
 * get lost and servers crash. So they all calculate the same result.
 *
 * 1. Election: a follower that hears nothing from a leader becomes a candidate
 *    and asks for votes. With the votes of a majority it is the leader. Two
 *    majorities always have a common member, so there is at most one leader per
 *    term.
 * 2. Replication: only the leader accepts commands and sends them to the others.
 * 3. Commit: an entry is final when a majority has stored it. Only servers with
 *    a complete log can win an election, so it can never be lost.
 *
 * This class does not know threads, clocks or networks. It gets the time and the
 * messages from outside. Therefore every situation can be repeated exactly.
 */
public final class Server {

    public enum Role {
        FOLLOWER, CANDIDATE, LEADER
    }

    static final int HEARTBEAT = 100;
    private static final int MIN_TIMEOUT = 300;
    private static final int MAX_TIMEOUT = 600;
    private static final int MAX_ENTRIES = 20;

    private final int id;
    private final int serverCount;
    private final Storage storage;
    private final Consumer<Message> network;
    private final Random random;

    // Everything below is lost in a crash.
    private Role role = Role.FOLLOWER;
    private int committed;
    private int applied;
    private final Map<String, String> data = new TreeMap<>();
    private final Set<Integer> votes = new HashSet<>();
    private long nextAction;

    // Only for the leader: what does it know about the others?
    private final int[] nextIndex;
    private final int[] matchIndex;

    Server(int id, int serverCount, Storage storage, Consumer<Message> network, Random random, long now) {
        this.id = id;
        this.serverCount = serverCount;
        this.storage = storage;
        this.network = network;
        this.random = random;
        this.nextIndex = new int[serverCount];
        this.matchIndex = new int[serverCount];
        waitForLeader(now);
    }

    // The random time prevents that all servers become candidates together and
    // everybody only votes for themselves.
    private void waitForLeader(long now) {
        nextAction = now + MIN_TIMEOUT + random.nextInt(MAX_TIMEOUT - MIN_TIMEOUT);
    }

    // ----- Time -----

    long nextAction() {
        return nextAction;
    }

    void tick(long now) {
        if (now < nextAction) {
            return;
        }
        if (role == Role.LEADER) {
            nextAction = now + HEARTBEAT;
            sendEntries();
        } else {
            startElection(now);
        }
    }

    // ----- Election -----

    private void startElection(long now) {
        role = Role.CANDIDATE;
        storage.startTerm(storage.term() + 1, id);
        votes.clear();
        votes.add(id);
        waitForLeader(now);
        for (int other = 0; other < serverCount; other++) {
            if (other != id) {
                network.accept(new Message.VoteRequest(id, other, storage.term(), storage.lastIndex(),
                        storage.termAt(storage.lastIndex())));
            }
        }
        becomeLeaderIfElected(now);
    }

    private void becomeLeaderIfElected(long now) {
        if (role == Role.CANDIDATE && votes.size() > serverCount / 2) {
            role = Role.LEADER;
            for (int i = 0; i < serverCount; i++) {
                nextIndex[i] = storage.lastIndex() + 1;
                matchIndex[i] = 0;
            }
            // Entries of older terms become final only together with an entry
            // of the own term. So the leader creates one immediately.
            append(Entry.NOTHING);
            nextAction = now + HEARTBEAT;
        }
    }

    private void handle(Message.VoteRequest request, long now) {

        int lastTerm = storage.termAt(storage.lastIndex());
        boolean complete = request.lastTerm() > lastTerm
                || request.lastTerm() == lastTerm && request.lastIndex() >= storage.lastIndex();
        boolean free = storage.votedFor() == Storage.NOBODY || storage.votedFor() == request.from();
        boolean granted = request.term() == storage.term() && complete && free;

        if (granted) {
            // It must be stored before answering. A server that forgets its
            // vote could vote twice after a crash.
            storage.vote(request.from());
            waitForLeader(now);
        }

        network.accept(new Message.Vote(id, request.from(), storage.term(), granted));
    }

    // ----- Messages -----

    void receive(Message message, long now) {

        // Somebody knows a later term, so the own knowledge is too old.
        if (message.term() > storage.term()) {
            storage.startTerm(message.term(), Storage.NOBODY);
            if (role == Role.LEADER) {
                waitForLeader(now);
            }
            role = Role.FOLLOWER;
        }

        switch (message) {
            case Message.VoteRequest request -> handle(request, now);
            case Message.Vote vote -> {
                if (vote.granted() && vote.term() == storage.term()) {
                    votes.add(vote.from());
                    becomeLeaderIfElected(now);
                }
            }
            case Message.Append append -> handle(append, now);
            case Message.AppendReply reply -> handle(reply);
        }
    }

    // ----- Replication -----

    // Returns false if this server is not the leader.
    boolean submit(String command) {
        if (role != Role.LEADER) {
            return false;
        }
        append(command);
        return true;
    }

    private void append(String command) {
        storage.append(new Entry(storage.term(), command));
        matchIndex[id] = storage.lastIndex();
        sendEntries();
        commit();
    }

    private void sendEntries() {
        for (int other = 0; other < serverCount; other++) {
            if (other != id) {
                sendEntries(other);
            }
        }
    }

    private void sendEntries(int other) {
        int previous = nextIndex[other] - 1;
        network.accept(new Message.Append(id, other, storage.term(), previous, storage.termAt(previous),
                storage.entriesAfter(previous, MAX_ENTRIES), committed));
    }

    private void handle(Message.Append append, long now) {

        if (append.term() < storage.term()) {
            // An old leader that does not know about the new term yet
            network.accept(new Message.AppendReply(id, append.from(), storage.term(), false, 0));
            return;
        }

        role = Role.FOLLOWER;
        waitForLeader(now);
        int previous = append.previousIndex();

        if (previous > storage.lastIndex() || storage.termAt(previous) != append.previousTerm()) {
            // Something before is missing or different.
            int hint = Math.min(previous - 1, storage.lastIndex());
            network.accept(new Message.AppendReply(id, append.from(), storage.term(), false, hint));
            return;
        }

        int index = previous;

        for (Entry entry : append.entries()) {
            index++;
            if (index <= storage.lastIndex() && storage.termAt(index) != entry.term()) {
                // Entries of an old leader that were never final
                storage.removeFrom(index);
            }
            // Messages can arrive in the wrong order. An old one must not
            // remove entries that are already correct.
            if (index > storage.lastIndex()) {
                storage.append(entry);
            }
        }

        // Entries after index are possibly wrong, so they are not final.
        committed = Math.max(committed, Math.min(append.committed(), index));
        apply();
        network.accept(new Message.AppendReply(id, append.from(), storage.term(), true, index));
    }

    private void handle(Message.AppendReply reply) {

        if (role != Role.LEADER || reply.term() != storage.term()) {
            return;
        }

        int other = reply.from();

        if (reply.success()) {
            matchIndex[other] = Math.max(matchIndex[other], reply.index());
            nextIndex[other] = Math.max(nextIndex[other], matchIndex[other] + 1);
            commit();
            if (reply.index() == nextIndex[other] - 1 && nextIndex[other] <= storage.lastIndex()) {
                sendEntries(other);
            }
        } else {
            int next = Math.max(matchIndex[other], reply.index()) + 1;
            if (next < nextIndex[other]) {
                nextIndex[other] = next;
                sendEntries(other);
            }
        }
    }

    /*
     * Counting is only allowed for entries of the own term. An older entry can
     * be stored by a majority and still be replaced by another leader (see
     * figure 8 in the Raft paper).
     */
    private void commit() {
        for (int index = storage.lastIndex(); index > committed && storage.termAt(index) == storage.term(); index--) {
            int count = 0;
            for (int match : matchIndex) {
                count += match >= index ? 1 : 0;
            }
            if (count > serverCount / 2) {
                committed = index;
                apply();
                return;
            }
        }
    }

    // Executes the final commands: "x=5" sets a value.
    private void apply() {
        while (applied < committed) {
            String[] parts = storage.entry(++applied).command().split("=", 2);
            if (parts.length == 2) {
                data.put(parts[0], parts[1]);
            }
        }
    }

    // ----- Information -----

    public int id() {
        return id;
    }

    public Role role() {
        return role;
    }

    public int term() {
        return storage.term();
    }

    public int committed() {
        return committed;
    }

    public List<Entry> log() {
        return storage.entries();
    }

    public Map<String, String> data() {
        return Map.copyOf(data);
    }

    Entry entry(int index) {
        return storage.entry(index);
    }

    int lastIndex() {
        return storage.lastIndex();
    }
}
