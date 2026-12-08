package com.superintelaws;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.SubscribeRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.GetQueueAttributesRequest;
import software.amazon.awssdk.services.sqs.model.GetQueueUrlRequest;
import software.amazon.awssdk.services.sqs.model.QueueAttributeName;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class SuperIntelAwsIntegrationTest {

    private static final String BUCKET = "superintelaws-documents";
    private static final String QUEUE = "superintelaws-events";
    private static final String TOPIC = "superintelaws-events";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @BeforeAll
    static void createAwsResources() {
        String endpoint = System.getenv().getOrDefault("AWS_ENDPOINT", "http://localhost:4566");
        String region = System.getenv().getOrDefault("AWS_REGION", "us-east-1");
        String accessKey = System.getenv().getOrDefault("AWS_ACCESS_KEY_ID", "test");
        String secretKey = System.getenv().getOrDefault("AWS_SECRET_ACCESS_KEY", "test");
        var credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey));
        S3Client s3 = S3Client.builder()
                .endpointOverride(java.net.URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(credentials).forcePathStyle(true).build();
        SqsClient sqs = SqsClient.builder()
                .endpointOverride(java.net.URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(credentials).build();
        SnsClient sns = SnsClient.builder()
                .endpointOverride(java.net.URI.create(endpoint))
                .region(Region.of(region))
                .credentialsProvider(credentials).build();

        try {
            s3.createBucket(CreateBucketRequest.builder().bucket(BUCKET).build());
        } catch (Exception ignored) {
            // The local Compose environment may already contain the bucket.
        }
        String queueUrl = sqs.createQueue(builder -> builder.queueName(QUEUE)).queueUrl();
        String queueArn = sqs.getQueueAttributes(GetQueueAttributesRequest.builder()
                .queueUrl(queueUrl).attributeNames(QueueAttributeName.QUEUE_ARN).build())
                .attributesAsStrings().get("QueueArn");
        String topicArn = sns.createTopic(builder -> builder.name(TOPIC)).topicArn();
        sns.subscribe(SubscribeRequest.builder().topicArn(topicArn)
                .protocol("sqs").endpoint(queueArn)
                .attributes(Map.of("RawMessageDelivery", "true")).build());
    }

    @Test
    void uploadsDocumentAndPersistsMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "integration.txt", "text/plain", "integration test".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/documents").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.objectKey").value(org.hamcrest.Matchers.containsString("integration.txt")));

        mockMvc.perform(get("/api/documents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].objectKey",
                        hasItem(containsString("integration.txt"))));
    }

    @Test
    void sendsReceivesAndDeletesSqsMessage() throws Exception {
        mockMvc.perform(post("/api/messaging/sqs")
                        .contentType(MediaType.TEXT_PLAIN).content("integration SQS message"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageId").isNotEmpty());

        String response = mockMvc.perform(get("/api/messaging/sqs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].body", hasItem("integration SQS message")))
                .andReturn().getResponse().getContentAsString();
        JsonNode messages = objectMapper.readTree(response);
        String receiptHandle = messages.get(0).get("receiptHandle").asText();

        mockMvc.perform(post("/api/messaging/sqs/delete").contentType(MediaType.TEXT_PLAIN)
                        .content(receiptHandle))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("deleted"));
    }

    @Test
    void publishesSnsMessageThatArrivesInSqs() throws Exception {
        mockMvc.perform(post("/api/messaging/sns")
                        .contentType(MediaType.TEXT_PLAIN).content("integration SNS message"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messageId").isNotEmpty());

        mockMvc.perform(get("/api/messaging/sqs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].body", hasItem("integration SNS message")));
    }
}
