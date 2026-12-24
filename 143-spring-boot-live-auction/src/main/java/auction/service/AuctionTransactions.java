// 143-AuctionTransactions.java
// Author: Furkan Yavuz Genç
// Description: The changes of the database. Every method is one transaction.

package auction.service;

import auction.model.Auction;
import auction.model.AuctionRepository;
import auction.model.Bid;
import auction.model.BidRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.NoSuchElementException;

/*
 * This is not a part of AuctionService: Spring starts transactions only for
 * calls from another object. A repeated attempt needs a new transaction with
 * freshly loaded data.
 */
@Component
class AuctionTransactions {

    private final AuctionRepository auctions;
    private final BidRepository bids;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    AuctionTransactions(AuctionRepository auctions, BidRepository bids, ApplicationEventPublisher events, Clock clock) {
        this.auctions = auctions;
        this.bids = bids;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    AuctionView create(Auction auction) {
        return publish(auctions.saveAndFlush(auction), clock.instant());
    }

    @Transactional
    AuctionView bid(long id, String bidder, long amount) {

        Instant now = clock.instant();
        Auction auction = auctions.findById(id)
                .orElseThrow(() -> new NoSuchElementException("There is no auction with the number " + id + "."));

        auction.bid(bidder, amount, now);
        bids.save(new Bid(id, bidder, amount, now));

        // The new version number is only known after the update.
        auctions.flush();
        return publish(auction, now);
    }

    @Transactional
    void close(long id) {
        Instant now = clock.instant();
        Auction auction = auctions.findById(id).orElseThrow();
        if (auction.close(now)) {
            auctions.flush();
            publish(auction, now);
        }
    }

    // The listener waits until the transaction is successful.
    private AuctionView publish(Auction auction, Instant now) {
        AuctionView view = AuctionView.of(auction, now);
        events.publishEvent(view);
        return view;
    }
}
