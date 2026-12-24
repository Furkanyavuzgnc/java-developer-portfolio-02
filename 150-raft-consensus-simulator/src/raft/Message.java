// 150-Message.java
// Author: Furkan Yavuz Genç
// Description: Everything that the servers say to each other.

package raft;

import java.util.List;

public sealed interface Message {

    int from();

    int to();

    int term();

    // "Please vote for me. My last entry is ..."
    record VoteRequest(int from, int to, int term, int lastIndex, int lastTerm) implements Message {
    }

    record Vote(int from, int to, int term, boolean granted) implements Message {
    }

    /*
     * "I am the leader. After the entry previousIndex, these entries follow.
     * Everything up to committed is final." Without entries, it is only a
     * heartbeat.
     */
    record Append(int from, int to, int term, int previousIndex, int previousTerm, List<Entry> entries,
                  int committed) implements Message {
    }

    // success: my log is the same as yours up to index
    // otherwise: please try again, beginning after index
    record AppendReply(int from, int to, int term, boolean success, int index) implements Message {
    }
}
