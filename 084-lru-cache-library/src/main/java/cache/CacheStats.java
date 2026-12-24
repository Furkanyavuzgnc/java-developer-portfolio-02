// 084-CacheStats.java
// Author: Furkan Yavuz Genç
// Description: An immutable snapshot of the cache statistics.

package cache;

public record CacheStats(long hits, long misses, long evictions, long expirations) {

    public double hitRate() {
        long requests = hits + misses;
        return requests == 0 ? 0 : (double) hits / requests;
    }
}
