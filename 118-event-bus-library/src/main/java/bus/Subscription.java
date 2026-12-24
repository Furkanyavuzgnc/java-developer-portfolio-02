// 118-Subscription.java
// Author: Furkan Yavuz Genç
// Description: Allows to end a subscription that was made with a lambda.

package bus;

@FunctionalInterface
public interface Subscription {

    void cancel();
}
