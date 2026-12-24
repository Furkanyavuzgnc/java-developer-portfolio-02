// 143-SampleData.java
// Author: Furkan Yavuz Genç
// Description: Creates some auctions at the start. The tests switch it off.

package auction;

import auction.service.AuctionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConditionalOnBooleanProperty("auction.sample-data")
class SampleData implements CommandLineRunner {

    private final AuctionService service;

    SampleData(AuctionService service) {
        this.service = service;
    }

    @Override
    public void run(String... args) {
        service.create("Old camera", 50, 5, Duration.ofMinutes(2));
        service.create("Wooden chess set", 30, 2, Duration.ofMinutes(5));
        service.create("Signed football", 100, 10, Duration.ofMinutes(10));
    }
}
