package com.superintelaws.config;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sqs.SqsClient;

@Configuration
public class AwsClientConfig {
    private StaticCredentialsProvider credentials(
            @Value("${aws.access-key:test}") String accessKey,
            @Value("${aws.secret-key:test}") String secretKey) {
        return StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey));
    }

    @Bean
    S3Client s3Client(@Value("${aws.region:us-east-1}") String region,
                      @Value("${aws.endpoint:http://localhost:4566}") String endpoint,
                      @Value("${aws.access-key:test}") String accessKey,
                      @Value("${aws.secret-key:test}") String secretKey) {
        return S3Client.builder().region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(credentials(accessKey, secretKey))
                .forcePathStyle(true).build();
    }

    @Bean
    SqsClient sqsClient(@Value("${aws.region:us-east-1}") String region,
                        @Value("${aws.endpoint:http://localhost:4566}") String endpoint,
                        @Value("${aws.access-key:test}") String accessKey,
                        @Value("${aws.secret-key:test}") String secretKey) {
        return SqsClient.builder().region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(credentials(accessKey, secretKey)).build();
    }

    @Bean
    SnsClient snsClient(@Value("${aws.region:us-east-1}") String region,
                        @Value("${aws.endpoint:http://localhost:4566}") String endpoint,
                        @Value("${aws.access-key:test}") String accessKey,
                        @Value("${aws.secret-key:test}") String secretKey) {
        return SnsClient.builder().region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(credentials(accessKey, secretKey)).build();
    }
}
