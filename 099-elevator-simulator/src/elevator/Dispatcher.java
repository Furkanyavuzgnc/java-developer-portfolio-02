// 099-Dispatcher.java
// Author: Furkan Yavuz Genç
// Description: Decides which elevator answers a call. The strategies can be
// compared with each other.

package elevator;

import java.util.Comparator;
import java.util.List;

public enum Dispatcher {

    // The elevators take turns, no matter where they are.
    ROUND_ROBIN {
        @Override
        Elevator choose(List<Elevator> elevators, int floor, Direction direction, int callNumber) {
            return elevators.get(callNumber % elevators.size());
        }
    },

    // The elevator with the smallest distance, even if it moves away.
    NEAREST {
        @Override
        Elevator choose(List<Elevator> elevators, int floor, Direction direction, int callNumber) {
            return elevators.stream()
                    .min(Comparator.comparingInt(elevator -> Math.abs(elevator.floor() - floor)))
                    .orElseThrow();
        }
    },

    // The elevator that will probably arrive first. Direction and stops count.
    SHORTEST_TIME {
        @Override
        Elevator choose(List<Elevator> elevators, int floor, Direction direction, int callNumber) {
            return elevators.stream()
                    .min(Comparator.comparingInt(elevator -> elevator.estimateArrival(floor, direction)))
                    .orElseThrow();
        }
    };

    abstract Elevator choose(List<Elevator> elevators, int floor, Direction direction, int callNumber);
}
