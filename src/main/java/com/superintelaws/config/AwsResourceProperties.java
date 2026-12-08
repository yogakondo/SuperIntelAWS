package com.superintelaws.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws.resources")
public class AwsResourceProperties {
    private String bucket = "superintelaws-documents";
    private String queue = "superintelaws-events";
    private String topic = "superintelaws-events";

    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }
    public String getQueue() { return queue; }
    public void setQueue(String queue) { this.queue = queue; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
}
