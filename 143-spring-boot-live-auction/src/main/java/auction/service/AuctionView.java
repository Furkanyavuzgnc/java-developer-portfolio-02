// 143-AuctionView.java
// Author: Furkan Yavuz Genç
// Description: An auction as the browser sees it.

package auction.service;

import auction.model.Auction;

import java.time.Duration;
import java.time.Instant;

/*
 * remainingMillis is sent instead of the end time, because the clock of the
 * browser can be wrong. With the version, the browser can ignore old messages
 * that arrive late.
 */
public record AuctionView(long id, long version, String title, Long highestBid, String highestBidder, long minimumBid,
                          int bidCount, Auction.Status status, long remainingMillis) {

    static AuctionView of(Auction auction, Instant now) {
        return new AuctionView(auction.getId(), auction.getVersion(), auction.getTitle(), auction.getHighestBid(),
                auction.getHighestBidder(), auction.minimumBid(), auction.getBidCount(), auction.getStatus(),
                Math.max(0, Duration.between(now, auction.getEndsAt()).toMillis()));
    }
}
