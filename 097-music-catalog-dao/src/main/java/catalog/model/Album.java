// 097-Album.java
// Author: Furkan Yavuz Genç
// Description: An album with its tracks.

package catalog.model;

import java.util.List;

public record Album(long id, long artistId, String title, int year, List<Track> tracks) {

    public Album {
        tracks = List.copyOf(tracks);
    }

    public int seconds() {
        return tracks.stream().mapToInt(Track::seconds).sum();
    }
}
