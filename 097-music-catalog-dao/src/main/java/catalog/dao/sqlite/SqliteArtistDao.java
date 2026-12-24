// 097-SqliteArtistDao.java
// Author: Furkan Yavuz Genç
// Description: The SQL statements for artists.

package catalog.dao.sqlite;

import catalog.dao.ArtistDao;
import catalog.model.Artist;
import catalog.model.ArtistStatistics;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SqliteArtistDao implements ArtistDao {

    private final Database database;

    public SqliteArtistDao(Database database) {
        this.database = database;
    }

    private static Artist map(ResultSet row) throws SQLException {
        return new Artist(row.getLong("id"), row.getString("name"), row.getString("country"));
    }

    @Override
    public Artist insert(String name, String country) {
        long id = database.insert("INSERT INTO artist (name, country) VALUES (?, ?)", name, country);
        return new Artist(id, name, country);
    }

    @Override
    public Optional<Artist> findByName(String name) {
        return database.query("SELECT * FROM artist WHERE name = ?", SqliteArtistDao::map, name)
                .stream().findFirst();
    }

    @Override
    public List<Artist> findAll() {
        return database.query("SELECT * FROM artist ORDER BY name", SqliteArtistDao::map);
    }

    // The joins multiply the rows: an album appears once for each track.
    // Therefore albums must be counted with DISTINCT.
    @Override
    public List<ArtistStatistics> statistics() {

        return database.query("""
                        SELECT artist.name,
                               COUNT(DISTINCT album.id)        AS albums,
                               COUNT(track.id)                 AS tracks,
                               COALESCE(SUM(track.seconds), 0) AS seconds
                        FROM artist
                        LEFT JOIN album ON album.artist_id = artist.id
                        LEFT JOIN track ON track.album_id = album.id
                        GROUP BY artist.id
                        ORDER BY seconds DESC, artist.name""",
                row -> new ArtistStatistics(row.getString("name"), row.getInt("albums"),
                        row.getInt("tracks"), row.getInt("seconds")));
    }

    @Override
    public boolean delete(long id) {
        return database.update("DELETE FROM artist WHERE id = ?", id) == 1;
    }
}
