// 138-Generators.java
// Author: Furkan Yavuz Genç
// Description: The basic generators.

package property;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

public final class Generators {

    private Generators() {
    }

    // All int numbers, but often small ones and the most dangerous ones.
    public static Generator<Integer> integers() {
        return integers(Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    // The simplest number is 0, or the one that is closest to 0.
    public static Generator<Integer> integers(int min, int max) {

        if (min > max) {
            throw new IllegalArgumentException("The minimum is larger than the maximum.");
        }

        int simplest = Math.clamp(0, min, max);

        return (random, size) -> shrinkableInt(switch (random.nextInt(10)) {
            case 0 -> min;
            case 1 -> max;
            // A small number for a small size
            case 2, 3, 4, 5, 6 -> {
                long from = Math.max(min, (long) simplest - size);
                long to = Math.min(max, (long) simplest + size);
                yield (int) random.nextLong(from, to + 1);
            }
            default -> (int) random.nextLong(min, (long) max + 1);
        }, simplest);
    }

    // First the simplest number, then half of the way, a quarter ... With this
    // order, even a number with nine digits needs only about 30 steps.
    private static Shrinkable<Integer> shrinkableInt(int value, int simplest) {
        return new Shrinkable<>(value, () -> LongStream.iterate((long) value - simplest, rest -> rest != 0, rest -> rest / 2)
                .mapToObj(rest -> shrinkableInt((int) (value - rest), simplest)));
    }

    // false is simpler than true.
    public static Generator<Boolean> booleans() {
        return integers(0, 1).map(number -> number == 1);
    }

    // The first values should be the simple ones.
    @SafeVarargs
    public static <T> Generator<T> of(T... values) {
        List<T> list = List.of(values);
        return (random, _) -> shrinkableInt(random.nextInt(list.size()), 0).map(list::get);
    }

    // One of several generators. The first one should be the simplest.
    @SafeVarargs
    public static <T> Generator<T> oneOf(Generator<? extends T>... generators) {
        List<Generator<? extends T>> list = List.of(generators);
        return (random, size) -> list.get(random.nextInt(list.size())).generate(random, size).map(value -> value);
    }

    // Letters, digits, spaces, special characters and letters of other languages
    public static Generator<Character> characters() {
        String symbols = "abcxyzABCXYZ0129 _-.,;:!?'\"\\/<>&%\n\täßçğıİşü€漢";
        return integers(0, symbols.length() - 1).map(symbols::charAt);
    }

    public static Generator<String> strings(int maxLength) {
        return lists(characters(), 0, maxLength)
                .map(list -> list.stream().map(String::valueOf).collect(Collectors.joining()));
    }

    public static <T> Generator<List<T>> lists(Generator<T> elements, int minLength, int maxLength) {

        if (minLength < 0 || minLength > maxLength) {
            throw new IllegalArgumentException("The lengths are not valid.");
        }

        return (random, size) -> {
            int limit = Math.max(minLength, (int) Math.min(maxLength, (long) size));
            int length = random.nextInt(minLength, limit + 1);
            List<Shrinkable<T>> parts = new ArrayList<>();
            for (int i = 0; i < length; i++) {
                parts.add(elements.generate(random, size));
            }
            return shrinkableList(List.copyOf(parts), minLength);
        };
    }

    // First try to remove large parts, then small ones, then make the elements
    // simpler, one by one and finally several equal ones together.
    private static <T> Shrinkable<List<T>> shrinkableList(List<Shrinkable<T>> parts, int minLength) {

        List<T> values = parts.stream().map(Shrinkable::value).toList();

        return new Shrinkable<>(values, () -> {

            Stream<List<Shrinkable<T>>> shorter = IntStream
                    .iterate(parts.size() - minLength, length -> length > 0, length -> length / 2).boxed()
                    .flatMap(length -> IntStream.iterate(0, from -> from + length <= parts.size(), from -> from + length)
                            .mapToObj(from -> without(parts, from, length)));

            Stream<List<Shrinkable<T>>> simplerElements = IntStream.range(0, parts.size()).boxed()
                    .flatMap(index -> parts.get(index).simpler().get().map(part -> replace(parts, index, part)));

            return Stream.of(shorter, simplerElements, equalElements(parts)).flatMap(stream -> stream)
                    .map(list -> shrinkableList(list, minLength));
        });
    }

    // If a mistake only happens with equal elements, as in [7, 7], changing one
    // of them never helps. Therefore change all equal elements together.
    private static <T> Stream<List<Shrinkable<T>>> equalElements(List<Shrinkable<T>> parts) {

        Map<T, List<Integer>> places = new LinkedHashMap<>();

        for (int i = 0; i < parts.size(); i++) {
            places.computeIfAbsent(parts.get(i).value(), _ -> new ArrayList<>()).add(i);
        }

        return places.values().stream().filter(group -> group.size() > 1)
                .flatMap(group -> parts.get(group.getFirst()).simpler().get().map(part -> {
                    List<Shrinkable<T>> result = new ArrayList<>(parts);
                    group.forEach(index -> result.set(index, part));
                    return result;
                }));
    }

    private static <E> List<E> without(List<E> list, int from, int length) {
        List<E> result = new ArrayList<>(list.subList(0, from));
        result.addAll(list.subList(from + length, list.size()));
        return result;
    }

    private static <E> List<E> replace(List<E> list, int index, E element) {
        List<E> result = new ArrayList<>(list);
        result.set(index, element);
        return result;
    }

    // Only for looking at the values of a generator
    public static <T> List<T> samples(Generator<T> generator, int count, long seed) {
        Random random = new Random(seed);
        return IntStream.range(0, count)
                .mapToObj(i -> generator.generate(random, 1 + i * 99 / Math.max(1, count - 1)).value()).toList();
    }
}
