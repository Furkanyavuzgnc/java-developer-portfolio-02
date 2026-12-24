// 120-FileController.java
// Author: Furkan Yavuz Genç
// Description: The HTTP interface.

package storage.file;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import storage.content.ContentStore;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService service;
    private final ContentStore contents;

    public FileController(FileService service, ContentStore contents) {
        this.service = service;
        this.contents = contents;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FileInfo upload(@RequestParam MultipartFile file) throws IOException {

        // Some browsers send the complete path of the user's computer.
        String name = file.getOriginalFilename();
        name = name == null ? null : name.substring(Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\')) + 1);

        try (InputStream input = file.getInputStream()) {
            return FileInfo.of(service.upload(name, input));
        }
    }

    @GetMapping
    public List<FileInfo> list() {
        return service.newest().stream().map(FileInfo::of).toList();
    }

    @GetMapping("/{name}/versions")
    public List<FileInfo> versions(@PathVariable String name) {
        return service.versions(name).stream().map(FileInfo::of).toList();
    }

    @GetMapping("/{name}")
    public ResponseEntity<Resource> download(@PathVariable String name,
                                             @RequestParam(required = false) Integer version) {
        return send(version == null ? service.versions(name).getFirst() : service.version(name, version));
    }

    // The type is always "unknown data" and the browser must save the file.
    // An uploaded HTML page could otherwise run its scripts on our address.
    // Spring answers Range requests for a Resource automatically.
    private ResponseEntity<Resource> send(FileVersion file) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.getName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.noCache())
                .eTag(file.getHash())
                .body(new FileSystemResource(contents.path(file.getHash())));
    }

    @PostMapping("/{name}/versions/{version}/restore")
    public FileInfo restore(@PathVariable String name, @PathVariable int version) {
        return FileInfo.of(service.restore(name, version));
    }

    @DeleteMapping("/{name}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String name) throws IOException {
        service.delete(name);
    }

    @ExceptionHandler(FileException.class)
    public ProblemDetail handle(FileException error) {
        return ProblemDetail.forStatusAndDetail(error.status(), error.getMessage());
    }
}
