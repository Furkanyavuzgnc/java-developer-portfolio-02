// 136-City.java
// Author: Furkan Yavuz Genç
// Description: A place on the map.

package tsp;

public record City(double x, double y) {

    double distanceTo(City other) {
        return Math.hypot(x - other.x, y - other.y);
    }
}
