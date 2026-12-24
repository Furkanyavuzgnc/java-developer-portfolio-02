// 145-StorageTest.java
// Author: Furkan Yavuz Genç
// Description: Compares the storage with a TreeMap and simulates power
// failures.

package storage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageTest {

    @TempDir
    Path folder;
    private Path file;

    @BeforeEach
    void setUp() {
        file = folder.resolve("test.db");
    }

    private static String randomText(Random random, int maxLength) {
        int length = 1 + random.nextInt(maxLength);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < length; i++) {
            text.append((char) ('a' + random.nextInt(26)));
        }
        return text.toString();
    }

    private static void assertSame(Map<String, String> expected, Storage storage) throws IOException {
        storage.check();
        assertEquals(expected.size(), storage.size());
        assertEquals(expected.entrySet().stream().map(e -> new Storage.Entry(e.getKey(), e.getValue())).toList(),
                storage.range("", null, Integer.MAX_VALUE));
    }

    // Long keys and values lead to few entries per page, short ones to many.
    @ParameterizedTest
    @ValueSource(ints = {5, 40, 255})
    void behavesLikeATreeMap(int keyLength) throws IOException {

        Random random = new Random(keyLength);
        TreeMap<String, String> committed = new TreeMap<>();
        TreeMap<String, String> expected = new TreeMap<>();
        Storage storage = Storage.open(file);

        for (int round = 0; round < 60; round++) {

            // Growing and shrinking phases
            int removals = round / 10 % 2 == 0 ? 20 : 75;

            for (int i = 0; i < 300; i++) {
                String key = randomText(random, keyLength);
                if (random.nextInt(100) < removals) {
                    String near = expected.ceilingKey(key);
                    String target = near == null ? key : near;
                    assertEquals(Optional.ofNullable(expected.remove(target)), storage.remove(target));
                } else {
                    String value = randomText(random, random.nextInt(10) == 0 ? BPlusTree.MAX_VALUE : keyLength);
                    assertEquals(Optional.ofNullable(expected.put(key, value)), storage.put(key, value));
                }
                assertEquals(Optional.ofNullable(expected.get(key)), storage.get(key));
            }

            assertSame(expected, storage);

            switch (random.nextInt(4)) {
                case 0 -> {
                    storage.commit();
                    committed = new TreeMap<>(expected);
                }
                case 1 -> {
                    storage.rollback();
                    expected = new TreeMap<>(committed);
                }
                case 2 -> {
                    storage.commit();
                    committed = new TreeMap<>(expected);
                    storage.close();
                    storage = Storage.open(file);
                }
                default -> {
                    // Closing without a commit
                    storage.close();
                    storage = Storage.open(file);
                    expected = new TreeMap<>(committed);
                }
            }

            assertSame(expected, storage);

            String from = randomText(random, 3);
            String to = from + "z";
            List<String> keys = storage.range(from, to, 10).stream().map(Storage.Entry::key).toList();
            assertEquals(expected.subMap(from, to).keySet().stream().limit(10).toList(), keys);
        }

        for (String key : new ArrayList<>(expected.keySet())) {
            storage.remove(key);
        }
        assertSame(new TreeMap<>(), storage);
        storage.close();
    }

    // The program is stopped after 0, 1, 2, 3 ... write operations. Afterwards,
    // the file must contain either the old or the new state.
    @Test
    void survivesPowerFailuresAtEveryMoment() throws IOException {

        Random random = new Random(1);
        TreeMap<String, String> before = new TreeMap<>();

        try (Storage storage = Storage.open(file)) {
            for (int i = 0; i < 8_000; i++) {
                String key = randomText(random, 20);
                before.put(key, "old");
                storage.put(key, "old");
            }
            storage.commit();
        }

        TreeMap<String, String> after = new TreeMap<>(before);
        List<String> some = before.keySet().stream().filter(_ -> random.nextInt(20) == 0).toList();
        some.forEach(key -> after.put(key, "a longer new value"));
        some.stream().limit(30).forEach(after::remove);

        Path original = folder.resolve("original.db");
        Files.copy(file, original);
        int oldStates = 0;
        int newStates = 0;

        for (int writes = 0; ; writes++) {

            Files.copy(original, file, StandardCopyOption.REPLACE_EXISTING);
            boolean failed = false;

            try (Storage storage = Storage.open(file)) {
                for (String key : some) {
                    if (after.containsKey(key)) {
                        storage.put(key, after.get(key));
                    } else {
                        storage.remove(key);
                    }
                }
                storage.failAfter(writes);
                storage.commit();
            } catch (IOException e) {
                assertEquals("Simulated power failure", e.getMessage());
                failed = true;
            }

            try (Storage storage = Storage.open(file)) {
                boolean isNew = storage.get(some.getLast()).orElseThrow().startsWith("a");
                assertSame(isNew ? after : before, storage);
                assertTrue(isNew || failed);
                if (isNew) {
                    newStates++;
                } else {
                    assertEquals(0, newStates, "First the old states, then only new ones");
                    oldStates++;
                }
            }

            if (!failed) {
                break;
            }
        }

        assertTrue(oldStates > 50 && newStates > 50, oldStates + " " + newStates);
    }

    @Test
    void aFailedCommitBlocksTheStorage() throws IOException {
        try (Storage storage = Storage.open(file)) {
            storage.put("a", "1");
            storage.failAfter(1);
            assertThrows(IOException.class, storage::commit);
            storage.failAfter(-1);
            assertThrows(IOException.class, storage::commit);
        }
    }

    @Test
    void pagesAreUsedAgain() throws IOException {
        try (Storage storage = Storage.open(file)) {
            int pages = 0;
            for (int round = 0; round < 5; round++) {
                for (int i = 0; i < 5_000; i++) {
                    storage.put("key" + i, "value " + round);
                }
                storage.commit();
                if (round == 0) {
                    pages = storage.statistics().pages();
                }
                for (int i = 0; i < 5_000; i++) {
                    storage.remove("key" + i);
                }
                storage.commit();
            }
            assertEquals(pages, storage.statistics().pages());
            assertEquals(0, storage.size());
        }
    }

    @Test
    void sortsByUtf8BytesAndAcceptsAllTexts() throws IOException {
        try (Storage storage = Storage.open(file)) {
            for (String key : List.of("ş", "z", "a", "ß", "\uD83D\uDE00", "\uFFFD", "ab")) {
                storage.put(key, key + key);
            }
            assertEquals(List.of("a", "ab", "z", "ß", "ş", "\uFFFD", "\uD83D\uDE00"),
                    storage.range("", null, 100).stream().map(Storage.Entry::key).toList());
            assertEquals(Optional.of("şş"), storage.get("ş"));
            storage.put("empty", "");
            assertEquals(Optional.of(""), storage.get("empty"));
        }
    }

    @Test
    void checksTheLimits() throws IOException {
        try (Storage storage = Storage.open(file)) {
            assertThrows(IllegalArgumentException.class, () -> storage.put("", "x"));
            assertThrows(IllegalArgumentException.class, () -> storage.put("x".repeat(256), "x"));
            assertThrows(IllegalArgumentException.class, () -> storage.put("x", "x".repeat(1_001)));
            storage.put("x".repeat(255), "y".repeat(1_000));
            assertEquals(1, storage.size());
            assertThrows(IOException.class, () -> Storage.open(file));
        }
    }

    @Test
    void findsDamagedPages() throws IOException {
        try (Storage storage = Storage.open(file)) {
            storage.put("a", "1");
            storage.commit();
        }
        try (RandomAccessFile raw = new RandomAccessFile(file.toFile(), "rw")) {
            raw.seek(Pager.PAGE_SIZE + 10);
            raw.write(99);
        }
        try (Storage storage = Storage.open(file)) {
            assertEquals("The page 1 is damaged.",
                    assertThrows(IOException.class, () -> storage.get("a")).getMessage());
        }
        Path text = Files.writeString(folder.resolve("text.txt"), "hello".repeat(2_000));
        assertThrows(IOException.class, () -> Storage.open(text));
        assertEquals("hello".repeat(2_000), Files.readString(text));
    }

    @Test
    void needsFewPagesForManyEntries() throws IOException {
        try (Storage storage = Storage.open(file)) {
            for (int i = 0; i < 100_000; i++) {
                storage.put("key" + i * 7919L % 100_000, "value");
            }
            storage.commit();
            assertEquals(3, storage.statistics().height());
        }
        try (Storage storage = Storage.open(file)) {
            long before = storage.statistics().diskReads();
            assertEquals(Optional.of("value"), storage.get("key777"));
            assertTrue(storage.statistics().diskReads() - before <= 3);
        }
    }
}
