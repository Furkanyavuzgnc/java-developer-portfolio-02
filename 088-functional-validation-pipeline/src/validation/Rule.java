// 088-Rule.java
// Author: Furkan Yavuz Genç
// Description: A rule checks a value and returns errors. Small rules can be
// combined to larger ones.

package validation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

@FunctionalInterface
public interface Rule<T> {

    List<ValidationError> check(T value);

    static <T> Rule<T> of(Predicate<? super T> condition, String message) {
        return value -> condition.test(value) ? List.of() : List.of(new ValidationError("", message));
    }

    // Check both rules and collect all errors.
    default Rule<T> and(Rule<? super T> other) {
        return value -> {
            List<ValidationError> errors = new ArrayList<>(check(value));
            errors.addAll(other.check(value));
            return errors;
        };
    }

    // Check the second rule only if the first one is fulfilled. This avoids
    // useless messages such as "too short" for a missing value.
    default Rule<T> andThen(Rule<? super T> other) {
        return value -> {
            List<ValidationError> errors = check(value);
            return errors.isEmpty() ? other.check(value) : errors;
        };
    }

    // Use this rule only for some values.
    default Rule<T> when(Predicate<? super T> condition) {
        return value -> condition.test(value) ? check(value) : List.of();
    }

    // Apply a rule for a part of an object, for example the age of a person.
    static <T, F> Rule<T> field(String name, Function<? super T, ? extends F> getter, Rule<? super F> rule) {
        return value -> rule.check(getter.apply(value)).stream().map(error -> error.inside(name)).toList();
    }

    // Apply a rule for every element of a list.
    static <T, E> Rule<T> each(String name, Function<? super T, List<E>> getter, Rule<? super E> rule) {
        return value -> {
            List<ValidationError> errors = new ArrayList<>();
            List<E> elements = getter.apply(value);

            for (int i = 0; i < elements.size(); i++) {
                String path = name + "[" + i + "]";
                rule.check(elements.get(i)).forEach(error -> errors.add(error.inside(path)));
            }

            return errors;
        };
    }

    @SafeVarargs
    static <T> Rule<T> all(Rule<? super T>... rules) {
        return value -> {
            List<ValidationError> errors = new ArrayList<>();
            for (Rule<? super T> rule : rules) {
                errors.addAll(rule.check(value));
            }
            return errors;
        };
    }

    default Result<T> validate(T value) {
        List<ValidationError> errors = check(value);
        return errors.isEmpty() ? Result.valid(value) : new Result.Invalid<>(errors);
    }
}
