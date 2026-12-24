// 106-LinkCache.java
// Author: Furkan Yavuz Genç
// Description: Loads redirect targets and remembers them. It is a separate
// class, because Spring caches only calls from outside.

package shortener.link;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class LinkCache {

    private final LinkRepository repository;

    public LinkCache(LinkRepository repository) {
        this.repository = repository;
    }

    // Unknown codes are not cached. They would fill the cache with rubbish.
    @Cacheable(cacheNames = "links", unless = "#result == null")
    public Optional<LinkTarget> find(String code) {
        return repository.findById(code).map(link -> new LinkTarget(link.getUrl(), link.getExpiresAt()));
    }

    @CacheEvict(cacheNames = "links")
    public void forget(String code) {
        // The annotation does the work.
    }
}
