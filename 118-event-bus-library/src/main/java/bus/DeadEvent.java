// 118-DeadEvent.java
// Author: Furkan Yavuz Genç
// Description: Is published instead of an event that nobody has received.
// This helps to find mistakes.

package bus;

public record DeadEvent(Object event) {
}
