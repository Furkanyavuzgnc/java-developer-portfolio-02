// 100-TaskApiTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the complete application with real HTTP semantics and
// the in-memory database.

package tasks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tasks.task.Priority;
import tasks.task.Task;
import tasks.task.TaskRepository;

import java.time.Instant;
import java.time.LocalDate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TaskApiTest {

    @Autowired
    private MockMvc api;

    @Autowired
    private TaskRepository repository;

    @BeforeEach
    void clearDatabase() {
        repository.deleteAll();
    }

    private long save(String title) {
        return repository.save(new Task(title, null, Priority.NORMAL, null, Instant.now())).getId();
    }

    private ResultActions create(String json) throws Exception {
        return api.perform(post("/api/tasks").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions changeStatus(long id, String status) throws Exception {
        return api.perform(patch("/api/tasks/" + id + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"" + status + "\"}"));
    }

    @Test
    void createsATaskWithDefaultValues() throws Exception {

        create("{\"title\": \"  Write tests  \"}")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/tasks/")))
                .andExpect(jsonPath("$.title").value("Write tests"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("NORMAL"));

        assertEquals(1, repository.count());
    }

    @Test
    void reportsAllInvalidFields() throws Exception {

        create("{\"title\": \" \", \"dueDate\": \"" + LocalDate.now().minusDays(1) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.title").exists())
                .andExpect(jsonPath("$.fields.dueDate").exists());

        assertEquals(0, repository.count());
    }

    @Test
    void rejectsBrokenJsonAndUnknownPriorities() throws Exception {
        create("{\"title\": ").andExpect(status().isBadRequest());
        create("{\"title\": \"A\", \"priority\": \"EXTREME\"}").andExpect(status().isBadRequest());
    }

    @Test
    void filtersAndSplitsIntoPages() throws Exception {

        save("Buy milk");
        save("Buy bread");
        changeStatus(save("Call mum"), "DONE").andExpect(status().isOk());

        api.perform(get("/api/tasks").param("text", "BUY"))
                .andExpect(jsonPath("$.items", hasSize(2)));
        api.perform(get("/api/tasks").param("status", "DONE"))
                .andExpect(jsonPath("$.items[0].title").value("Call mum"));
        api.perform(get("/api/tasks").param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.totalItems").value(3));
        api.perform(get("/api/tasks").param("status", "UNKNOWN")).andExpect(status().isBadRequest());
    }

    @Test
    void updatesATask() throws Exception {

        long id = save("Old");

        api.perform(put("/api/tasks/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"New\", \"priority\": \"HIGH\"}"))
                .andExpect(status().isOk());

        // Load it again to be sure that the change was saved.
        api.perform(get("/api/tasks/" + id))
                .andExpect(jsonPath("$.title").value("New"))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void forbidsWrongStatusChanges() throws Exception {

        long id = save("Task");
        changeStatus(id, "DONE").andExpect(status().isOk());
        changeStatus(id, "IN_PROGRESS")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A task cannot change from DONE to IN_PROGRESS."));
        changeStatus(id, "OPEN").andExpect(status().isOk());
    }

    @Test
    void deletedTasksAreGone() throws Exception {

        long id = save("Task");

        api.perform(delete("/api/tasks/" + id)).andExpect(status().isNoContent());
        api.perform(get("/api/tasks/" + id)).andExpect(status().isNotFound());
        api.perform(delete("/api/tasks/" + id)).andExpect(status().isNotFound());
    }
}
