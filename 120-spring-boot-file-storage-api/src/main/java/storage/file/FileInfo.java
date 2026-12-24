// 120-FileInfo.java
// Author: Furkan Yavuz Genç
// Description: The JSON that describes a version of a file.

package storage.file;

import java.time.Instant;

public record FileInfo(String name, int version, long size, String sha256, Instant uploadedAt) {

    static FileInfo of(FileVersion file) {
        return new FileInfo(file.getName(), file.getVersion(), file.getSize(), file.getHash(), file.getUploadedAt());
    }
}
