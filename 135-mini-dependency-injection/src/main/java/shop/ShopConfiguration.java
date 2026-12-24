// 135-ShopConfiguration.java
// Author: Furkan Yavuz Genç
// Description: Components that are created by methods.

package shop;

import inject.Component;
import inject.Provides;

import java.time.Clock;

@Component
public class ShopConfiguration {

    // Tests can use a clock that always shows the same time.
    @Provides
    Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Provides("currency")
    String currency() {
        return "EUR";
    }
}
