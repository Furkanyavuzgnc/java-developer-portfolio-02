// 142-DeadLetter.java
// Author: Furkan Yavuz Genç
// Description: A message that nobody can receive any more.

package actor;

public record DeadLetter(Object message, String path) {
}
