// 130-RefreshTokenRepository.java
// Author: Furkan Yavuz Genç
// Description: Access to the table of refresh tokens.

package notes.security;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByHash(String hash);

    // Checks and changes in one step. If two requests use the same token at
    // the same time, only one of them gets the result 1.
    @Modifying
    @Query("update RefreshToken t set t.used = true where t.hash = :hash and t.used = false")
    int markAsUsed(String hash);

    @Modifying
    @Query("delete from RefreshToken t where t.userId = :userId")
    void deleteAllOfUser(Long userId);

    @Modifying
    @Query("delete from RefreshToken t where t.expiresAt < :now")
    void deleteExpired(Instant now);
}
