// 120-FileVersion.java
// Author: Furkan Yavuz Genç
// Description: One uploaded version of a file.

package storage.file;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

// The unique constraint prevents two uploads at the same moment from getting
// the same version number.
@Entity
@Table(name = "file_version",
        uniqueConstraints = @UniqueConstraint(columnNames = {"name", "version"}),
        indexes = @Index(columnList = "hash"))
public class FileVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false, length = 64)
    private String hash;

    @Column(nullable = false)
    private long size;

    @Column(nullable = false)
    private Instant uploadedAt;

    protected FileVersion() {
    }

    public FileVersion(String name, int version, String hash, long size, Instant uploadedAt) {
        this.name = name;
        this.version = version;
        this.hash = hash;
        this.size = size;
        this.uploadedAt = uploadedAt;
    }

    public String getName() {
        return name;
    }

    public int getVersion() {
        return version;
    }

    public String getHash() {
        return hash;
    }

    public long getSize() {
        return size;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}
