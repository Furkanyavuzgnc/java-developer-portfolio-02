// 143-BidRepository.java
// Author: Furkan Yavuz Genç
// Description: Finds bids.

package auction.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findTop10ByAuctionIdOrderByAmountDesc(long auctionId);
}
