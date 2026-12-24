// 149-Closure.java
// Author: Furkan Yavuz Genç
// Description: A function together with the captured variables of its
// surroundings.

package lumi;

/*
 *   fn counter() {
 *       let count = 0;
 *       return fn() { count = count + 1; return count; };
 *   }
 *
 * When counter() ends, its part of the stack is removed, but the inner function
 * still needs "count". So the variable moves from the stack into an own object
 * at the last moment.
 */
record Closure(Code code, Captured[] captured) {

    static final class Captured {

        // The position on the stack, or -1 after the variable has moved
        int position;
        Object value;

        // The next captured variable that is still on the stack, further down
        Captured next;

        Captured(int position, Captured next) {
            this.position = position;
            this.next = next;
        }
    }
}
