// 097-AlbumDao.java
// Author: Furkan Yavuz Genç
// Description: The operations for albums and their tracks. An album is
// always saved and loaded as a whole.

package catalog.dao;

import catalog.model.Album;
import catalog.model.Track;
import catalog.model.TrackHit;

import java.util.List;

public interface AlbumDao {

    Album insert(long artistId, String title, int year, List<Track> tracks);

    List<Album> findByArtist(long artistId);

    List<TrackHit> searchTracks(String text);

    boolean delete(long id);
}
