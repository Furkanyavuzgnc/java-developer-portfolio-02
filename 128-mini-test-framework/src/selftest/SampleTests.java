// 128-SampleTests.java
// Author: Furkan Yavuz Genç
// Description: Test classes for the self test.

package selftest;

import minitest.AfterEach;
import minitest.BeforeEach;
import minitest.Cases;
import minitest.Check;
import minitest.Disabled;
import minitest.Test;
import minitest.TestResult.Status;

import java.util.List;

// The nested classes contain failing tests on purpose. TestRunnerApp skips
// them, because their names contain a '$'.
final class SampleTests {

    private static List<String> calls;

    private SampleTests() {
    }

    static Class<?> order(List<String> target) {
        calls = target;
        return Child.class;
    }

    static Class<?> failingWithCleanup(List<String> target) {
        calls = target;
        return Failing.class;
    }

    static Class<?> cases(List<String> target) {
        calls = target;
        return WithCases.class;
    }

    static Class<?> kinds() {
        return Kinds.class;
    }

    static class Parent {
        @BeforeEach
        void prepare() {
            calls.add("parent before");
        }

        @AfterEach
        void cleanUp() {
            calls.add("parent after");
        }
    }

    static class Child extends Parent {
        @BeforeEach
        void prepareChild() {
            calls.add("child before");
        }

        @Test
        void test() {
            calls.add("test");
        }

        @AfterEach
        void cleanUpChild() {
            calls.add("child after");
        }
    }

    static class Failing {
        @Test
        void test() {
            throw new IllegalStateException("first");
        }

        @AfterEach
        void cleanUp() {
            calls.add("after");
            throw new IllegalStateException("second");
        }
    }

    static class Kinds {
        @Test
        void a() {
        }

        @Test
        void b() {
            Check.fail("no");
        }

        @Test
        void c() {
            throw new IllegalStateException();
        }

        @Test
        @Disabled("reason")
        void d() {
        }

        @Test(timeoutMillis = 30)
        void e() throws InterruptedException {
            Thread.sleep(5000);
        }
    }

    static class WithCases {
        @Test
        @Cases({"a, 1, true, SKIPPED", "b, -2, false, PASSED", "c, x, true, PASSED", "too, few"})
        void test(String text, int number, boolean flag, Status status) {
            calls.add(text + " " + number + " " + flag + " " + status);
        }
    }
}
