// 099-Passenger.java
// Author: Furkan Yavuz Genç
// Description: A person who wants to go from one floor to another.

package elevator;

public final class Passenger {

    private final int id;
    private final int from;
    private final int to;
    private final int createdAt;
    private int enteredAt = -1;
    private int arrivedAt = -1;

    public Passenger(int id, int from, int to, int createdAt) {

        if (from == to) {
            throw new IllegalArgumentException("The start and the destination must be different.");
        }

        this.id = id;
        this.from = from;
        this.to = to;
        this.createdAt = createdAt;
    }

    public int id() {
        return id;
    }

    public int from() {
        return from;
    }

    public int to() {
        return to;
    }

    public Direction direction() {
        return to > from ? Direction.UP : Direction.DOWN;
    }

    void enter(int time) {
        enteredAt = time;
    }

    void arrive(int time) {
        arrivedAt = time;
    }

    public boolean hasArrived() {
        return arrivedAt >= 0;
    }

    public int waitingTime() {
        return enteredAt - createdAt;
    }

    public int travelTime() {
        return arrivedAt - createdAt;
    }
}
