// 148-CircuitOpenException.java
// Author: Furkan Yavuz Genç
// Description: The service was not called, because the circuit breaker is
// open.

package breaker;

public final class CircuitOpenException extends RuntimeException {

    CircuitOpenException() {
        // Without a stack trace, because it can happen thousands of times.
        super("The circuit breaker is open.", null, false, false);
    }
}
