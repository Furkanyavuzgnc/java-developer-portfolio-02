// 099-Elevator.java
// Author: Furkan Yavuz Genç
// Description: One elevator. It serves all stops in its direction before it
// turns around (the LOOK algorithm).

package elevator;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public class Elevator {

    // Opening the door, moving people and closing the door.
    private static final int DOOR_SECONDS = 4;

    private final int number;
    private final int capacity;
    private final List<Passenger> passengers = new ArrayList<>();

    // Floors where an assigned passenger is waiting, separated by direction.
    private final TreeSet<Integer> upCalls = new TreeSet<>();
    private final TreeSet<Integer> downCalls = new TreeSet<>();

    private int floor;
    private Direction direction = Direction.NONE;
    private int doorTimer;
    private int movedFloors;

    public Elevator(int number, int capacity, int floor) {
        this.number = number;
        this.capacity = capacity;
        this.floor = floor;
    }

    void addCall(int callFloor, Direction callDirection) {
        calls(callDirection).add(callFloor);
    }

    private TreeSet<Integer> calls(Direction callDirection) {
        return callDirection == Direction.UP ? upCalls : downCalls;
    }

    // One second of simulated time.
    void step(Building building, int time) {

        if (doorTimer > 0) {
            doorTimer--;
            return;
        }

        chooseDirection();

        if (shouldStop()) {
            stop(building, time);
            return;
        }

        if (direction != Direction.NONE) {
            floor += direction.step();
            movedFloors++;
        }
    }

    // Continue in the same direction as long as there is a reason for it.
    private void chooseDirection() {

        if (direction != Direction.NONE && hasWorkAhead(direction)) {
            return;
        }

        if (hasWorkHere()) {
            // Turn around if only people for the other direction are waiting.
            if (direction != Direction.NONE && !calls(direction).contains(floor)
                    && calls(direction.opposite()).contains(floor)) {
                direction = direction.opposite();
            } else if (direction == Direction.NONE) {
                direction = upCalls.contains(floor) ? Direction.UP : Direction.DOWN;
            }
            return;
        }

        if (direction != Direction.NONE && hasWorkAhead(direction.opposite())) {
            direction = direction.opposite();
        } else if (hasWorkAhead(Direction.UP)) {
            direction = Direction.UP;
        } else if (hasWorkAhead(Direction.DOWN)) {
            direction = Direction.DOWN;
        } else {
            direction = Direction.NONE;
        }
    }

    private boolean hasWorkHere() {
        return upCalls.contains(floor) || downCalls.contains(floor)
                || passengers.stream().anyMatch(passenger -> passenger.to() == floor);
    }

    private boolean hasWorkAhead(Direction way) {

        if (way == Direction.UP) {
            return upCalls.higher(floor) != null || downCalls.higher(floor) != null
                    || passengers.stream().anyMatch(passenger -> passenger.to() > floor);
        }

        return upCalls.lower(floor) != null || downCalls.lower(floor) != null
                || passengers.stream().anyMatch(passenger -> passenger.to() < floor);
    }

    // Stop for passengers who want to leave and for people who want to go in
    // the same direction. A full elevator does not stop for new people.
    private boolean shouldStop() {

        if (passengers.stream().anyMatch(passenger -> passenger.to() == floor)) {
            return true;
        }

        return direction != Direction.NONE && calls(direction).contains(floor) && passengers.size() < capacity;
    }

    private void stop(Building building, int time) {

        doorTimer = DOOR_SECONDS;

        passengers.removeIf(passenger -> {
            if (passenger.to() == floor) {
                passenger.arrive(time);
                return true;
            }
            return false;
        });

        // Nobody wants to continue, so people for the other direction may enter.
        if (!hasWorkAhead(direction) && !calls(direction).contains(floor)
                && calls(direction.opposite()).contains(floor)) {
            direction = direction.opposite();
        }

        if (calls(direction).remove(floor)) {
            List<Passenger> entering = building.board(floor, direction, capacity - passengers.size());
            entering.forEach(passenger -> passenger.enter(time));
            passengers.addAll(entering);

            // People who did not fit in must press the button again.
            building.callAgain(floor, direction);
        }
    }

    // An estimate of the seconds until this elevator can pick somebody up.
    int estimateArrival(int callFloor, Direction callDirection) {

        int stops = upCalls.size() + downCalls.size()
                + (int) passengers.stream().mapToInt(Passenger::to).distinct().count();
        int distance;

        boolean onTheWay = direction == Direction.NONE
                || direction == callDirection && (callFloor - floor) * direction.step() >= 0;

        if (onTheWay) {
            distance = Math.abs(callFloor - floor);
        } else {
            // First to the last stop, then back to the caller.
            int turn = turningFloor();
            distance = Math.abs(turn - floor) + Math.abs(turn - callFloor);
        }

        int fullPenalty = passengers.size() >= capacity ? 20 : 0;
        return distance + stops * DOOR_SECONDS + doorTimer + fullPenalty;
    }

    private int turningFloor() {

        int turn = floor;

        for (TreeSet<Integer> calls : List.of(upCalls, downCalls)) {
            if (!calls.isEmpty()) {
                turn = direction == Direction.UP ? Math.max(turn, calls.last()) : Math.min(turn, calls.first());
            }
        }

        for (Passenger passenger : passengers) {
            turn = direction == Direction.UP ? Math.max(turn, passenger.to()) : Math.min(turn, passenger.to());
        }

        return turn;
    }

    public int number() {
        return number;
    }

    public int floor() {
        return floor;
    }

    public Direction direction() {
        return direction;
    }

    public boolean isDoorOpen() {
        return doorTimer > 0;
    }

    public int passengerCount() {
        return passengers.size();
    }

    public int movedFloors() {
        return movedFloors;
    }
}
