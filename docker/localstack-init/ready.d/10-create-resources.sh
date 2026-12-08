#!/bin/sh
set -eu

awslocal s3 mb s3://superintelaws-documents || true
awslocal sqs create-queue --queue-name superintelaws-events || true
TOPIC_ARN=$(awslocal sns create-topic \
  --name superintelaws-events --query TopicArn --output text)
QUEUE_URL=$(awslocal sqs get-queue-url \
  --queue-name superintelaws-events --query QueueUrl --output text)
QUEUE_ARN=$(awslocal sqs get-queue-attributes \
  --queue-url "$QUEUE_URL" --attribute-names QueueArn \
  --query 'Attributes.QueueArn' --output text)

if ! awslocal sns list-subscriptions-by-topic \
    --topic-arn "$TOPIC_ARN" | grep -q "$QUEUE_ARN"; then
  awslocal sns subscribe --topic-arn "$TOPIC_ARN" \
    --protocol sqs --notification-endpoint "$QUEUE_ARN" \
    --attributes RawMessageDelivery=true
fi
