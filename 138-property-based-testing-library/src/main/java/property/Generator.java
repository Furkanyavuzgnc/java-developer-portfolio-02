// 138-Generator.java
// Author: Furkan Yavuz Genç
// Description: Creates random values. Small generators are combined to
// larger ones.

package property;

import java.util.Random;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/*
 * "size" grows from 1 to 100 during a test. The first values are small, because
 * most mistakes can already be found with them.
 */
@FunctionalInterface
public interface Generator<T> {

    Shrinkable<T> generate(Random random, int size);

    default <R> Generator<R> map(Function<? super T, ? extends R> function) {
        return (random, size) -> generate(random, size).map(function);
    }

    // The next generator can depend on the first value, for example a list and
    // then an index of this list.
    default <R> Generator<R> flatMap(Function<? super T, Generator<R>> function) {
        return (random, size) -> {
            Shrinkable<T> outer = generate(random, size);
            // The same seed for every attempt. Otherwise the inner value would
            // jump around while the outer one is made simpler.
            long seed = random.nextLong();
            return outer.flatMap(value -> function.apply(value).generate(new Random(seed), size));
        };
    }

    default Generator<T> filter(Predicate<? super T> condition) {
        return (random, size) -> {
            for (int i = 0; i < 1000; i++) {
                Shrinkable<T> candidate = generate(random, Math.min(100, size + i / 10));
                if (condition.test(candidate.value())) {
                    return candidate.filter(condition);
                }
            }
            throw new IllegalStateException("The condition of filter() is almost never true. "
                    + "Please build suitable values with map() instead.");
        };
    }

    default <U, R> Generator<R> combine(Generator<U> other, BiFunction<? super T, ? super U, ? extends R> function) {
        return (random, size) -> Combined.of(generate(random, size), other.generate(random, size), function);
    }
}
