package com.ericli.bidding.controller;

import com.ericli.bidding.dto.BidRequest;
import com.ericli.bidding.dto.CurrentBidResponse;
import com.ericli.bidding.security.AuthenticatedUser;
import com.ericli.bidding.service.BidService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auctions/{auctionId}/bids")
@RequiredArgsConstructor
public class BidController {

    private final BidService bidService;

    // Requires authentication (enforced in SecurityConfig) -- the
    // current user comes from the validated JWT, not a client-supplied field.
    @PostMapping
    public ResponseEntity<CurrentBidResponse> placeBid(@PathVariable Long auctionId,
                                                         @Valid @RequestBody BidRequest request,
                                                         @AuthenticationPrincipal AuthenticatedUser user) {
        CurrentBidResponse response = bidService.placeBid(
                auctionId, user.getUserId(), user.getUsername(), request.getAmount());
        return ResponseEntity.ok(response);
    }

    // Public: polled frequently by the frontend for live updates.
    @GetMapping("/current")
    public ResponseEntity<CurrentBidResponse> getCurrentBid(@PathVariable Long auctionId) {
        return ResponseEntity.ok(bidService.getCurrentBid(auctionId));
    }

    @GetMapping("/history")
    public ResponseEntity<List<BidService.BidHistoryEntry>> getBidHistory(@PathVariable Long auctionId) {
        return ResponseEntity.ok(bidService.getBidHistory(auctionId));
    }
}
