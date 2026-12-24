// 128-TestRunnerApp.java
// Author: Furkan Yavuz Genç
// Description: Finds and runs all tests of this project.

import minitest.ConsoleReport;
import minitest.TestFinder;
import minitest.TestResult;
import minitest.TestRunner;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.List;

public class TestRunnerApp {

    public static void main(String[] args) throws IOException, URISyntaxException {

        String filter = args.length > 0 ? args[0] : "";

        System.out.println("===== MINI TEST FRAMEWORK =====");

        // The folder from which this class was loaded: "out"
        Path folder = Path.of(TestRunnerApp.class.getProtectionDomain().getCodeSource().getLocation().toURI());

        List<Class<?>> classes = TestFinder.find(folder).stream()
                .filter(type -> !type.getName().contains("$"))
                // These tests fail on purpose and only run when they are named.
                .filter(type -> !type.getSimpleName().equals("FailingExamples") || filter.contains("Failing"))
                .toList();

        ConsoleReport report = new ConsoleReport();
        List<TestResult> results = new TestRunner(report::print).run(classes, filter);

        // Build tools recognize problems by the exit code.
        if (!report.printSummary(results)) {
            System.exit(1);
        }
    }
}
