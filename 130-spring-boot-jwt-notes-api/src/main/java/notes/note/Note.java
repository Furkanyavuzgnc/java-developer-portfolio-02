// 130-Note.java
// Author: Furkan Yavuz Genç
// Description: A note that belongs to one user.

package notes.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "ownerId"))
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long ownerId;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(nullable = false, length = 10_000)
    private String text;

    @Column(nullable = false)
    private Instant changedAt;

    protected Note() {
    }

    Note(Long ownerId, String title, String text) {
        this.ownerId = ownerId;
        change(title, text);
    }

    void change(String newTitle, String newText) {
        title = newTitle;
        text = newText;
        changedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getText() {
        return text;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
