#!/bin/bash
# Runs automatically once LocalStack is ready.
# Creates the DynamoDB "Bids" table and the SQS "bid-events" queue
# so the backend has real AWS resources (locally emulated) to talk to.

set -e

echo "Creating DynamoDB table: Bids"
awslocal dynamodb create-table \
  --table-name Bids \
  --attribute-definitions \
      AttributeName=auctionId,AttributeType=S \
      AttributeName=bidId,AttributeType=S \
  --key-schema \
      AttributeName=auctionId,KeyType=HASH \
      AttributeName=bidId,KeyType=RANGE \
  --billing-mode PAY_PER_REQUEST \
  --region us-east-1

echo "Creating SQS queue: bid-events"
awslocal sqs create-queue \
  --queue-name bid-events \
  --region us-east-1

echo "LocalStack AWS resources initialized."
