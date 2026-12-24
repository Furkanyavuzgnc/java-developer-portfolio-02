// 133-LeakReport.java
// Author: Furkan Yavuz Genç
// Description: Information about a connection that was not returned in time.

package pool;

public record LeakReport(String threadName, long millis, Throwable origin) {

    // The first line outside of the pool is the place that forgot to close.
    public String place() {
        for (StackTraceElement line : origin.getStackTrace()) {
            if (!line.getClassName().startsWith("pool.")) {
                return line.getClassName() + "." + line.getMethodName() + ":" + line.getLineNumber();
            }
        }
        return "unknown";
    }
}
