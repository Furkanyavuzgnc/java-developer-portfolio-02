// 084-Ticker.java
// Author: Furkan Yavuz Genç
// Description: A source of time in nanoseconds. It can be replaced in tests.

package cache;

@FunctionalInterface
public interface Ticker {

    long nanoTime();
}
