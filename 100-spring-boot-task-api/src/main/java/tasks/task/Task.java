// 100-Task.java
// Author: Furkan Yavuz Genç
// Description: The database entity. It is never sent to the client directly.

package tasks.task;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "task")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(length = 1000)
    private String description;

    // Saved as text. Numbers would become wrong when the enum is changed.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    private LocalDate dueDate;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    // Hibernate uses this number to notice when two users change the same task.
    @Version
    private long version;

    // JPA needs a constructor without parameters.
    protected Task() {
    }

    public Task(String title, String description, Priority priority, LocalDate dueDate, Instant createdAt) {
        this.status = TaskStatus.OPEN;
        this.createdAt = createdAt;
        change(title, description, priority, dueDate);
    }

    public final void change(String newTitle, String newDescription, Priority newPriority, LocalDate newDueDate) {
        title = newTitle;
        description = newDescription;
        priority = newPriority;
        dueDate = newDueDate;
    }

    public void changeStatus(TaskStatus next) {

        if (next == status) {
            return;
        }
        if (!status.canChangeTo(next)) {
            throw new InvalidStatusChangeException(status, next);
        }

        status = next;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
