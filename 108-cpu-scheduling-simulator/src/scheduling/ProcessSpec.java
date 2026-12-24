// 108-ProcessSpec.java
// Author: Furkan Yavuz Genç
// Description: A process as described by the user. All times are in
// milliseconds.

package scheduling;

public record ProcessSpec(String name, int arrival, int burst, int priority) {

    public ProcessSpec {
        if (name.isBlank() || name.length() > 8) {
            throw new IllegalArgumentException("The name must have 1 to 8 characters.");
        }
        if (arrival < 0 || arrival > 100_000 || burst < 1 || burst > 100_000) {
            throw new IllegalArgumentException("Arrival must be 0-100000 and burst 1-100000: " + name);
        }
    }
}
