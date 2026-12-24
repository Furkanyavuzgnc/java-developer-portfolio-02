// 138-Combined.java
// Author: Furkan Yavuz Genç
// Description: Two independent values. Each of them can be made simpler
// while the other one stays.

package property;

import java.util.function.BiFunction;
import java.util.stream.Stream;

final class Combined {

    private Combined() {
    }

    static <T, U, R> Shrinkable<R> of(Shrinkable<T> first, Shrinkable<U> second,
                                      BiFunction<? super T, ? super U, ? extends R> function) {
        return new Shrinkable<>(function.apply(first.value(), second.value()), () -> Stream.concat(
                first.simpler().get().map(next -> of(next, second, function)),
                second.simpler().get().map(next -> of(first, next, function))));
    }
}
