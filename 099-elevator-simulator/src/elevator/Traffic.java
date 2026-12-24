// 099-Traffic.java
// Author: Furkan Yavuz Genç
// Description: Creates passengers for typical times of the day.

package elevator;

import java.util.Random;

public enum Traffic {

    // Almost everybody arrives on the ground floor and goes up.
    MORNING {
        @Override
        int[] trip(int floors, Random random) {
            return random.nextInt(10) < 9 ? new int[]{0, 1 + random.nextInt(floors - 1)} : anyTrip(floors, random);
        }
    },

    // People move between all floors.
    NORMAL {
        @Override
        int[] trip(int floors, Random random) {
            return anyTrip(floors, random);
        }
    },

    // Almost everybody goes home.
    EVENING {
        @Override
        int[] trip(int floors, Random random) {
            return random.nextInt(10) < 9 ? new int[]{1 + random.nextInt(floors - 1), 0} : anyTrip(floors, random);
        }
    };

    abstract int[] trip(int floors, Random random);

    private static int[] anyTrip(int floors, Random random) {
        int from = random.nextInt(floors);
        int to = random.nextInt(floors - 1);
        return new int[]{from, to >= from ? to + 1 : to};
    }

    // Add on average one passenger every "pause" seconds.
    public void addPassengers(Building building, Random random, int pause) {
        if (random.nextInt(pause) == 0) {
            int[] trip = trip(building.floors(), random);
            building.addPassenger(trip[0], trip[1]);
        }
    }
}
