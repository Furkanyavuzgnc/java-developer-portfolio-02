// 130-RefreshToken.java
// Author: Furkan Yavuz Genç
// Description: A token that can be exchanged once for a new pair of tokens.

package notes.security;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.Instant;

@Entity
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Like a password, the token itself is not stored.
    @Column(nullable = false, unique = true, length = 64)
    private String hash;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean used;

    protected RefreshToken() {
    }

    RefreshToken(String hash, Long userId, Instant expiresAt) {
        this.hash = hash;
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    public Long getUserId() {
        return userId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
