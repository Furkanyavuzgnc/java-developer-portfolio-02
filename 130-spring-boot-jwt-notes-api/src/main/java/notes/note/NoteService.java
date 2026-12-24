// 130-NoteService.java
// Author: Furkan Yavuz Genç
// Description: The rules for notes.

package notes.note;

import notes.common.ApiException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NoteService {

    private static final int PAGE_SIZE = 20;

    private final NoteRepository notes;

    public NoteService(NoteRepository notes) {
        this.notes = notes;
    }

    @Transactional(readOnly = true)
    public Page<Note> find(Long ownerId, String search, int page) {
        PageRequest request = PageRequest.of(page, PAGE_SIZE);
        return search.isBlank() ? notes.findAllOfOwner(ownerId, request)
                : notes.search(ownerId, search.strip(), request);
    }

    // 404 also for notes of other users. 403 would reveal that they exist.
    @Transactional(readOnly = true)
    public Note get(Long ownerId, Long id) {
        return notes.findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "This note does not exist."));
    }

    public Note create(Long ownerId, String title, String text) {
        return notes.save(new Note(ownerId, title.strip(), text));
    }

    public Note change(Long ownerId, Long id, String title, String text) {
        Note note = get(ownerId, id);
        note.change(title.strip(), text);
        return note;
    }

    public void delete(Long ownerId, Long id) {
        notes.delete(get(ownerId, id));
    }
}
