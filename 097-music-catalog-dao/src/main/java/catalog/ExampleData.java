// 097-ExampleData.java
// Author: Furkan Yavuz Genç
// Description: Fills an empty catalog with invented artists.

package catalog;

import catalog.dao.AlbumDao;
import catalog.dao.ArtistDao;
import catalog.model.Artist;
import catalog.model.Track;

import java.util.List;

final class ExampleData {

    private ExampleData() {
    }

    static void insert(ArtistDao artists, AlbumDao albums) {

        Artist foxes = artists.insert("The Paper Foxes", "Ireland");
        albums.insert(foxes.id(), "Night Trains", 2014, List.of(
                new Track(1, "Platform Nine", 214), new Track(2, "Paper Moon", 187),
                new Track(3, "Last Stop", 251)));
        albums.insert(foxes.id(), "Harbour Lights", 2019, List.of(
                new Track(1, "Salt", 199), new Track(2, "Moonrise", 233)));

        Artist river = artists.insert("Glass River", "Canada");
        albums.insert(river.id(), "Slow Water", 2021, List.of(
                new Track(1, "Source", 305), new Track(2, "Under the Moon", 342), new Track(3, "Delta", 418)));

        artists.insert("Kite Season", "Japan");
    }
}
