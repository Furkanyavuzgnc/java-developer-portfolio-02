// 143-AuctionService.java
// Author: Furkan Yavuz Genç
// Description: Repeats bids after a conflict and closes finished auctions.

package auction.service;

import auction.model.Auction;
import auction.model.AuctionRepository;
import auction.model.Bid;
import auction.model.BidRejectedException;
import auction.model.BidRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class AuctionService {

    private static final Logger log = LoggerFactory.getLogger(AuctionService.class);
    private static final int MAX_ATTEMPTS = 20;

    private final AuctionTransactions transactions;
    private final AuctionRepository auctions;
    private final BidRepository bids;
    private final Clock clock;
    private final AtomicLong conflicts = new AtomicLong();

    AuctionService(AuctionTransactions transactions, AuctionRepository auctions, BidRepository bids, Clock clock) {
        this.transactions = transactions;
        this.auctions = auctions;
        this.bids = bids;
        this.clock = clock;
    }

    public List<AuctionView> findAll() {
        Instant now = clock.instant();
        return auctions.findAllByOrderById().stream().map(auction -> AuctionView.of(auction, now)).toList();
    }

    public List<Bid> findBids(long id) {
        if (!auctions.existsById(id)) {
            throw new NoSuchElementException("There is no auction with the number " + id + ".");
        }
        return bids.findTop10ByAuctionIdOrderByAmountDesc(id);
    }

    public AuctionView create(String title, long startPrice, long increment, Duration duration) {
        return transactions.create(new Auction(title.strip(), startPrice, increment, clock.instant().plus(duration)));
    }

    /*
     * After a conflict, the bid is checked again with the new price. Often it
     * is still high enough. If not, the user gets the normal message with the
     * new minimum, and never sees a technical error.
     */
    public AuctionView bid(long id, String bidder, long amount) {
        for (int attempt = 1; ; attempt++) {
            try {
                return transactions.bid(id, bidder.strip(), amount);
            } catch (OptimisticLockingFailureException e) {
                conflicts.incrementAndGet();
                if (attempt == MAX_ATTEMPTS) {
                    throw new BidRejectedException("Too many people are bidding at the moment. Please try again.");
                }
                waitRandomly(attempt);
            }
        }
    }

    // Without a random time, the same requests would meet again.
    private static void waitRandomly(int attempt) {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(1, 2 + 5L * attempt));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BidRejectedException("The server is stopping.");
        }
    }

    @Scheduled(fixedDelay = 500)
    void closeFinished() {
        for (long id : auctions.findFinished(clock.instant())) {
            try {
                transactions.close(id);
            } catch (OptimisticLockingFailureException e) {
                // A bid came at the last moment. The next round looks again.
                log.info("Auction {} is not closed yet, because it was changed.", id);
            }
        }
    }

    public long conflicts() {
        return conflicts.get();
    }
}
