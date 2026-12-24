// 118-HandlerError.java
// Author: Furkan Yavuz Genç
// Description: Describes an exception that a subscriber has thrown.

package bus;

public record HandlerError(Object event, String handler, Throwable error) {
}
