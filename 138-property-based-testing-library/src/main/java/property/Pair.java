// 138-Pair.java
// Author: Furkan Yavuz Genç
// Description: Two values.

package property;

public record Pair<A, B>(A first, B second) {

    public static <A, B> Generator<Pair<A, B>> of(Generator<A> first, Generator<B> second) {
        return first.combine(second, Pair::new);
    }

    @Override
    public String toString() {
        return "(" + first + ", " + second + ")";
    }
}
