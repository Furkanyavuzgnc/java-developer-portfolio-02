// 094-PaymentGateway.java
// Author: Furkan Yavuz Genç
// Description: The connection to a payment provider. Only an interface, so
// tests can replace it.

package billing;

import java.math.BigDecimal;

public interface PaymentGateway {

    enum Result {
        PAID, DECLINED
    }

    // The provider executes a request with the same key only once. This is
    // important when the answer was lost and the request is sent again.
    Result charge(String subscriptionId, BigDecimal amount, String idempotencyKey) throws GatewayException;

    // The provider could not be reached. It is unknown whether money was moved.
    class GatewayException extends Exception {

        public GatewayException(String message) {
            super(message);
        }
    }
}
