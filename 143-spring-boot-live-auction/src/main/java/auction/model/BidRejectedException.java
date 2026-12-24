// 143-BidRejectedException.java
// Author: Furkan Yavuz Genç
// Description: The bid breaks a rule of the auction.

package auction.model;

public class BidRejectedException extends RuntimeException {

    public BidRejectedException(String message) {
        super(message);
    }
}
