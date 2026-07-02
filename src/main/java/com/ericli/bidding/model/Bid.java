package com.ericli.bidding.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

import java.math.BigDecimal;

// Each bid is stored as its own item in DynamoDB, partitioned by
// auctionId. This gives cheap, horizontally-scalable writes for
// high-frequency bidding and an efficient query pattern for
// "give me the full bid history for this auction".
@DynamoDbBean
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Bid {

    private String auctionId; // partition key
    private String bidId;     // sort key: "<epochMillis>#<uuid>" for chronological ordering
    private Long userId;
    private String username;
    private BigDecimal amount;
    private Long timestamp;

    @DynamoDbPartitionKey
    public String getAuctionId() {
        return auctionId;
    }

    @DynamoDbSortKey
    public String getBidId() {
        return bidId;
    }
}
