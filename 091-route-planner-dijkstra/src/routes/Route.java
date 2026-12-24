// 091-Route.java
// Author: Furkan Yavuz Genç
// Description: A complete route as a list of connected roads.

package routes;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public record Route(List<Road> roads) {

    public Route {
        roads = List.copyOf(roads);
    }

    private int sum(ToIntFunction<Road> value) {
        return roads.stream().mapToInt(value).sum();
    }

    public int kilometers() {
        return sum(Road::kilometers);
    }

    public int minutes() {
        return sum(Road::minutes);
    }

    public int tollCents() {
        return sum(Road::tollCents);
    }

    public long cost(Goal goal) {
        return roads.stream().mapToLong(goal::cost).sum();
    }

    public List<String> cities() {

        if (roads.isEmpty()) {
            return List.of();
        }

        List<String> cities = new ArrayList<>(List.of(roads.getFirst().from()));
        roads.forEach(road -> cities.add(road.to()));
        return cities;
    }
}
