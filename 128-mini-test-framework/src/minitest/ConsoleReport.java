// 128-ConsoleReport.java
// Author: Furkan Yavuz Genç
// Description: Prints the results. The interesting lines of long stack
// traces are selected.

package minitest;

import minitest.TestResult.Status;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class ConsoleReport {

    private String currentClass = "";

    public void print(TestResult result) {

        if (!result.className().equals(currentClass)) {
            currentClass = result.className();
            System.out.println("\n" + currentClass);
        }

        System.out.printf(Locale.ROOT, "  %-7s %s (%.1f ms)%n", result.status(), result.name(),
                result.micros() / 1000.0);

        if (result.reason() != null) {
            System.out.println("          " + result.reason());
        }
        if (result.error() != null) {
            printError(result);
        }
    }

    private static void printError(TestResult result) {

        Throwable error = result.error();
        System.out.println("          " + (error instanceof AssertionError ? error.getMessage() : error));

        // The first line that belongs to the test class
        Arrays.stream(error.getStackTrace())
                .filter(line -> line.getClassName().startsWith(result.className()))
                .findFirst()
                .ifPresent(line -> System.out.println("          at " + line.getFileName() + ":" + line.getLineNumber()));
    }

    // Returns true if there were no problems.
    public boolean printSummary(List<TestResult> results) {

        System.out.printf(Locale.ROOT, "%n%d tests: %d passed, %d failed, %d errors, %d skipped, %.0f ms%n",
                results.size(), count(results, Status.PASSED), count(results, Status.FAILED),
                count(results, Status.ERROR), count(results, Status.SKIPPED),
                results.stream().mapToLong(TestResult::micros).sum() / 1000.0);

        return count(results, Status.FAILED) + count(results, Status.ERROR) == 0;
    }

    private static long count(List<TestResult> results, Status status) {
        return results.stream().filter(result -> result.status() == status).count();
    }
}
