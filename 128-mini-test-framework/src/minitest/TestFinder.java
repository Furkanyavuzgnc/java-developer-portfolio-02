// 128-TestFinder.java
// Author: Furkan Yavuz Genç
// Description: Finds all test classes in the folder with the compiled
// classes.

package minitest;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public final class TestFinder {

    private TestFinder() {
    }

    // The path of a class file is also the name of the class:
    // shop/CartTest.class -> shop.CartTest
    public static List<Class<?>> find(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(file -> file.toString().endsWith(".class"))
                    .map(file -> folder.relativize(file).toString().replaceAll("\\.class$", "")
                            .replace('/', '.').replace('\\', '.'))
                    .sorted()
                    .<Class<?>>map(TestFinder::load)
                    .filter(TestFinder::hasTests)
                    .toList();
        }
    }

    // "false": do not run static initializers of classes that contain no tests.
    private static Class<?> load(String name) {
        try {
            return Class.forName(name, false, TestFinder.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("The class cannot be loaded: " + name, e);
        }
    }

    private static boolean hasTests(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods()).anyMatch(TestFinder::isTest);
    }

    static boolean isTest(Method method) {
        return method.isAnnotationPresent(Test.class);
    }
}
