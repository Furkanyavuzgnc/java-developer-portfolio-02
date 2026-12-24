// 143-AuctionRepository.java
// Author: Furkan Yavuz Genç
// Description: Finds auctions.

package auction.model;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    @Query("select a.id from Auction a where a.status = OPEN and a.endsAt <= :now")
    List<Long> findFinished(Instant now);

    List<Auction> findAllByOrderById();
}
