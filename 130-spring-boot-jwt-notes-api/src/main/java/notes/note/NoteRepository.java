// 130-NoteRepository.java
// Author: Furkan Yavuz Genç
// Description: Access to the notes. Every method needs the owner, so foreign
// notes can never be found by accident.

package notes.note;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.Optional;

// The base interface "Repository" has no methods. JpaRepository would also
// offer findById without an owner.
public interface NoteRepository extends Repository<Note, Long> {

    Note save(Note note);

    void delete(Note note);

    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    // "locate" searches for the plain text. With "like", the characters % and _
    // would have a special meaning.
    @Query("""
            select n from Note n where n.ownerId = :ownerId
            and (locate(lower(:search), lower(n.title)) > 0 or locate(lower(:search), lower(n.text)) > 0)
            order by n.changedAt desc, n.id desc
            """)
    Page<Note> search(Long ownerId, String search, Pageable page);

    @Query("select n from Note n where n.ownerId = :ownerId order by n.changedAt desc, n.id desc")
    Page<Note> findAllOfOwner(Long ownerId, Pageable page);
}
