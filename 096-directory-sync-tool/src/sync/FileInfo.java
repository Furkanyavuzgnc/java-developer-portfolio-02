// 096-FileInfo.java
// Author: Furkan Yavuz Genç
// Description: The important properties of a file.

package sync;

import java.nio.file.attribute.FileTime;

public record FileInfo(long size, FileTime modified) {
}
