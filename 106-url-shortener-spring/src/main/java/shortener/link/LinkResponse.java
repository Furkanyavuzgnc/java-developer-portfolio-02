// 106-LinkResponse.java
// Author: Furkan Yavuz Genç
// Description: The JSON that describes a link.

package shortener.link;

import java.time.Instant;

public record LinkResponse(String code, String shortUrl, String url, long clicks,
                           Instant createdAt, Instant expiresAt) {
}
