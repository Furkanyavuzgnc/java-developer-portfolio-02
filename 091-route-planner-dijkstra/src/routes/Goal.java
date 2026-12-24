// 091-Goal.java
// Author: Furkan Yavuz Genç
// Description: What the user wants to minimize. Each goal calculates the
// cost of a road in its own way.

package routes;

import java.util.function.ToLongFunction;

public enum Goal {

    SHORTEST("the shortest route", Road::kilometers),
    FASTEST("the fastest route", Road::minutes),

    // Fuel for one kilometer costs about 12 cents.
    CHEAPEST("the cheapest route", road -> road.tollCents() + 12L * road.kilometers());

    private final String description;
    private final ToLongFunction<Road> cost;

    Goal(String description, ToLongFunction<Road> cost) {
        this.description = description;
        this.cost = cost;
    }

    public String description() {
        return description;
    }

    public long cost(Road road) {
        return cost.applyAsLong(road);
    }
}
