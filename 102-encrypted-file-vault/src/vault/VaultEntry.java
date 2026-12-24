// 102-VaultEntry.java
// Author: Furkan Yavuz Genç
// Description: A file in the vault. The real name is only stored in
// encrypted form.

package vault;

import java.time.Instant;

public record VaultEntry(String name, long size, Instant addedAt, String storageId, byte[] fileKey) {
}
