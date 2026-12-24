// 097-TrackHit.java
// Author: Furkan Yavuz Genç
// Description: A search result that joins values from all three tables.

package catalog.model;

public record TrackHit(String artist, String album, int year, Track track) {
}
