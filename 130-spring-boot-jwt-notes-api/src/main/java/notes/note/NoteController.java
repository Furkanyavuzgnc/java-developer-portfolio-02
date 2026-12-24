// 130-NoteController.java
// Author: Furkan Yavuz Genç
// Description: The addresses for notes. The owner always comes from the
// verified token.

package notes.note;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    public record NoteInput(@NotBlank @Size(max = 100) String title, @NotNull @Size(max = 10_000) String text) {
    }

    public record NoteView(Long id, String title, String text, Instant changedAt) {

        static NoteView of(Note note) {
            return new NoteView(note.getId(), note.getTitle(), note.getText(), note.getChangedAt());
        }
    }

    public record NotePage(List<NoteView> notes, int page, int pages, long total) {
    }

    private final NoteService service;

    public NoteController(NoteService service) {
        this.service = service;
    }

    @GetMapping
    public NotePage find(@AuthenticationPrincipal Jwt user, @RequestParam(defaultValue = "") @Size(max = 100) String search,
                         @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page) {
        Page<Note> result = service.find(ownerId(user), search, page);
        return new NotePage(result.map(NoteView::of).getContent(), page, result.getTotalPages(),
                result.getTotalElements());
    }

    @GetMapping("/{id}")
    public NoteView get(@AuthenticationPrincipal Jwt user, @PathVariable Long id) {
        return NoteView.of(service.get(ownerId(user), id));
    }

    @PostMapping
    public ResponseEntity<NoteView> create(@AuthenticationPrincipal Jwt user, @Valid @RequestBody NoteInput input) {
        NoteView note = NoteView.of(service.create(ownerId(user), input.title(), input.text()));
        return ResponseEntity.created(URI.create("/api/notes/" + note.id())).body(note);
    }

    @PutMapping("/{id}")
    public NoteView change(@AuthenticationPrincipal Jwt user, @PathVariable Long id,
                           @Valid @RequestBody NoteInput input) {
        return NoteView.of(service.change(ownerId(user), id, input.title(), input.text()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt user, @PathVariable Long id) {
        service.delete(ownerId(user), id);
    }

    private static Long ownerId(Jwt user) {
        return Long.valueOf(user.getSubject());
    }
}
