// 106-LinkService.java
// Author: Furkan Yavuz Genç
// Description: Creates, finds and deletes links.

package shortener.link;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import shortener.ShortenerProperties;

import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
public class LinkService {

    private static final int MAX_ATTEMPTS = 5;

    private final LinkRepository repository;
    private final LinkCache cache;
    private final CodeGenerator generator;
    private final ShortenerProperties properties;

    public LinkService(LinkRepository repository, LinkCache cache, CodeGenerator generator,
                       ShortenerProperties properties) {
        this.repository = repository;
        this.cache = cache;
        this.generator = generator;
        this.properties = properties;
    }

    public LinkResponse create(LinkRequest request) {

        String url = checkUrl(request.url());
        Instant now = Instant.now();
        Instant expiresAt = request.validDays() == null ? null : now.plus(Duration.ofDays(request.validDays()));

        if (request.alias() != null) {
            try {
                return toResponse(repository.saveAndFlush(new Link(request.alias(), url, now, expiresAt)));
            } catch (DataIntegrityViolationException e) {
                throw new LinkException(HttpStatus.CONFLICT, "The alias '" + request.alias() + "' is already used.");
            }
        }

        // A random code is almost never used twice, but it is possible.
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            try {
                return toResponse(repository.saveAndFlush(new Link(generator.next(), url, now, expiresAt)));
            } catch (DataIntegrityViolationException e) {
                // Try the next code.
            }
        }

        throw new LinkException(HttpStatus.SERVICE_UNAVAILABLE, "No free code was found. Please try again.");
    }

    // Only normal web addresses are allowed. "javascript:" or "file:" links
    // would be dangerous for the visitors.
    private String checkUrl(String text) {

        try {
            URI uri = new URI(text.strip()).parseServerAuthority();
            String scheme = String.valueOf(uri.getScheme()).toLowerCase(Locale.ROOT);

            if (!scheme.equals("http") && !scheme.equals("https") || uri.getHost() == null) {
                throw new LinkException(HttpStatus.BAD_REQUEST, "Only http and https addresses are allowed.");
            }

            // A link to this service could redirect in circles.
            if (uri.getHost().equalsIgnoreCase(properties.baseUrl().getHost())) {
                throw new LinkException(HttpStatus.BAD_REQUEST, "Links to this service cannot be shortened.");
            }

            return uri.toASCIIString();
        } catch (URISyntaxException e) {
            throw new LinkException(HttpStatus.BAD_REQUEST, "This is not a valid address.");
        }
    }

    // The address comes from the cache, only the counter needs the database.
    @Transactional
    public URI follow(String code) {

        LinkTarget target = cache.find(code).orElseThrow(() -> notFound(code));

        if (target.isExpired(Instant.now())) {
            throw new LinkException(HttpStatus.GONE, "This link has expired.");
        }

        repository.addClick(code);
        return URI.create(target.url());
    }

    public LinkResponse get(String code) {
        return toResponse(repository.findById(code).orElseThrow(() -> notFound(code)));
    }

    public void delete(String code) {

        if (!repository.existsById(code)) {
            throw notFound(code);
        }

        repository.deleteById(code);
        cache.forget(code);
    }

    private static LinkException notFound(String code) {
        return new LinkException(HttpStatus.NOT_FOUND, "There is no link with the code '" + code + "'.");
    }

    private LinkResponse toResponse(Link link) {
        return new LinkResponse(link.getId(), properties.baseUrl() + "/" + link.getId(), link.getUrl(),
                link.getClicks(), link.getCreatedAt(), link.getExpiresAt());
    }
}
