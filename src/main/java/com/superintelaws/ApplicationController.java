package com.superintelaws;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ApplicationController {

    @Value("${server.port}")
    private int port;

    @GetMapping("/")
    public Map<String, Object> home() {
        return Map.of(
                "application", "SuperIntelAWS",
                "status", "running",
                "port", port,
                "health", "/actuator/health",
                "documents", "/api/documents",
                "sqs", "/api/messaging/sqs",
                "sns", "/api/messaging/sns");
    }
}
