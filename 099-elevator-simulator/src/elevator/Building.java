// 099-Building.java
// Author: Furkan Yavuz Genç
// Description: The building with its floors, elevators and waiting people.
// It runs the simulation second by second.

package elevator;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Building {

    private record Call(int floor, Direction direction) {
    }

    private final int floors;
    private final Dispatcher dispatcher;
    private final List<Elevator> elevators = new ArrayList<>();
    private final Map<Call, Deque<Passenger>> waiting = new HashMap<>();
    private final List<Passenger> everybody = new ArrayList<>();

    private int time;
    private int calls;

    public Building(int floors, int elevatorCount, int capacity, Dispatcher dispatcher) {

        if (floors < 2 || elevatorCount < 1 || capacity < 1) {
            throw new IllegalArgumentException("A building needs two floors and one elevator.");
        }

        this.floors = floors;
        this.dispatcher = dispatcher;

        // The elevators start on different floors.
        for (int i = 0; i < elevatorCount; i++) {
            elevators.add(new Elevator(i + 1, capacity, i * (floors - 1) / Math.max(1, elevatorCount - 1)));
        }
    }

    public Passenger addPassenger(int from, int to) {

        if (from < 0 || from >= floors || to < 0 || to >= floors) {
            throw new IllegalArgumentException("The floors go from 0 to " + (floors - 1) + ".");
        }

        Passenger passenger = new Passenger(everybody.size() + 1, from, to, time);
        everybody.add(passenger);

        Deque<Passenger> queue = waiting.computeIfAbsent(new Call(from, passenger.direction()),
                _ -> new ArrayDeque<>());
        queue.addLast(passenger);

        // The button is already pressed when somebody else is waiting there.
        if (queue.size() == 1) {
            assignCall(from, passenger.direction());
        }

        return passenger;
    }

    private void assignCall(int floor, Direction direction) {
        dispatcher.choose(elevators, floor, direction, calls++).addCall(floor, direction);
    }

    // Called by an elevator when its door is open.
    List<Passenger> board(int floor, Direction direction, int freePlaces) {

        Deque<Passenger> queue = waiting.getOrDefault(new Call(floor, direction), new ArrayDeque<>());
        List<Passenger> entering = new ArrayList<>();

        while (!queue.isEmpty() && entering.size() < freePlaces) {
            entering.add(queue.removeFirst());
        }

        return entering;
    }

    void callAgain(int floor, Direction direction) {
        if (waitingAt(floor, direction) > 0) {
            assignCall(floor, direction);
        }
    }

    public void step() {
        elevators.forEach(elevator -> elevator.step(this, time));
        time++;
    }

    public boolean isFinished() {
        return everybody.stream().allMatch(Passenger::hasArrived);
    }

    public int waitingAt(int floor, Direction direction) {
        Deque<Passenger> queue = waiting.get(new Call(floor, direction));
        return queue == null ? 0 : queue.size();
    }

    public int floors() {
        return floors;
    }

    public int time() {
        return time;
    }

    public List<Elevator> elevators() {
        return Collections.unmodifiableList(elevators);
    }

    public List<Passenger> passengers() {
        return Collections.unmodifiableList(everybody);
    }
}
