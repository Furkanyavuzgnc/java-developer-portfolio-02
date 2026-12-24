// 143-Bid.java
// Author: Furkan Yavuz Genç
// Description: An accepted bid. It is never changed.

package auction.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(indexes = @Index(columnList = "auctionId, amount"))
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private long auctionId;

    @Column(nullable = false, length = 30)
    private String bidder;

    private long amount;

    @Column(nullable = false)
    private Instant time;

    protected Bid() {
        // For JPA
    }

    public Bid(long auctionId, String bidder, long amount, Instant time) {
        this.auctionId = auctionId;
        this.bidder = bidder;
        this.amount = amount;
        this.time = time;
    }

    public String getBidder() {
        return bidder;
    }

    public long getAmount() {
        return amount;
    }

    public Instant getTime() {
        return time;
    }
}
