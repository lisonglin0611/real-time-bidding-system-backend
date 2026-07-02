package com.ericli.bidding.messaging;

import com.ericli.bidding.config.AwsProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

// Publishes a "bid placed" event to SQS every time a bid is accepted.
// This decouples the synchronous bid-placement path (which just needs
// to validate + record the bid fast) from slower downstream work like
// notifications, analytics, or fraud checks -- those are handled async
// by SqsBidEventConsumer instead of blocking the bidder's request.
@Component
@RequiredArgsConstructor
@Slf4j
public class SqsBidEventProducer {

    private final SqsClient sqsClient;
    private final AwsProperties awsProperties;
    private final ObjectMapper objectMapper;

    private String queueUrl;

    @PostConstruct
    public void init() {
        this.queueUrl = sqsClient.getQueueUrl(
                GetQueueUrlRequest.builder()
                        .queueName(awsProperties.getSqs().getBidEventsQueue())
                        .build()
        ).queueUrl();
    }

    public void publishBidPlaced(BidEvent event) {
        try {
            String body = objectMapper.writeValueAsString(event);
            sqsClient.sendMessage(SendMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .messageBody(body)
                    .build());
        } catch (Exception e) {
            // Async event publishing failures should never fail the
            // user-facing bid request; just log and move on.
            log.error("Failed to publish bid event to SQS", e);
        }
    }
}
