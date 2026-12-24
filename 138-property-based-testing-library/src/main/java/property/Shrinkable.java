// 138-Shrinkable.java
// Author: Furkan Yavuz Genç
// Description: A random value that knows simpler versions of itself.

package property;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/*
 * The simpler versions know even simpler versions, so this is a tree:
 *
 *   100 -> 0, 50 -> 25 ..., 75, 88, 94, 97, 99
 *
 * The tree can be gigantic. Therefore every branch is only calculated when the
 * search for a small example really goes there.
 */
public record Shrinkable<T>(T value, Supplier<Stream<Shrinkable<T>>> simpler) {

    public static <T> Shrinkable<T> of(T value) {
        return new Shrinkable<>(value, Stream::empty);
    }

    // The complete tree is converted. This is why generators that were built
    // with map() can shrink without any additional code.
    public <R> Shrinkable<R> map(Function<? super T, ? extends R> function) {
        return new Shrinkable<>(function.apply(value), () -> simpler.get().map(next -> next.map(function)));
    }

    // Values that are not allowed are replaced by their own simpler versions.
    // From 3, only 0 and 2 can be reached directly, but 2 leads to 1. Without
    // this step, a generator of odd numbers would get stuck at 3.
    Shrinkable<T> filter(Predicate<? super T> condition) {
        return new Shrinkable<>(value, () -> simpler.get()
                .flatMap(next -> condition.test(next.value) ? Stream.of(next)
                        : next.simpler.get().filter(second -> condition.test(second.value)))
                .map(next -> next.filter(condition)));
    }

    // First make the outer value simpler, then the inner one.
    <R> Shrinkable<R> flatMap(Function<? super T, Shrinkable<R>> function) {
        Shrinkable<R> inner = function.apply(value);
        return new Shrinkable<>(inner.value, () -> Stream.concat(
                simpler.get().map(next -> next.flatMap(function)), inner.simpler.get()));
    }
}
