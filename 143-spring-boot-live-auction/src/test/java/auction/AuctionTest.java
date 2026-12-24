// 143-AuctionTest.java
// Author: Furkan Yavuz Genç
// Description: Tests the rules, many bids at the same time and the live
// updates.

package auction;

import auction.model.Auction;
import auction.model.AuctionRepository;
import auction.model.Bid;
import auction.model.BidRejectedException;
import auction.model.BidRepository;
import auction.service.AuctionService;
import auction.service.AuctionView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "auction.sample-data=false")
@Import(AuctionTest.TestClock.class)
@Timeout(60)
class AuctionTest {

    @TestConfiguration
    static class TestClock extends Clock {

        private volatile Instant now = Instant.parse("2030-01-01T12:00:00Z");

        @Bean
        @Primary
        Clock testClock() {
            return this;
        }

        void forward(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }

    @LocalServerPort
    private int port;
    @Autowired
    private AuctionService service;
    @Autowired
    private AuctionRepository auctions;
    @Autowired
    private BidRepository bids;
    @Autowired
    private TestClock clock;

    @BeforeEach
    void clean() {
        bids.deleteAll();
        auctions.deleteAll();
    }

    private AuctionView current(long id) {
        return service.findAll().stream().filter(auction -> auction.id() == id).findFirst().orElseThrow();
    }

    private void assertRejected(String message, long id, String bidder, long amount) {
        assertEquals(message, assertThrows(BidRejectedException.class,
                () -> service.bid(id, bidder, amount)).getMessage());
    }

    @Test
    void checksTheRules() {
        long id = service.create("Lamp", 100, 10, Duration.ofMinutes(1)).id();
        assertRejected("The bid must be at least 100.", id, "ann", 99);
        assertEquals(110, service.bid(id, "ann", 100).minimumBid());
        assertRejected("You already have the highest bid.", id, "ann", 500);
        assertRejected("The bid must be at least 110.", id, "bob", 109);
        AuctionView view = service.bid(id, "bob", 200);
        assertEquals("bob", view.highestBidder());
        assertEquals(2, view.bidCount());
        assertEquals(List.of(200L, 100L), service.findBids(id).stream().map(Bid::getAmount).toList());
    }

    @Test
    void lateBidsExtendTheAuction() {
        long id = service.create("Lamp", 1, 1, Duration.ofSeconds(60)).id();
        clock.forward(Duration.ofSeconds(40));
        assertEquals(20_000, service.bid(id, "ann", 1).remainingMillis());
        clock.forward(Duration.ofSeconds(19));
        assertEquals(15_000, service.bid(id, "bob", 2).remainingMillis());
        clock.forward(Duration.ofSeconds(15));
        assertRejected("The auction is over.", id, "ann", 3);
    }

    @Test
    void theSchedulerClosesAuctions() throws Exception {
        long sold = service.create("Sold", 1, 1, Duration.ofSeconds(20)).id();
        long notSold = service.create("Not sold", 1, 1, Duration.ofSeconds(20)).id();
        long open = service.create("Open", 1, 1, Duration.ofHours(1)).id();
        service.bid(sold, "ann", 5);
        clock.forward(Duration.ofSeconds(20));
        while (current(sold).status() == Auction.Status.OPEN || current(notSold).status() == Auction.Status.OPEN) {
            Thread.sleep(20);
        }
        assertEquals(Auction.Status.SOLD, current(sold).status());
        assertEquals(Auction.Status.NOT_SOLD, current(notSold).status());
        assertEquals(Auction.Status.OPEN, current(open).status());
    }

    // Without a version, two people could both be told that they are leading,
    // and a lower bid could overwrite a higher one.
    @Test
    void noBidIsLostWhenManyPeopleBid() throws Exception {

        long id = service.create("Lamp", 1, 1, Duration.ofHours(1)).id();
        long conflictsBefore = service.conflicts();
        AtomicInteger accepted = new AtomicInteger();
        List<Throwable> problems = new ArrayList<>();

        try (ExecutorService pool = Executors.newFixedThreadPool(16)) {
            for (int i = 0; i < 16; i++) {
                int person = i;
                pool.submit(() -> {
                    Random random = new Random(person);
                    for (int k = 0; k < 40; k++) {
                        try {
                            service.bid(id, "person-" + person, current(id).minimumBid() + random.nextInt(5));
                            accepted.incrementAndGet();
                        } catch (BidRejectedException e) {
                            // Normal: somebody else was faster.
                        } catch (Throwable e) {
                            synchronized (problems) {
                                problems.add(e);
                            }
                        }
                    }
                });
            }
        }

        assertEquals(List.of(), problems);
        assertTrue(service.conflicts() > conflictsBefore, "There should be conflicts.");

        List<Bid> all = bids.findAll().stream().sorted((a, b) -> Long.compare(a.getAmount(), b.getAmount())).toList();
        AuctionView result = current(id);
        assertEquals(accepted.get(), all.size());
        assertEquals(accepted.get(), result.bidCount());
        assertEquals(all.getLast().getAmount(), result.highestBid());
        assertEquals(all.getLast().getBidder(), result.highestBidder());
        for (int i = 1; i < all.size(); i++) {
            assertTrue(all.get(i).getAmount() > all.get(i - 1).getAmount());
        }
    }

    @Test
    void browsersGetTheStateAndAllChanges() throws Exception {

        long id = service.create("Lamp", 1, 1, Duration.ofHours(1)).id();

        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<InputStream> response = http.send(HttpRequest.newBuilder(
                    URI.create("http://localhost:" + port + "/api/auctions/live")).build(),
                    HttpResponse.BodyHandlers.ofInputStream());

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                assertTrue(nextData(reader).contains("\"bidCount\":0"));
                service.bid(id, "ann", 7);
                String event = nextData(reader);
                assertTrue(event.contains("\"highestBidder\":\"ann\"") && event.contains("\"highestBid\":7"), event);
                // A rejected bid changes nothing, so the next event is Bob's.
                assertRejected("The bid must be at least 8.", id, "bob", 7);
                service.bid(id, "bob", 8);
                assertTrue(nextData(reader).contains("\"highestBidder\":\"bob\""));
            }
        }
    }

    private static String nextData(BufferedReader reader) throws Exception {
        String line = reader.readLine();
        while (!line.startsWith("data:")) {
            line = reader.readLine();
        }
        return line;
    }

    @Test
    void answersErrorsWithTheRightStatus() throws Exception {
        long id = service.create("Lamp", 10, 1, Duration.ofHours(1)).id();
        assertPost(201, "", "", "{'title':'Vase','startPrice':5,'increment':1,'seconds':60}");
        assertPost(400, "", "seconds must be greater than or equal to 10, title must not be blank",
                "{'title':' ','startPrice':5,'increment':1,'seconds':1}");
        assertPost(409, "/" + id + "/bids", "The bid must be at least 10.", "{'bidder':'ann','amount':9}");
        assertPost(404, "/999999/bids", "There is no auction with the number 999999.", "{'bidder':'ann','amount':9}");
        assertPost(400, "/" + id + "/bids", "amount must not be null", "{'bidder':'ann'}");
        assertPost(400, "/" + id + "/bids", "Failed to read request", "nonsense");
    }

    private void assertPost(int status, String path, String detail, String json) throws Exception {
        try (HttpClient http = HttpClient.newHttpClient()) {
            HttpResponse<String> response = http.send(HttpRequest.newBuilder(
                    URI.create("http://localhost:" + port + "/api/auctions" + path))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.replace('\'', '"'))).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(status, response.statusCode(), response.body());
            assertTrue(response.body().contains(detail), response.body());
        }
    }
}
