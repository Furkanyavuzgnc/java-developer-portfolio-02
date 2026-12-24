// 091-RoadMap.java
// Author: Furkan Yavuz Genç
// Description: A weighted graph. The cities are the nodes and the roads are
// the edges.

package routes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class RoadMap {

    // City names are found without regard to upper and lower case.
    private final Map<String, List<Road>> roads = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    // Every road can be used in both directions.
    public void addRoad(Road road) {

        if (road.kilometers() <= 0 || road.minutes() <= 0 || road.tollCents() < 0) {
            // Dijkstra's algorithm is wrong for negative costs.
            throw new IllegalArgumentException("The values of a road must be positive.");
        }

        roads.computeIfAbsent(road.from(), _ -> new ArrayList<>()).add(road);
        roads.computeIfAbsent(road.to(), _ -> new ArrayList<>()).add(road.reversed());
    }

    public Set<String> cities() {
        return roads.keySet();
    }

    public List<Road> roadsFrom(String city) {
        return roads.getOrDefault(city, List.of());
    }

    // Return the name with its official spelling.
    public String cityNamed(String name) {
        return cities().stream()
                .filter(city -> city.equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The city '" + name + "' is unknown."));
    }

    // Invented cities, so the numbers do not have to match the real world.
    public static RoadMap example() {

        RoadMap map = new RoadMap();
        map.addRoad(new Road("Northport", "Riverton", 90, 55, 600));
        map.addRoad(new Road("Northport", "Oakfield", 70, 70, 0));
        map.addRoad(new Road("Oakfield", "Riverton", 45, 50, 0));
        map.addRoad(new Road("Riverton", "Centerville", 110, 60, 950));
        map.addRoad(new Road("Riverton", "Mill Valley", 60, 65, 0));
        map.addRoad(new Road("Mill Valley", "Centerville", 65, 70, 0));
        map.addRoad(new Road("Oakfield", "Pinehill", 80, 95, 0));
        map.addRoad(new Road("Pinehill", "Centerville", 75, 80, 0));
        map.addRoad(new Road("Centerville", "Lakeside", 85, 50, 700));
        map.addRoad(new Road("Centerville", "Stonebridge", 50, 45, 0));
        map.addRoad(new Road("Stonebridge", "Lakeside", 55, 60, 0));
        map.addRoad(new Road("Lakeside", "Southbay", 120, 65, 1100));
        map.addRoad(new Road("Stonebridge", "Southbay", 150, 140, 0));
        map.addRoad(new Road("Pinehill", "Eastwood", 95, 100, 0));
        map.addRoad(new Road("Eastwood", "Stonebridge", 60, 55, 200));

        // An island that has a road but no connection to the other cities.
        map.addRoad(new Road("Gull Island", "Lighthouse", 12, 18, 0));
        return map;
    }
}
