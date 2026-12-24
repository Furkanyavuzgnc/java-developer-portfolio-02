// 097-SqliteDaoTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the SQL statements with a real SQLite database that
// exists only in memory.

package catalog.dao.sqlite;

import catalog.dao.DaoException;
import catalog.model.Album;
import catalog.model.Artist;
import catalog.model.ArtistStatistics;
import catalog.model.Track;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteDaoTest {

    private Database database;
    private SqliteArtistDao artists;
    private SqliteAlbumDao albums;
    private Artist artist;

    @BeforeEach
    void openDatabase() {
        database = new Database("jdbc:sqlite::memory:");
        artists = new SqliteArtistDao(database);
        albums = new SqliteAlbumDao(database);
        artist = artists.insert("The Testers", "Nowhere");
    }

    @AfterEach
    void closeDatabase() {
        database.close();
    }

    @Test
    void findsArtistsIgnoringCase() {
        assertEquals(artist, artists.findByName("the testers").orElseThrow());
        assertTrue(artists.findByName("unknown").isEmpty());
    }

    @Test
    void artistNamesAreUnique() {
        DaoException error = assertThrows(DaoException.class, () -> artists.insert("THE TESTERS", "X"));
        assertEquals("This entry already exists.", error.getMessage());
    }

    @Test
    void loadsAlbumsWithTracksInTheCorrectOrder() {

        Album late = albums.insert(artist.id(), "Late", 2020, List.of(new Track(2, "B", 20), new Track(1, "A", 10)));
        Album empty = albums.insert(artist.id(), "Early", 2010, List.of());

        List<Album> found = albums.findByArtist(artist.id());

        assertEquals(List.of(empty.id(), late.id()), found.stream().map(Album::id).toList());
        assertEquals(List.of(), found.getFirst().tracks());
        assertEquals(List.of(new Track(1, "A", 10), new Track(2, "B", 20)), found.getLast().tracks());
    }

    // The second track has a position that is already used.
    @Test
    void aWrongTrackRollsBackTheWholeAlbum() {

        List<Track> tracks = List.of(new Track(1, "A", 10), new Track(1, "B", 20));

        assertThrows(DaoException.class, () -> albums.insert(artist.id(), "Broken", 2020, tracks));
        assertTrue(albums.findByArtist(artist.id()).isEmpty());

        // The connection still works after the rollback.
        albums.insert(artist.id(), "Good", 2020, List.of(new Track(1, "A", 10)));
        assertEquals(1, albums.findByArtist(artist.id()).size());
    }

    @Test
    void albumsNeedAnExistingArtist() {
        DaoException error = assertThrows(DaoException.class, () -> albums.insert(999, "X", 2020, List.of()));
        assertEquals("The related entry does not exist.", error.getMessage());
    }

    @Test
    void impossibleYearsAreRejected() {
        assertThrows(DaoException.class, () -> albums.insert(artist.id(), "X", 1200, List.of()));
    }

    @Test
    void deletingAnArtistDeletesAlbumsAndTracks() {

        albums.insert(artist.id(), "Album", 2020, List.of(new Track(1, "Song", 10)));

        assertTrue(artists.delete(artist.id()));
        assertFalse(artists.delete(artist.id()));
        assertTrue(albums.searchTracks("Song").isEmpty());
    }

    @Test
    void statisticsCountEveryAlbumOnce() {

        albums.insert(artist.id(), "One", 2020, List.of(new Track(1, "A", 10), new Track(2, "B", 20)));
        albums.insert(artist.id(), "Two", 2021, List.of(new Track(1, "C", 30)));
        artists.insert("Silent", "Nowhere");

        assertEquals(List.of(new ArtistStatistics("The Testers", 2, 3, 60),
                new ArtistStatistics("Silent", 0, 0, 0)), artists.statistics());
    }

    @Test
    void searchTreatsSpecialCharactersAsText() {

        albums.insert(artist.id(), "Album", 2020, List.of(new Track(1, "100% Pure", 10),
                new Track(2, "1000 Miles", 20), new Track(3, "It's Me", 30)));

        assertEquals(1, albums.searchTracks("100%").size());
        assertEquals(1, albums.searchTracks("it's").size());
        assertEquals("The Testers", albums.searchTracks("miles").getFirst().artist());
    }
}
