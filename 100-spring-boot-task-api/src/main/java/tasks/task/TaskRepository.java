// 100-TaskRepository.java
// Author: Furkan Yavuz Genç
// Description: The database access. Spring Data creates the implementation.

package tasks.task;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {

    // Both filters are optional: null means "do not filter".
    @Query("""
            SELECT task FROM Task task
            WHERE (:status IS NULL OR task.status = :status)
              AND (:text IS NULL OR LOCATE(LOWER(:text), LOWER(task.title)) > 0)""")
    Page<Task> search(@Param("status") TaskStatus status, @Param("text") String text, Pageable page);
}
