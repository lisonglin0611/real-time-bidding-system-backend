package com.ericli.bidding.repository;

import com.ericli.bidding.config.AwsProperties;
import com.ericli.bidding.model.Bid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.Key;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

// Persists individual bid records to DynamoDB. Bids are append-only
// and queried by auctionId, which is exactly the access pattern
// DynamoDB's partition-key design is optimized for -- this scales
// far better than a relational table under heavy concurrent bidding.
@Repository
@RequiredArgsConstructor
public class BidRepository {

    private final DynamoDbEnhancedClient enhancedClient;
    private final AwsProperties awsProperties;

    private DynamoDbTable<Bid> table;

    @PostConstruct
    public void init() {
        table = enhancedClient.table(awsProperties.getDynamodb().getBidsTable(), TableSchema.fromBean(Bid.class));
    }

    public void save(Bid bid) {
        table.putItem(bid);
    }

    public List<Bid> findByAuctionId(String auctionId) {
        QueryConditional queryConditional = QueryConditional
                .keyEqualTo(Key.builder().partitionValue(auctionId).build());

        List<Bid> results = new ArrayList<>();
        table.query(QueryEnhancedRequest.builder()
                        .queryConditional(queryConditional)
                        .scanIndexForward(false) // newest bid first
                        .build())
                .items()
                .forEach(results::add);
        return results;
    }
}
