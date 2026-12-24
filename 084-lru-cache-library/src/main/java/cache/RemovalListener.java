// 084-RemovalListener.java
// Author: Furkan Yavuz Genç
// Description: Is informed about every entry that leaves the cache.

package cache;

@FunctionalInterface
public interface RemovalListener<K, V> {

    enum Reason {
        EVICTED, EXPIRED, REMOVED, REPLACED
    }

    void onRemoval(K key, V value, Reason reason);
}
