// 106-Link.java
// Author: Furkan Yavuz Genç
// Description: The database entity of a short link.

package shortener.link;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;

@Entity
@Table(name = "link")
public class Link implements Persistable<String> {

    // The code itself is the primary key, so it can never exist twice.
    @Id
    @Column(length = 16)
    private String code;

    @Column(nullable = false, length = 2000)
    private String url;

    @Column(nullable = false)
    private long clicks;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant expiresAt;

    // Spring Data normally thinks that an entity with an id already exists and
    // would overwrite it. This field forces an INSERT, which fails for
    // duplicate codes.
    @Transient
    private boolean fresh = true;

    protected Link() {
    }

    public Link(String code, String url, Instant createdAt, Instant expiresAt) {
        this.code = code;
        this.url = url;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    @PostLoad
    @PostPersist
    void markAsSaved() {
        fresh = false;
    }

    @Override
    public String getId() {
        return code;
    }

    @Override
    public boolean isNew() {
        return fresh;
    }

    public String getUrl() {
        return url;
    }

    public long getClicks() {
        return clicks;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
