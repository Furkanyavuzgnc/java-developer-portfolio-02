// 120-FileVersionRepository.java
// Author: Furkan Yavuz Genç
// Description: The database access.

package storage.file;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface FileVersionRepository extends JpaRepository<FileVersion, Long> {

    List<FileVersion> findByNameOrderByVersionDesc(String name);

    Optional<FileVersion> findByNameAndVersion(String name, int version);

    boolean existsByHash(String hash);

    // Only the newest version of every file.
    @Query("""
            SELECT file FROM FileVersion file
            WHERE file.version = (SELECT MAX(other.version) FROM FileVersion other WHERE other.name = file.name)
            ORDER BY file.name""")
    List<FileVersion> findNewest();
}
