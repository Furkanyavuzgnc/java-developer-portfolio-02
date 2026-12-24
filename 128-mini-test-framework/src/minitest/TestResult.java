// 128-TestResult.java
// Author: Furkan Yavuz Genç
// Description: The result of a single test.

package minitest;

public record TestResult(String className, String name, Status status, long micros, Throwable error, String reason) {

    public enum Status {
        PASSED,

        // A check was not fulfilled.
        FAILED,

        // Something else went wrong, for example a NullPointerException.
        ERROR,

        SKIPPED
    }
}
