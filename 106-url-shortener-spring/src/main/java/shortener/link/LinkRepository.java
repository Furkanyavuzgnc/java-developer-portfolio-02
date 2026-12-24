// 106-LinkRepository.java
// Author: Furkan Yavuz Genç
// Description: The database access.

package shortener.link;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LinkRepository extends JpaRepository<Link, String> {

    // The database adds the click. Loading, adding and saving in Java would
    // lose clicks when two visitors come at the same moment.
    @Modifying
    @Query("UPDATE Link link SET link.clicks = link.clicks + 1 WHERE link.code = :code")
    void addClick(@Param("code") String code);
}
