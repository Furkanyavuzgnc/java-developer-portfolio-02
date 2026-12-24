// 106-LinkTarget.java
// Author: Furkan Yavuz Genç
// Description: The small part of a link that is needed for a redirect. This
// object is kept in the cache.

package shortener.link;

import java.time.Instant;

public record LinkTarget(String url, Instant expiresAt) {

    public boolean isExpired(Instant now) {
        return expiresAt != null && !now.isBefore(expiresAt);
    }
}
