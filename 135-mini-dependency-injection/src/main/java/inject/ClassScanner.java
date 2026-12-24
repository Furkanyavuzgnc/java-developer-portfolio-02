// 135-ClassScanner.java
// Author: Furkan Yavuz Genç
// Description: Finds all classes with @Component in a package, in folders
// and in jar files.

package inject;

import java.io.IOException;
import java.net.JarURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

final class ClassScanner {

    private ClassScanner() {
    }

    static List<Class<?>> scan(String packageName) {

        String folder = packageName.replace('.', '/');
        List<String> names = new ArrayList<>();

        try {
            for (URL url : Collections.list(ClassScanner.class.getClassLoader().getResources(folder))) {
                if (url.getProtocol().equals("jar")) {
                    ((JarURLConnection) url.openConnection()).getJarFile().stream()
                            .map(entry -> entry.getName())
                            .filter(name -> name.startsWith(folder + "/"))
                            .forEach(names::add);
                } else {
                    addFiles(Path.of(url.toURI()), folder, names);
                }
            }
        } catch (IOException | URISyntaxException e) {
            throw new ContainerException("The package " + packageName + " cannot be read.", e);
        }

        // Sorted, so the program behaves the same on every computer.
        List<Class<?>> result = names.stream()
                .filter(name -> name.endsWith(".class"))
                .map(name -> name.substring(0, name.length() - 6).replace('/', '.'))
                .distinct().sorted()
                .<Class<?>>map(ClassScanner::load)
                .filter(type -> type.isAnnotationPresent(Component.class))
                .toList();

        if (result.isEmpty()) {
            throw new ContainerException("There are no components in the package " + packageName + ".");
        }

        return result;
    }

    private static void addFiles(Path root, String folder, List<String> names) throws IOException {
        URI base = root.toUri();
        try (Stream<Path> files = Files.walk(root)) {
            files.filter(Files::isRegularFile)
                    .forEach(file -> names.add(folder + "/" + base.relativize(file.toUri()).getPath()));
        }
    }

    // "false": do not run the static initializers of all classes.
    private static Class<?> load(String name) {
        try {
            return Class.forName(name, false, ClassScanner.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new ContainerException("The class cannot be loaded: " + name, e);
        }
    }
}
