// 097-ArtistStatistics.java
// Author: Furkan Yavuz Genç
// Description: The numbers of one artist, calculated by the database.

package catalog.model;

public record ArtistStatistics(String artist, int albums, int tracks, int seconds) {
}
