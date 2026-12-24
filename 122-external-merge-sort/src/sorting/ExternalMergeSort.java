// 122-ExternalMergeSort.java
// Author: Furkan Yavuz Genç
// Description: Sorts files that are larger than the memory.

package sorting;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Stream;

/*
 * 1. Read as many lines as fit into the memory, sort them and write them to a
 *    temporary file. Such a sorted file is called a "run".
 * 2. Merge the runs. Only one line of every run has to be in the memory.
 *
 * With too many runs, several rounds are necessary, because an operating system
 * limits the number of open files.
 */
public final class ExternalMergeSort {

    private final SortOptions options;
    private final Comparator<Line> comparator;

    // The current line of a run. The number of the run decides between equal
    // lines and keeps their original order (stable sorting).
    private record Head(Line line, int run, BufferedReader reader) {
    }

    public ExternalMergeSort(SortOptions options) {
        this.options = options;
        this.comparator = options.comparator();
    }

    public SortReport sort(Path source, Path target) throws IOException {

        long start = System.nanoTime();

        // Next to the target, because the space of the system folder for
        // temporary files is often small.
        Path folder = target.toAbsolutePath().getParent();
        Path temporary = Files.createTempDirectory(folder, "sort-");

        try {
            long[] lines = new long[1];
            List<Path> runs = createRuns(source, temporary, lines);
            int runCount = runs.size();
            int rounds = 0;

            while (runs.size() > options.maxOpenFiles()) {
                runs = mergeRound(runs, temporary, ++rounds);
            }

            // The target gets its name at the very end. The source and the
            // target can therefore even be the same file.
            Path result = temporary.resolve("result");
            long written = merge(runs, result);
            Files.move(result, target, StandardCopyOption.REPLACE_EXISTING);

            return new SortReport(lines[0], written, runCount, rounds + 1, (System.nanoTime() - start) / 1_000_000);
        } finally {
            deleteFolder(temporary);
        }
    }

    private List<Path> createRuns(Path source, Path folder, long[] lines) throws IOException {

        List<Path> runs = new ArrayList<>();
        List<Line> buffer = new ArrayList<>();
        long used = 0;

        try (BufferedReader reader = Files.newBufferedReader(source)) {

            String text;

            while ((text = reader.readLine()) != null) {

                Line line = options.parse(text);
                lines[0]++;

                if (!buffer.isEmpty() && used + line.memory() > options.memoryBytes()) {
                    runs.add(writeRun(buffer, folder.resolve("run-" + runs.size())));
                    buffer.clear();
                    used = 0;
                }

                buffer.add(line);
                used += line.memory();
            }
        }

        if (!buffer.isEmpty()) {
            runs.add(writeRun(buffer, folder.resolve("run-" + runs.size())));
        }

        return runs;
    }

    private Path writeRun(List<Line> lines, Path file) throws IOException {

        lines.sort(comparator);

        try (LineWriter writer = new LineWriter(file)) {
            for (Line line : lines) {
                writer.write(line);
            }
        }

        return file;
    }

    // Neighbouring runs are merged, so the order of the runs stays the same.
    private List<Path> mergeRound(List<Path> runs, Path folder, int round) throws IOException {

        List<Path> merged = new ArrayList<>();

        for (int i = 0; i < runs.size(); i += options.maxOpenFiles()) {

            List<Path> group = runs.subList(i, Math.min(runs.size(), i + options.maxOpenFiles()));
            Path target = folder.resolve("round-" + round + "-" + merged.size());
            merge(group, target);
            merged.add(target);

            // Free the space on the disk as early as possible.
            for (Path run : group) {
                Files.delete(run);
            }
        }

        return merged;
    }

    // The queue always knows the smallest current line of all runs.
    private long merge(List<Path> runs, Path target) throws IOException {

        PriorityQueue<Head> heads = new PriorityQueue<>(
                Comparator.comparing(Head::line, comparator).thenComparingInt(Head::run));
        List<BufferedReader> readers = new ArrayList<>();

        try (LineWriter writer = new LineWriter(target)) {

            for (Path run : runs) {
                BufferedReader reader = Files.newBufferedReader(run);
                readers.add(reader);
                addNext(heads, readers.size() - 1, reader);
            }

            while (!heads.isEmpty()) {
                Head head = heads.remove();
                writer.write(head.line());
                addNext(heads, head.run(), head.reader());
            }

            return writer.count;
        } finally {
            for (BufferedReader reader : readers) {
                reader.close();
            }
        }
    }

    private void addNext(PriorityQueue<Head> heads, int run, BufferedReader reader) throws IOException {
        String text = reader.readLine();
        if (text != null) {
            heads.add(new Head(options.parse(text), run, reader));
        }
    }

    // Writes lines and leaves out repeated ones if this is wanted.
    private final class LineWriter implements AutoCloseable {

        private final BufferedWriter writer;
        private Line previous;
        private long count;

        private LineWriter(Path file) throws IOException {
            writer = Files.newBufferedWriter(file);
        }

        private void write(Line line) throws IOException {
            if (options.unique() && previous != null && comparator.compare(previous, line) == 0) {
                return;
            }
            writer.write(line.text());
            writer.write('\n');
            previous = line;
            count++;
        }

        @Override
        public void close() throws IOException {
            writer.close();
        }
    }

    private static void deleteFolder(Path folder) throws IOException {

        List<Path> files;

        try (Stream<Path> stream = Files.list(folder)) {
            files = stream.toList();
        }

        for (Path file : files) {
            Files.delete(file);
        }

        Files.delete(folder);
    }
}
