// 121-BloomFilterTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the promises of the filter and the hash function.

package bloom;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BloomFilterTest {

    private static BloomFilter<Long> filter(int expected, double errorRate) {
        return BloomFilter.create(Funnel.longs(), expected, errorRate);
    }

    // Known results of the reference implementation.
    @ParameterizedTest
    @CsvSource({
            "'', 0000000000000000, 0000000000000000",
            "hello, cbd8a7b341bd9b02, 5b1e906a48ae1d19",
            "The quick brown fox jumps over the lazy dog, e34bbc7bbc071b6c, 7a433ca9c49a9347"})
    void hashMatchesTheReference(String text, String first, String second) {
        Hash hash = Hash.of(text.getBytes(StandardCharsets.US_ASCII));
        assertEquals(first, String.format("%016x", hash.first()));
        assertEquals(second, String.format("%016x", hash.second()));
    }

    @Test
    void sizeMatchesTheKnownFormula() {
        // About 9.59 bits for each value and 7 hashes for an error rate of 1%.
        FilterSize size = FilterSize.of(1000, 0.01);
        assertEquals(9600, size.bits());
        assertEquals(7, size.hashes());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 1000, 50_000})
    void neverForgetsAValue(int count) {

        BloomFilter<Long> filter = filter(count, 0.05);

        // Even with ten times more values than expected.
        for (long i = 0; i < count * 10L; i++) {
            filter.add(i * i);
        }
        for (long i = 0; i < count * 10L; i++) {
            assertTrue(filter.mightContain(i * i));
        }
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.2, 0.05, 0.01, 0.001})
    void theErrorRateIsCorrect(double errorRate) {

        BloomFilter<Long> filter = filter(20_000, errorRate);

        for (long i = 0; i < 20_000; i++) {
            filter.add(i);
        }

        int wrong = 0;

        for (long i = 1_000_000; i < 1_200_000; i++) {
            if (filter.mightContain(i)) {
                wrong++;
            }
        }

        assertEquals(errorRate, wrong / 200_000.0, errorRate * 0.35);
        assertEquals(errorRate, filter.currentErrorRate(), errorRate * 0.2);
        assertEquals(20_000, filter.estimatedSize(), 400);
    }

    @Test
    void anEmptyFilterContainsNothing() {
        BloomFilter<Long> filter = filter(10, 0.01);
        assertFalse(filter.mightContain(1L));
        assertEquals(0, filter.estimatedSize());
        assertTrue(filter.add(1L));
        assertFalse(filter.add(1L));
    }

    @Test
    void mergedFiltersContainAllValues() {

        BloomFilter<Long> first = filter(100, 0.01);
        BloomFilter<Long> second = filter(100, 0.01);
        first.add(1L);
        second.add(2L);
        first.merge(second);

        assertTrue(first.mightContain(1L) && first.mightContain(2L));
        assertFalse(second.mightContain(1L));
        assertThrows(IllegalArgumentException.class, () -> first.merge(filter(1000, 0.01)));
    }

    @Test
    void canBeSavedAndLoaded() throws IOException {

        BloomFilter<Long> filter = filter(1000, 0.01);

        for (long i = 0; i < 1000; i++) {
            filter.add(i);
        }

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        filter.write(output);
        byte[] saved = output.toByteArray();
        BloomFilter<Long> loaded = BloomFilter.read(new ByteArrayInputStream(saved), Funnel.longs());

        for (long i = 0; i < 5000; i++) {
            assertEquals(filter.mightContain(i), loaded.mightContain(i));
        }

        byte[] incomplete = Arrays.copyOf(saved, saved.length - 1);
        assertThrows(IOException.class, () -> BloomFilter.read(new ByteArrayInputStream(incomplete), Funnel.longs()));
        assertThrows(IOException.class, () -> BloomFilter.read(new ByteArrayInputStream(new byte[50]), Funnel.longs()));
    }

    @Test
    void severalThreadsLoseNoBits() {

        BloomFilter<Long> filter = filter(80_000, 0.01);

        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            for (int thread = 0; thread < 8; thread++) {
                long start = thread * 10_000L;
                executor.submit(() -> {
                    for (long i = start; i < start + 10_000; i++) {
                        filter.add(i);
                    }
                });
            }
        }

        for (long i = 0; i < 80_000; i++) {
            assertTrue(filter.mightContain(i));
        }
    }

    @Test
    void rejectsImpossibleSizes() {
        assertThrows(IllegalArgumentException.class, () -> filter(0, 0.01));
        assertThrows(IllegalArgumentException.class, () -> filter(10, 0));
        assertThrows(IllegalArgumentException.class, () -> filter(10, 1));
        assertThrows(IllegalArgumentException.class, () -> filter(10, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> filter(Integer.MAX_VALUE, 0.0001));
    }
}
