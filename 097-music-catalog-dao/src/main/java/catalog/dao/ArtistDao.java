// 097-ArtistDao.java
// Author: Furkan Yavuz Genç
// Description: The operations for artists. The rest of the program does not
// know that SQL is used.

package catalog.dao;

import catalog.model.Artist;
import catalog.model.ArtistStatistics;

import java.util.List;
import java.util.Optional;

public interface ArtistDao {

    Artist insert(String name, String country);

    Optional<Artist> findByName(String name);

    List<Artist> findAll();

    List<ArtistStatistics> statistics();

    boolean delete(long id);
}
