// 091-Road.java
// Author: Furkan Yavuz Genç
// Description: A road from one city to another with its length, travel time
// and toll.

package routes;

public record Road(String from, String to, int kilometers, int minutes, int tollCents) {

    public Road reversed() {
        return new Road(to, from, kilometers, minutes, tollCents);
    }
}
