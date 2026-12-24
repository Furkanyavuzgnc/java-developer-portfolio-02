// 083-QueuePolicy.java
// Author: Furkan Yavuz Genç
// Description: How customers wait: in one common queue or in separate queues
// for each checkout.

package market;

public enum QueuePolicy {

    SINGLE_QUEUE("one common queue"),
    SHORTEST_QUEUE("everybody picks the shortest queue"),
    RANDOM_QUEUE("everybody picks a random queue");

    private final String description;

    QueuePolicy(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
