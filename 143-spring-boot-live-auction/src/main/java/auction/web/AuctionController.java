// 143-AuctionController.java
// Author: Furkan Yavuz Genç
// Description: The addresses of the API.

package auction.web;

import auction.service.AuctionService;
import auction.service.AuctionView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/auctions")
class AuctionController {

    private static final long MAX_AMOUNT = 1_000_000_000;

    record NewAuction(@NotBlank @Size(max = 100) String title, @NotNull @Min(1) @Max(MAX_AMOUNT) Long startPrice,
                      @NotNull @Min(1) @Max(MAX_AMOUNT) Long increment, @NotNull @Min(10) @Max(86_400) Long seconds) {
    }

    record NewBid(@NotBlank @Size(max = 30) String bidder, @NotNull @Min(1) @Max(MAX_AMOUNT) Long amount) {
    }

    record BidView(String bidder, long amount, Instant time) {
    }

    private final AuctionService service;
    private final LiveUpdates updates;

    AuctionController(AuctionService service, LiveUpdates updates) {
        this.service = service;
        this.updates = updates;
    }

    @GetMapping
    List<AuctionView> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AuctionView create(@Valid @RequestBody NewAuction auction) {
        return service.create(auction.title(), auction.startPrice(), auction.increment(),
                Duration.ofSeconds(auction.seconds()));
    }

    @GetMapping("/{id}/bids")
    List<BidView> findBids(@PathVariable long id) {
        return service.findBids(id).stream()
                .map(bid -> new BidView(bid.getBidder(), bid.getAmount(), bid.getTime())).toList();
    }

    @PostMapping("/{id}/bids")
    @ResponseStatus(HttpStatus.CREATED)
    AuctionView bid(@PathVariable long id, @Valid @RequestBody NewBid bid) {
        return service.bid(id, bid.bidder(), bid.amount());
    }

    // The response never ends. The browser gets one event for every change.
    @GetMapping(path = "/live", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter live() {
        return updates.connect(service::findAll);
    }
}
