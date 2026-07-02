package com.ericli.bidding.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;

// Cached in Redis under key "auction:{auctionId}:highestBid" so the
// frontend can poll for live updates without hitting MySQL/DynamoDB.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CurrentBidResponse implements Serializable {
    private Long auctionId;
    private BigDecimal highestBid;
    private String highestBidder;
    private Long updatedAt;
}
