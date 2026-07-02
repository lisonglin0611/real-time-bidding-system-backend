package com.ericli.bidding.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Auction {
    private Long id;
    private String title;
    private String description;
    private Long sellerId;
    private BigDecimal startingPrice;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String status; // ACTIVE, CLOSED
    private LocalDateTime createdAt;
}
