// 120-FileStorageTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the API with a temporary folder.

package storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import storage.file.FileService;
import storage.file.FileVersion;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileStorageTest {

    @TempDir
    private static Path folder;

    @Autowired
    private MockMvc web;

    @Autowired
    private FileService service;

    @DynamicPropertySource
    static void useTemporaryFolder(DynamicPropertyRegistry registry) {
        registry.add("storage.folder", folder::toString);
    }

    @BeforeEach
    void clear() throws IOException {
        for (FileVersion file : service.newest()) {
            service.delete(file.getName());
        }
    }

    private ResultActions upload(String name, String text) throws Exception {
        return web.perform(multipart("/api/files")
                .file(new MockMultipartFile("file", name, "text/plain", text.getBytes())));
    }

    private static long filesOnDisk() throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).count();
        }
    }

    @Test
    void uploadsAndDownloads() throws Exception {

        upload("my notes (1).txt", "hello").andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.size").value(5));

        web.perform(get("/api/files/{name}", "my notes (1).txt"))
                .andExpect(status().isOk())
                .andExpect(content().string("hello"))
                .andExpect(header().string("Content-Type", "application/octet-stream"))
                .andExpect(header().string("Content-Disposition", containsString("attachment")));
    }

    @Test
    void keepsOldVersions() throws Exception {

        upload("a.txt", "one");
        upload("a.txt", "two").andExpect(jsonPath("$.version").value(2));
        upload("a.txt", "two").andExpect(jsonPath("$.version").value(2));

        web.perform(get("/api/files/a.txt")).andExpect(content().string("two"));
        web.perform(get("/api/files/a.txt?version=1")).andExpect(content().string("one"));
        web.perform(get("/api/files/a.txt?version=9")).andExpect(status().isNotFound());

        web.perform(post("/api/files/a.txt/versions/1/restore")).andExpect(jsonPath("$.version").value(3));
        web.perform(get("/api/files/a.txt")).andExpect(content().string("one"));
        web.perform(get("/api/files")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void deletesTheOldestVersionAndItsContent() throws Exception {

        for (int i = 1; i <= 5; i++) {
            upload("a.txt", "text " + i);
        }

        web.perform(get("/api/files/a.txt/versions")).andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].version").value(3));
        assertEquals(3, filesOnDisk());
    }

    @Test
    void equalContentIsStoredOnce() throws Exception {

        upload("a.txt", "same");
        upload("b.txt", "same");
        assertEquals(1, filesOnDisk());

        // The content is still needed by the second file.
        web.perform(delete("/api/files/a.txt")).andExpect(status().isNoContent());
        web.perform(get("/api/files/b.txt")).andExpect(content().string("same"));

        web.perform(delete("/api/files/b.txt"));
        assertEquals(0, filesOnDisk());
        web.perform(delete("/api/files/b.txt")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"../../evil.txt", "C:\\Users\\evil.txt", "/etc/evil.txt"})
    void onlyTheLastPartOfAPathIsUsed(String name) throws Exception {
        upload(name, "x").andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("evil.txt"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"..", ".hidden", "a\nb", "a<b>.txt", "folder/", "a:b"})
    void rejectsBadNames(String name) throws Exception {
        upload(name, "x").andExpect(status().isBadRequest());
        assertEquals(0, filesOnDisk());
    }

    @Test
    void supportsPartialDownloadsAndCaching() throws Exception {

        upload("a.txt", "0123456789");

        web.perform(get("/api/files/a.txt").header("Range", "bytes=2-4"))
                .andExpect(status().isPartialContent()).andExpect(content().string("234"));

        String tag = web.perform(get("/api/files/a.txt")).andReturn().getResponse().getHeader("ETag");
        web.perform(get("/api/files/a.txt").header("If-None-Match", tag)).andExpect(status().isNotModified());
    }

    @Test
    void simultaneousUploadsGetDifferentVersions() throws Exception {

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 50; i++) {
                byte[] text = ("text " + i).getBytes();
                executor.submit(() -> service.upload("a.txt", new ByteArrayInputStream(text)));
            }
        }

        assertEquals(50, service.versions("a.txt").getFirst().getVersion());
        assertEquals(3, filesOnDisk());
    }
}
