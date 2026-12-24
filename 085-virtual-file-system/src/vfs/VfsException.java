// 085-VfsException.java
// Author: Furkan Yavuz Genç
// Description: Reports a problem such as a missing file. The message is
// shown to the user.

package vfs;

public class VfsException extends RuntimeException {

    public VfsException(String message) {
        super(message);
    }
}
