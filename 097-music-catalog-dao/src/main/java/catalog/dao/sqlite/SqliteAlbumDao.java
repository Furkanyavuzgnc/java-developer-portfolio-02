// 097-SqliteAlbumDao.java
// Author: Furkan Yavuz Genç
// Description: The SQL statements for albums and tracks.

package catalog.dao.sqlite;

import catalog.dao.AlbumDao;
import catalog.model.Album;
import catalog.model.Track;
import catalog.model.TrackHit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SqliteAlbumDao implements AlbumDao {

    // One row of the join. The track is null for an album without tracks.
    private record AlbumRow(long id, long artistId, String title, int year, Track track) {
    }

    private final Database database;

    public SqliteAlbumDao(Database database) {
        this.database = database;
    }

    // An album without its tracks would be wrong, so both use one transaction.
    @Override
    public Album insert(long artistId, String title, int year, List<Track> tracks) {

        return database.inTransaction(() -> {

            long id = database.insert("INSERT INTO album (artist_id, title, release_year) VALUES (?, ?, ?)",
                    artistId, title, year);

            database.batch("INSERT INTO track (album_id, position, title, seconds) VALUES (?, ?, ?, ?)",
                    tracks.stream()
                            .map(track -> new Object[]{id, track.position(), track.title(), track.seconds()})
                            .toList());

            return new Album(id, artistId, title, year, tracks);
        });
    }

    // One query loads all albums with all tracks. A separate query for the
    // tracks of each album would be slow (the "N + 1 problem").
    @Override
    public List<Album> findByArtist(long artistId) {

        List<AlbumRow> rows = database.query("""
                        SELECT album.id, album.artist_id, album.title AS album_title, album.release_year,
                               track.position, track.title AS track_title, track.seconds
                        FROM album
                        LEFT JOIN track ON track.album_id = album.id
                        WHERE album.artist_id = ?
                        ORDER BY album.release_year, album.id, track.position""",
                row -> new AlbumRow(row.getLong("id"), row.getLong("artist_id"), row.getString("album_title"),
                        row.getInt("release_year"), row.getString("track_title") == null ? null
                        : new Track(row.getInt("position"), row.getString("track_title"), row.getInt("seconds"))),
                artistId);

        Map<Long, List<AlbumRow>> groups = new LinkedHashMap<>();
        rows.forEach(row -> groups.computeIfAbsent(row.id(), _ -> new ArrayList<>()).add(row));

        return groups.values().stream().map(SqliteAlbumDao::toAlbum).toList();
    }

    private static Album toAlbum(List<AlbumRow> rows) {

        AlbumRow first = rows.getFirst();
        List<Track> tracks = rows.stream().map(AlbumRow::track).filter(track -> track != null).toList();
        return new Album(first.id(), first.artistId(), first.title(), first.year(), tracks);
    }

    // instr compares exactly, so % and _ need no special treatment.
    @Override
    public List<TrackHit> searchTracks(String text) {

        return database.query("""
                        SELECT artist.name, album.title AS album_title, album.release_year,
                               track.position, track.title AS track_title, track.seconds
                        FROM track
                        JOIN album  ON album.id = track.album_id
                        JOIN artist ON artist.id = album.artist_id
                        WHERE instr(lower(track.title), lower(?)) > 0
                        ORDER BY artist.name, album.release_year, track.position""",
                row -> new TrackHit(row.getString("name"), row.getString("album_title"), row.getInt("release_year"),
                        new Track(row.getInt("position"), row.getString("track_title"), row.getInt("seconds"))),
                text);
    }

    @Override
    public boolean delete(long id) {
        return database.update("DELETE FROM album WHERE id = ?", id) == 1;
    }
}
