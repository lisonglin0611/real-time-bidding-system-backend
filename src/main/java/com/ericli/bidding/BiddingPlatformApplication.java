package com.ericli.bidding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

// @EnableScheduling powers the SqsBidEventConsumer, which polls the
// bid-events queue on a fixed delay to process bids asynchronously.
@SpringBootApplication
@EnableScheduling
public class BiddingPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(BiddingPlatformApplication.class, args);
    }
}
