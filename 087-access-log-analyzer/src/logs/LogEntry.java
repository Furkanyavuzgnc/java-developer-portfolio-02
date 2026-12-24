// 087-LogEntry.java
// Author: Furkan Yavuz Genç
// Description: The important values of one line in an access log.

package logs;

import java.time.OffsetDateTime;

public record LogEntry(String address, OffsetDateTime time, String method, String path,
                       int status, long bytes, String userAgent) {

    public boolean isError() {
        return status >= 400;
    }
}
