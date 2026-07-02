package com.ericli.bidding.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

// Binds the "aws.*" section of application.yml so DynamoDB/SQS
// clients can be configured for either LocalStack or real AWS
// just by changing config, with no code changes.
@Configuration
@ConfigurationProperties(prefix = "aws")
@Data
public class AwsProperties {
    private String region;
    private String endpoint;
    private String accessKey;
    private String secretKey;
    private Dynamodb dynamodb = new Dynamodb();
    private Sqs sqs = new Sqs();

    @Data
    public static class Dynamodb {
        private String bidsTable;
    }

    @Data
    public static class Sqs {
        private String bidEventsQueue;
    }
}
