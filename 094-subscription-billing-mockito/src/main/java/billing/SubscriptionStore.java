// 094-SubscriptionStore.java
// Author: Furkan Yavuz Genç
// Description: Loads and saves subscriptions.

package billing;

import java.time.LocalDate;
import java.util.List;

public interface SubscriptionStore {

    List<Subscription> findDue(LocalDate today);

    void save(Subscription subscription);
}
