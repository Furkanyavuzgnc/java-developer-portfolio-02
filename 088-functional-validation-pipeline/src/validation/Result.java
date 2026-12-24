// 088-Result.java
// Author: Furkan Yavuz Genç
// Description: Either a valid value or a list of errors. It replaces
// exceptions for problems that are expected.

package validation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

public sealed interface Result<T> {

    record Valid<T>(T value) implements Result<T> {
    }

    record Invalid<T>(List<ValidationError> errors) implements Result<T> {

        public Invalid {
            errors = List.copyOf(errors);

            if (errors.isEmpty()) {
                throw new IllegalArgumentException("An invalid result needs at least one error.");
            }
        }
    }

    static <T> Result<T> valid(T value) {
        return new Valid<>(value);
    }

    static <T> Result<T> invalid(String field, String message) {
        return new Invalid<>(List.of(new ValidationError(field, message)));
    }

    // Change the value. Errors pass through unchanged.
    default <R> Result<R> map(Function<? super T, ? extends R> function) {
        return switch (this) {
            case Valid<T>(T value) -> valid(function.apply(value));
            case Invalid<T>(List<ValidationError> errors) -> new Invalid<>(errors);
        };
    }

    // Continue with a step that can fail too. This stops at the first error.
    default <R> Result<R> flatMap(Function<? super T, Result<R>> next) {
        return switch (this) {
            case Valid<T>(T value) -> next.apply(value);
            case Invalid<T>(List<ValidationError> errors) -> new Invalid<>(errors);
        };
    }

    // Join two independent results. This collects the errors of both sides.
    default <U, R> Result<R> combine(Result<U> other, BiFunction<? super T, ? super U, ? extends R> function) {

        if (this instanceof Valid<T>(T first) && other instanceof Valid<U>(U second)) {
            return valid(function.apply(first, second));
        }

        List<ValidationError> all = new ArrayList<>(errors());
        all.addAll(other.errors());
        return new Invalid<>(all);
    }

    default List<ValidationError> errors() {
        return this instanceof Invalid<T>(List<ValidationError> errors) ? errors : List.of();
    }
}
