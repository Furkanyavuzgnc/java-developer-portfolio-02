// 124-BookingException.java
// Author: Furkan Yavuz Genç
// Description: A business rule that prevents a booking. The transaction is
// rolled back.

package booking;

public class BookingException extends Exception {

    public BookingException(String message) {
        super(message);
    }
}
