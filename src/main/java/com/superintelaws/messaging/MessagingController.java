package com.superintelaws.messaging;

import com.superintelaws.config.AwsResourceProperties;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.*;

@RestController
@RequestMapping("/api/messaging")
public class MessagingController {
    private final SqsClient sqs;
    private final SnsClient sns;
    private final AwsResourceProperties resources;

    public MessagingController(SqsClient sqs, SnsClient sns, AwsResourceProperties resources) {
        this.sqs = sqs; this.sns = sns; this.resources = resources;
    }

    @PostMapping("/sqs")
    public Map<String, String> sendToQueue(@RequestBody String message) {
        String queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder()
                .queueName(resources.getQueue()).build()).queueUrl();
        String id = sqs.sendMessage(SendMessageRequest.builder()
                .queueUrl(queueUrl).messageBody(message).build()).messageId();
        return Map.of("queue", resources.getQueue(), "messageId", id);
    }

    @GetMapping("/sqs")
    public List<Map<String, String>> receiveFromQueue() {
        String queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder()
                .queueName(resources.getQueue()).build()).queueUrl();
        ReceiveMessageResponse response = sqs.receiveMessage(ReceiveMessageRequest.builder()
                .queueUrl(queueUrl).maxNumberOfMessages(10).waitTimeSeconds(1).build());
        return response.messages().stream().map(message -> Map.of(
                "messageId", message.messageId(),
                "body", message.body(),
                "receiptHandle", message.receiptHandle()))
                .collect(Collectors.toList());
    }

    @PostMapping("/sqs/delete")
    public ResponseEntity<Map<String, String>> deleteFromQueue(
            @RequestBody String receiptHandle) {
        try {
            String queueUrl = sqs.getQueueUrl(GetQueueUrlRequest.builder()
                    .queueName(resources.getQueue()).build()).queueUrl();
            sqs.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(queueUrl).receiptHandle(receiptHandle.trim()).build());
            return ResponseEntity.ok(Map.of("queue", resources.getQueue(), "status", "deleted"));
        } catch (SqsException exception) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "The receipt handle is invalid or expired. Receive the message again and delete it immediately.",
                    "awsError", exception.awsErrorDetails() == null
                            ? "SQS_ERROR" : exception.awsErrorDetails().errorCode()));
        }
    }

    @PostMapping("/sns")
    public Map<String, String> publishToTopic(@RequestBody String message) {
        String topicArn = sns.createTopic(builder -> builder.name(resources.getTopic()))
                .topicArn();
        String id = sns.publish(PublishRequest.builder()
                .topicArn(topicArn).message(message).build()).messageId();
        return Map.of("topic", resources.getTopic(), "messageId", id);
    }
}
