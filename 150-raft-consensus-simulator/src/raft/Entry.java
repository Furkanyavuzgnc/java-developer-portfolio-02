// 150-Entry.java
// Author: Furkan Yavuz Genç
// Description: One line of the replicated log.

package raft;

// term: the election period in which a leader has created it
public record Entry(int term, String command) {

    // Every new leader starts with an entry without a command.
    static final String NOTHING = "";
}
