// 097-Track.java
// Author: Furkan Yavuz Genç
// Description: A song on an album.

package catalog.model;

public record Track(int position, String title, int seconds) {

    public String length() {
        return "%d:%02d".formatted(seconds / 60, seconds % 60);
    }
}
