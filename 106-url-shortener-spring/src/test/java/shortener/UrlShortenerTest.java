// 106-UrlShortenerTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the API, the redirect, the cache and simultaneous
// clicks.

package shortener;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import shortener.link.Link;
import shortener.link.LinkRepository;
import shortener.link.LinkService;

import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UrlShortenerTest {

    @Autowired
    private MockMvc web;

    @Autowired
    private LinkRepository repository;

    @Autowired
    private LinkService service;

    @Autowired
    private CacheManager caches;

    @BeforeEach
    void clear() {
        repository.deleteAll();
        caches.getCache("links").clear();
    }

    private ResultActions create(String json) throws Exception {
        return web.perform(post("/api/links").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void createsARandomCodeAndRedirects() throws Exception {

        create("{\"url\": \"https://example.com/page?a=1&b=2\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortUrl").value(startsWith("http://localhost:8080/")));

        String code = repository.findAll().getFirst().getId();

        web.perform(get("/" + code))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/page?a=1&b=2"));
        web.perform(get("/api/links/" + code)).andExpect(jsonPath("$.clicks").value(1));
    }

    @Test
    void anAliasCanBeUsedOnlyOnce() throws Exception {
        create("{\"url\": \"https://example.com/1\", \"alias\": \"my-link\"}").andExpect(status().isCreated());
        create("{\"url\": \"https://example.com/2\", \"alias\": \"my-link\"}").andExpect(status().isConflict());
        web.perform(get("/my-link")).andExpect(header().string("Location", "https://example.com/1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "file:///etc/passwd", "example.com", "https://", "",
            "http://localhost:8080/abcd", "https://exa mple.com", "mailto:a@example.com"})
    void rejectsUnsafeAddresses(String url) throws Exception {
        create("{\"url\": \"" + url + "\"}").andExpect(status().isBadRequest());
        assertEquals(0, repository.count());
    }

    @Test
    void expiredLinksAreGone() throws Exception {
        Instant now = Instant.now();
        repository.save(new Link("expired", "https://example.com", now.minusSeconds(100), now.minusSeconds(1)));
        web.perform(get("/expired")).andExpect(status().isGone());
    }

    @Test
    void deletedLinksDisappearFromTheCache() throws Exception {

        create("{\"url\": \"https://example.com\", \"alias\": \"temporary\"}");
        web.perform(get("/temporary")).andExpect(status().isFound());
        assertNotNull(caches.getCache("links").get("temporary"));

        web.perform(delete("/api/links/temporary")).andExpect(status().isNoContent());
        web.perform(get("/temporary")).andExpect(status().isNotFound());
        assertNull(caches.getCache("links").get("temporary"));
    }

    @Test
    void countsSimultaneousClicksCorrectly() throws Exception {

        create("{\"url\": \"https://example.com\", \"alias\": \"popular\"}");

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 200; i++) {
                executor.submit(() -> service.follow("popular"));
            }
        }

        assertEquals(200, repository.findById("popular").orElseThrow().getClicks());
    }

    @Test
    void theStartPageIsNotAShortCode() throws Exception {
        web.perform(get("/index.html")).andExpect(status().isOk());
        web.perform(get("/unknown")).andExpect(status().isNotFound());
    }
}
