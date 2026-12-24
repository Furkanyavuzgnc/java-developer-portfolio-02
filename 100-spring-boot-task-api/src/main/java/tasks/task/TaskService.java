// 100-TaskService.java
// Author: Furkan Yavuz Genç
// Description: The business logic. Every public method runs in one
// transaction.

package tasks.task;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class TaskService {

    private static final int MAX_PAGE_SIZE = 100;

    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    public TaskResponse create(TaskRequest request) {
        Task task = new Task(request.title().strip(), request.description(), request.priority(),
                request.dueDate(), Instant.now());
        return TaskResponse.of(repository.save(task));
    }

    @Transactional(readOnly = true)
    public TaskResponse get(long id) {
        return TaskResponse.of(find(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> search(TaskStatus status, String text, int page, int size) {

        // A limit protects the server from requests such as size=1000000.
        PageRequest request = PageRequest.of(Math.max(0, page), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by("id"));
        return PageResponse.of(repository.search(status, text, request).map(TaskResponse::of));
    }

    // No save() is necessary: Hibernate notices the changes of a loaded entity
    // and writes them at the end of the transaction.
    public TaskResponse update(long id, TaskRequest request) {
        Task task = find(id);
        task.change(request.title().strip(), request.description(), request.priority(), request.dueDate());
        return TaskResponse.of(task);
    }

    public TaskResponse changeStatus(long id, TaskStatus status) {
        Task task = find(id);
        task.changeStatus(status);
        return TaskResponse.of(task);
    }

    public void delete(long id) {
        repository.delete(find(id));
    }

    private Task find(long id) {
        return repository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
    }
}
