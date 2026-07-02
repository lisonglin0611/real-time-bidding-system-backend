package com.ericli.bidding.messaging;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BidEvent {
    private String auctionId;
    private Long userId;
    private String username;
    private BigDecimal amount;
    private Long timestamp;
}
