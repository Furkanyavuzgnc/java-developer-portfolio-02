// 072-Subscription.java
// Author: Furkan Yavuz Genç
// Description: Returned after subscribing. Calling cancel ends the
// subscription.

package market;

@FunctionalInterface
public interface Subscription {

    void cancel();
}
