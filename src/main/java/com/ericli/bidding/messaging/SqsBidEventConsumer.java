package com.ericli.bidding.messaging;

import com.ericli.bidding.config.AwsProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

import java.util.List;

// Polls the bid-events SQS queue on a fixed delay and processes each
// bid event asynchronously (here: just structured logging, but this
// is the extension point for things like outbid notifications,
// analytics aggregation, or fraud scoring without slowing down the
// synchronous bid-placement request path).
@Component
@RequiredArgsConstructor
@Slf4j
public class SqsBidEventConsumer {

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

    @Scheduled(fixedDelay = 3000)
    public void pollAndProcess() {
        List<Message> messages = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .maxNumberOfMessages(10)
                        .waitTimeSeconds(1)
                        .build())
                .messages();

        for (Message message : messages) {
            try {
                BidEvent event = objectMapper.readValue(message.body(), BidEvent.class);
                log.info("Processed bid event: auctionId={}, user={}, amount={}",
                        event.getAuctionId(), event.getUsername(), event.getAmount());
                // Downstream side effects (notifications, analytics, etc.)
                // would be triggered here.
            } catch (Exception e) {
                log.error("Failed to process bid event message: {}", message.body(), e);
            } finally {
                sqsClient.deleteMessage(DeleteMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .receiptHandle(message.receiptHandle())
                        .build());
            }
        }
    }
}
