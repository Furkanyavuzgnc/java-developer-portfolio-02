// 091-RoutePlanner.java
// Author: Furkan Yavuz Genç
// Description: Dijkstra's algorithm: always continue from the city with the
// smallest known cost.

package routes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;

public class RoutePlanner {

    private record Stop(String city, long cost) {
    }

    private final RoadMap map;

    public RoutePlanner(RoadMap map) {
        this.map = map;
    }

    public Optional<Route> find(String from, String to, Goal goal) {
        return find(from, to, goal, Set.of(), Set.of());
    }

    // Some roads and cities can be blocked, for example because of an accident.
    private Optional<Route> find(String from, String to, Goal goal, Set<Road> blockedRoads, Set<String> blockedCities) {

        PriorityQueue<Stop> queue = new PriorityQueue<>(Comparator.comparingLong(Stop::cost));
        Map<String, Long> costs = new HashMap<>();
        Map<String, Road> arrivedBy = new HashMap<>();
        Set<String> finished = new HashSet<>();

        costs.put(from, 0L);
        queue.add(new Stop(from, 0));

        while (!queue.isEmpty()) {

            String city = queue.remove().city();

            // The queue may contain older and more expensive entries of a city.
            if (!finished.add(city)) {
                continue;
            }

            if (city.equals(to)) {
                return Optional.of(buildRoute(arrivedBy, from, to));
            }

            for (Road road : map.roadsFrom(city)) {

                if (blockedRoads.contains(road) || blockedCities.contains(road.to())) {
                    continue;
                }

                long cost = costs.get(city) + goal.cost(road);

                if (cost < costs.getOrDefault(road.to(), Long.MAX_VALUE)) {
                    costs.put(road.to(), cost);
                    arrivedBy.put(road.to(), road);
                    queue.add(new Stop(road.to(), cost));
                }
            }
        }

        return Optional.empty();
    }

    private static Route buildRoute(Map<String, Road> arrivedBy, String from, String to) {

        LinkedList<Road> roads = new LinkedList<>();

        for (String city = to; !city.equals(from); city = roads.getFirst().from()) {
            roads.addFirst(arrivedBy.get(city));
        }

        return new Route(roads);
    }

    // The best routes in the correct order (Yen's algorithm). Each new route
    // leaves an already known route at one of its cities.
    public List<Route> findAlternatives(String from, String to, Goal goal, int limit) {

        List<Route> best = new ArrayList<>();
        find(from, to, goal).ifPresent(best::add);

        if (best.isEmpty() || best.getFirst().roads().isEmpty()) {
            return best;
        }

        PriorityQueue<Route> candidates = new PriorityQueue<>(Comparator.comparingLong(route -> route.cost(goal)));

        while (best.size() < limit) {

            List<Road> last = best.getLast().roads();

            for (int i = 0; i < last.size(); i++) {

                List<Road> beginning = last.subList(0, i);
                Set<Road> blockedRoads = new HashSet<>();

                // Known routes with the same beginning must continue differently.
                for (Route known : best) {
                    if (known.roads().size() > i && known.roads().subList(0, i).equals(beginning)) {
                        blockedRoads.add(known.roads().get(i));
                    }
                }

                // Do not visit a city of the beginning again.
                Set<String> blockedCities = new HashSet<>();
                beginning.forEach(road -> blockedCities.add(road.from()));

                find(last.get(i).from(), to, goal, blockedRoads, blockedCities).ifPresent(rest -> {
                    List<Road> complete = new ArrayList<>(beginning);
                    complete.addAll(rest.roads());
                    Route route = new Route(complete);

                    if (!candidates.contains(route) && !best.contains(route)) {
                        candidates.add(route);
                    }
                });
            }

            if (candidates.isEmpty()) {
                break;
            }

            best.add(candidates.remove());
        }

        return best;
    }
}
