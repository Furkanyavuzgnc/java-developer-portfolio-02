// 128-FrameworkTest.java
// Author: Furkan Yavuz Genç
// Description: The framework tests itself: it runs small test classes and
// checks the results.

package selftest;

import minitest.BeforeEach;
import minitest.Check;
import minitest.Test;
import minitest.TestResult;
import minitest.TestResult.Status;
import minitest.TestRunner;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

class FrameworkTest {

    private static final List<String> calls = new ArrayList<>();

    @BeforeEach
    void clear() {
        calls.clear();
    }

    private static List<TestResult> run(Class<?> type) {
        return new TestRunner(_ -> {
        }).run(List.of(type), "");
    }

    private static <T> List<T> all(List<TestResult> results, Function<TestResult, T> value) {
        return results.stream().map(value).toList();
    }

    @Test
    void callsMethodsInTheCorrectOrder() {
        run(SampleTests.order(calls));
        Check.equal(List.of("parent before", "child before", "test", "child after", "parent after"), calls);
    }

    @Test
    void cleansUpAfterAFailure() {
        List<TestResult> results = run(SampleTests.failingWithCleanup(calls));
        Check.equal(List.of("after"), calls);
        Check.equal("first", results.getFirst().error().getMessage());
        Check.equal("second", results.getFirst().error().getSuppressed()[0].getMessage());
    }

    @Test
    void distinguishesAllKindsOfResults() {
        List<TestResult> results = run(SampleTests.kinds());
        Check.equal(List.of(Status.PASSED, Status.FAILED, Status.ERROR, Status.SKIPPED, Status.ERROR),
                all(results, TestResult::status));
        Check.isTrue(results.getLast().error() instanceof TimeoutException, "The last test must be too slow.");
    }

    @Test
    void runsEveryCaseWithConvertedArguments() {
        List<TestResult> results = run(SampleTests.cases(calls));
        Check.equal(List.of("a 1 true SKIPPED", "b -2 false PASSED"), calls);
        Check.equal(List.of(Status.PASSED, Status.PASSED, Status.ERROR, Status.ERROR),
                all(results, TestResult::status));
    }

    @Test
    void messagesAreHelpful() {
        Check.equal("expected: \"a\", but was: \"b\"", message(() -> Check.equal("a", "b")));
        Check.equal("expected: [1, 2], but was: [1, 3]",
                message(() -> Check.equal(new int[]{1, 2}, new int[]{1, 3})));
        Check.equal("expected: 1 (Integer), but was: 1 (Long)", message(() -> Check.equal(1, 1L)));
        Check.equal("expected: null, but was: 5", message(() -> Check.equal(null, 5)));
    }

    @Test
    void comparesDecimalNumbersWithTolerance() {
        Check.close(0.3, 0.1 + 0.2, 1e-9);
        Check.fails(AssertionError.class, () -> Check.close(1, Double.NaN, 1));
    }

    private static String message(Check.Action action) {
        return Check.fails(AssertionError.class, action).getMessage();
    }
}
