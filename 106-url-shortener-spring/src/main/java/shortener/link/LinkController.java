// 106-LinkController.java
// Author: Furkan Yavuz Genç
// Description: The API for links and the redirect of short addresses.

package shortener.link;

import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
public class LinkController {

    private final LinkService service;

    public LinkController(LinkService service) {
        this.service = service;
    }

    @PostMapping("/api/links")
    public ResponseEntity<LinkResponse> create(@Valid @RequestBody LinkRequest request) {
        LinkResponse link = service.create(request);
        return ResponseEntity.created(URI.create("/api/links/" + link.code())).body(link);
    }

    @GetMapping("/api/links/{code}")
    public LinkResponse get(@PathVariable String code) {
        return service.get(code);
    }

    @DeleteMapping("/api/links/{code}")
    public ResponseEntity<Void> delete(@PathVariable String code) {
        service.delete(code);
        return ResponseEntity.noContent().build();
    }

    // 302 instead of 301: browsers remember a permanent redirect forever, and
    // later clicks would not be counted anymore.
    @GetMapping("/{code:[A-Za-z0-9_-]{4,16}}")
    public ResponseEntity<Void> follow(@PathVariable String code) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(service.follow(code))
                .cacheControl(CacheControl.noStore())
                .build();
    }

    @ExceptionHandler(LinkException.class)
    public ProblemDetail handle(LinkException error) {
        return ProblemDetail.forStatusAndDetail(error.status(), error.getMessage());
    }
}
