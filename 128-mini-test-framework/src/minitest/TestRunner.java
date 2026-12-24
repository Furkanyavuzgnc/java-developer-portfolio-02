// 128-TestRunner.java
// Author: Furkan Yavuz Genç
// Description: Runs tests. Every test gets a new object, so tests cannot
// influence each other.

package minitest;

import minitest.TestResult.Status;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

public final class TestRunner {

    private final Consumer<TestResult> listener;

    // The listener gets every result immediately.
    public TestRunner(Consumer<TestResult> listener) {
        this.listener = listener;
    }

    public List<TestResult> run(List<Class<?>> classes, String filter) {

        List<TestResult> results = new ArrayList<>();

        for (Class<?> type : classes) {

            // Java does not guarantee any order of the methods, so sort them.
            List<Method> tests = Arrays.stream(type.getDeclaredMethods())
                    .filter(TestFinder::isTest)
                    .filter(method -> (type.getName() + "." + method.getName()).contains(filter))
                    .sorted(Comparator.comparing(Method::getName))
                    .toList();

            for (Method test : tests) {
                for (TestResult result : runTest(type, test)) {
                    results.add(result);
                    listener.accept(result);
                }
            }
        }

        return results;
    }

    private static List<TestResult> runTest(Class<?> type, Method method) {

        Test settings = method.getAnnotation(Test.class);
        String name = settings.value().isEmpty() ? method.getName() : settings.value();
        Disabled disabled = method.getAnnotation(Disabled.class);

        if (disabled != null) {
            return List.of(new TestResult(type.getName(), name, Status.SKIPPED, 0, null, disabled.value()));
        }

        Cases cases = method.getAnnotation(Cases.class);

        if (cases == null) {
            return List.of(runCase(type, method, name, null));
        }

        List<TestResult> results = new ArrayList<>();
        for (String arguments : cases.value()) {
            results.add(runCase(type, method, name + " [" + arguments + "]", arguments));
        }
        return results;
    }

    private static TestResult runCase(Class<?> type, Method method, String name, String arguments) {

        Test settings = method.getAnnotation(Test.class);
        long start = System.nanoTime();
        Throwable error = null;

        try {
            Object[] values = arguments == null ? new Object[0]
                    : ArgumentConverter.convert(arguments, method.getParameterTypes());

            if (settings.timeoutMillis() > 0) {
                runWithTimeout(settings.timeoutMillis(), () -> runLifeCycle(type, method, values));
            } else {
                runLifeCycle(type, method, values);
            }
        } catch (Throwable e) {
            error = e;
        }

        long micros = (System.nanoTime() - start) / 1000;
        error = checkExpected(settings.expected(), error);
        Status status = error == null ? Status.PASSED
                : error instanceof AssertionError ? Status.FAILED : Status.ERROR;

        return new TestResult(type.getName(), name, status, micros, error, null);
    }

    private static Throwable checkExpected(Class<? extends Throwable> expected, Throwable error) {

        if (expected == Test.None.class) {
            return error;
        }
        if (error == null) {
            return new AssertionError("expected: " + expected.getSimpleName() + ", but nothing was thrown");
        }

        return expected.isInstance(error) ? null : error;
    }

    // before -> test -> after. The cleaning up always happens.
    private static void runLifeCycle(Class<?> type, Method test, Object[] arguments) throws Throwable {

        Constructor<?> constructor = type.getDeclaredConstructor();
        constructor.setAccessible(true);
        Object instance = create(constructor);
        Throwable error = null;

        try {
            for (Method method : methodsWith(type, BeforeEach.class, true)) {
                call(method, instance);
            }
            call(test, instance, arguments);
        } catch (Throwable e) {
            error = e;
        }

        for (Method method : methodsWith(type, AfterEach.class, false)) {
            try {
                call(method, instance);
            } catch (Throwable e) {
                // The first problem is the most important one.
                if (error == null) {
                    error = e;
                } else {
                    error.addSuppressed(e);
                }
            }
        }

        if (error != null) {
            throw error;
        }
    }

    // Preparation starts with the parent class, cleaning up with the child.
    private static List<Method> methodsWith(Class<?> type, Class<? extends Annotation> annotation,
                                            boolean parentFirst) {

        Deque<Class<?>> classes = new ArrayDeque<>();

        for (Class<?> current = type; current != Object.class; current = current.getSuperclass()) {
            if (parentFirst) {
                classes.addFirst(current);
            } else {
                classes.addLast(current);
            }
        }

        return classes.stream()
                .flatMap(current -> Arrays.stream(current.getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(annotation))
                        .sorted(Comparator.comparing(Method::getName)))
                .toList();
    }

    private static Object create(Constructor<?> constructor) throws Throwable {
        try {
            return constructor.newInstance();
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    // Reflection wraps every exception. Only the original one is interesting.
    private static void call(Method method, Object instance, Object... arguments) throws Throwable {
        method.setAccessible(true);
        try {
            method.invoke(instance, arguments);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    // The test runs in its own thread. If it takes too long, it is interrupted
    // and ignored. A daemon thread cannot prevent the program from ending.
    private static void runWithTimeout(long millis, Check.Action action) throws Throwable {

        Throwable[] error = new Throwable[1];
        Thread thread = Thread.ofPlatform().daemon().start(() -> {
            try {
                action.run();
            } catch (Throwable e) {
                error[0] = e;
            }
        });

        if (!thread.join(Duration.ofMillis(millis))) {
            TimeoutException timeout = new TimeoutException("The test took longer than " + millis + " ms.");
            // Show where the test was busy.
            timeout.setStackTrace(thread.getStackTrace());
            thread.interrupt();
            throw timeout;
        }
        if (error[0] != null) {
            throw error[0];
        }
    }
}
