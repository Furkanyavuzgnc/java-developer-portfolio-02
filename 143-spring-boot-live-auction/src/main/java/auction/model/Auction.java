// 143-Auction.java
// Author: Furkan Yavuz Genç
// Description: An auction with its rules.

package auction.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import java.time.Duration;
import java.time.Instant;

/*
 * Optimistic locking: Hibernate adds the version to every update,
 *
 *   update auction set ..., version = 8 where id = 1 and version = 7
 *
 * If somebody else was faster, no row has the version 7 any more, and the
 * transaction fails instead of overwriting the other bid.
 */
@Entity
public class Auction {

    public enum Status {
        OPEN, SOLD, NOT_SOLD
    }

    // A bid in the last seconds gives everybody time for an answer.
    public static final Duration EXTENSION = Duration.ofSeconds(15);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private long version;

    @Column(nullable = false, length = 100)
    private String title;

    private long startPrice;

    // The smallest step between two bids
    private long increment;

    // null: nobody has made a bid yet
    private Long highestBid;

    @Column(length = 30)
    private String highestBidder;

    private int bidCount;

    @Column(nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.OPEN;

    protected Auction() {
        // For JPA
    }

    public Auction(String title, long startPrice, long increment, Instant endsAt) {
        this.title = title;
        this.startPrice = startPrice;
        this.increment = increment;
        this.endsAt = endsAt;
    }

    public long minimumBid() {
        return highestBid == null ? startPrice : highestBid + increment;
    }

    public void bid(String bidder, long amount, Instant now) {

        // The end time decides, also if the scheduler has not run yet.
        if (status != Status.OPEN || !now.isBefore(endsAt)) {
            throw new BidRejectedException("The auction is over.");
        }
        if (bidder.equals(highestBidder)) {
            throw new BidRejectedException("You already have the highest bid.");
        }
        if (amount < minimumBid()) {
            throw new BidRejectedException("The bid must be at least " + minimumBid() + ".");
        }

        highestBid = amount;
        highestBidder = bidder;
        bidCount++;

        if (endsAt.isBefore(now.plus(EXTENSION))) {
            endsAt = now.plus(EXTENSION);
        }
    }

    // Returns false if the auction must stay open.
    public boolean close(Instant now) {
        if (status != Status.OPEN || now.isBefore(endsAt)) {
            return false;
        }
        status = highestBid == null ? Status.NOT_SOLD : Status.SOLD;
        return true;
    }

    public Long getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public String getTitle() {
        return title;
    }

    public Long getHighestBid() {
        return highestBid;
    }

    public String getHighestBidder() {
        return highestBidder;
    }

    public int getBidCount() {
        return bidCount;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Status getStatus() {
        return status;
    }
}
