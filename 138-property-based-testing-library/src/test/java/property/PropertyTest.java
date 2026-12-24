// 138-PropertyTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the library, partly with its own properties.

package property;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(30)
class PropertyTest {

    // All tests of shrinking are repeated with different seeds.
    private static <T> Result.Failed<T> failure(Property<T> property, long seed) {
        Result<T> result = property.runs(1000).seed(seed).run();
        return assertInstanceOf(Result.Failed.class, result);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
    void findsTheSmallestExample(long seed) {

        assertEquals(1000, failure(Property.forAll(Generators.integers(), n -> n < 1000), seed).smallest());
        assertEquals(-77, failure(Property.forAll(Generators.integers(), n -> n > -77), seed).smallest());
        assertEquals(50, failure(Property.forAll(Generators.integers(50, 90), n -> n > 90), seed).smallest());
        assertEquals("", failure(Property.forAll(Generators.strings(30), _ -> false), seed).smallest());
        assertEquals("aaaaa", failure(Property.forAll(Generators.strings(30), s -> s.length() < 5), seed).smallest());

        Generator<List<Integer>> lists = Generators.lists(Generators.integers(), 0, 40);
        assertEquals(List.of(10), failure(Property.forAll(lists,
                list -> list.stream().noneMatch(n -> n >= 10)), seed).smallest());
        assertEquals(List.of(0, 0), failure(Property.forAll(lists,
                list -> new HashSet<>(list).size() == list.size()), seed).smallest());
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
    void combinedGeneratorsAlsoShrink(long seed) {

        // map: only even numbers
        Generator<Integer> even = Generators.integers(0, 10_000).map(n -> n * 2);
        assertEquals(32, failure(Property.forAll(even, n -> n <= 30), seed).smallest());

        // filter: the condition stays true
        Generator<Integer> odd = Generators.integers(0, 10_000).filter(n -> n % 2 == 1);
        assertEquals(1, failure(Property.forAll(odd, _ -> false), seed).smallest());

        // flatMap: a list together with a valid index
        Generator<Pair<List<Boolean>, Integer>> withIndex = Generators.lists(Generators.booleans(), 1, 30)
                .flatMap(list -> Generators.integers(0, list.size() - 1).map(index -> new Pair<>(list, index)));
        Result.Failed<Pair<List<Boolean>, Integer>> failed = failure(Property.check(withIndex,
                pair -> assertTrue(!pair.first().get(pair.second()))), seed);
        assertEquals(true, failed.smallest().first().get(failed.smallest().second()));
        assertTrue(failed.smallest().first().size() <= failed.original().first().size());

        assertEquals(new Pair<>(0, 5), failure(Property.forAll(Pair.of(Generators.integers(0, 99),
                Generators.integers(0, 99)), pair -> pair.second() < 5), seed).smallest());
    }

    @Test
    void generatedValuesAreAlwaysAllowed() {
        Generator<Pair<Integer, Integer>> ranges = Pair.of(Generators.integers(), Generators.integers())
                .filter(pair -> pair.first() <= pair.second());
        Property.forAll(ranges, range -> Generators
                .samples(Generators.integers(range.first(), range.second()), 50, 1).stream()
                .allMatch(n -> n >= range.first() && n <= range.second())).verify();
        Property.forAll(Generators.lists(Generators.booleans(), 3, 7),
                list -> list.size() >= 3 && list.size() <= 7).verify();
    }

    @Test
    void dangerousNumbersAppearOften() {
        Set<Integer> values = new HashSet<>(Generators.samples(Generators.integers(), 200, 1));
        assertTrue(values.containsAll(List.of(Integer.MIN_VALUE, Integer.MAX_VALUE, 0)));
        assertEquals(Set.of("x", "y", "z"), new HashSet<>(Generators.samples(Generators.of("x", "y", "z"), 50, 1)));
    }

    @Test
    void theSameSeedGivesTheSameResult() {
        Property<String> property = Property.forAll(Generators.strings(50), text -> !text.contains("x"));
        Result.Failed<String> first = failure(property, 42);
        Result.Failed<String> second = failure(property, 42);
        assertEquals(first.original(), second.original());
        assertEquals(first.run(), second.run());
        assertEquals("x", first.smallest());
    }

    @Test
    void theKindOfErrorStaysTheSame() {
        // 100 and more: one mistake, exactly 0: another one
        Property<Integer> property = Property.check(Generators.integers(1, 100_000).map(n -> n - 1), n -> {
            if (n >= 100) {
                throw new IllegalStateException("too large");
            }
            if (n == 0) {
                throw new ArithmeticException("zero");
            }
        });
        for (long seed = 0; seed < 20; seed++) {
            Result.Failed<Integer> failed = failure(property, seed);
            assertEquals(failed.error() instanceof ArithmeticException ? 0 : 100, failed.smallest());
        }
    }

    @Test
    void verifyExplainsTheProblem() {
        Property.forAll(Generators.integers(), _ -> true).verify();
        AssertionError error = assertThrows(AssertionError.class,
                () -> Property.forAll(Generators.integers(0, 9), n -> n < 3).seed(5).verify());
        assertTrue(error.getMessage().startsWith("The property is wrong for: 3\n"), error.getMessage());
        assertTrue(error.getMessage().contains("repeat with seed 5"));
    }

    @Test
    void impossibleConditionsAreReported() {
        Generator<Integer> impossible = Generators.integers(0, 10).filter(n -> n > 10);
        assertThrows(IllegalStateException.class, () -> Property.forAll(impossible, _ -> true).run());
        assertThrows(IllegalArgumentException.class, () -> Generators.integers(5, 4));
    }

    static int depth(int n) {
        return n == 0 ? 0 : 1 + depth(n + 1);
    }

    @Test
    void endlessRecursionIsAFailure() {
        Result.Failed<Integer> failed = failure(Property.forAll(Generators.integers(0, 100), n -> depth(n) >= 0), 1);
        assertInstanceOf(StackOverflowError.class, failed.error());
        assertEquals(1, failed.smallest());
    }
}
