package com.superintelaws.document;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "documents")
public class Document {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false) private String objectKey;
    @Column(nullable = false) private String contentType;
    @Column(nullable = false) private Instant createdAt;

    protected Document() { }
    public Document(String objectKey, String contentType) {
        this.objectKey = objectKey;
        this.contentType = contentType;
        this.createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getObjectKey() { return objectKey; }
    public String getContentType() { return contentType; }
    public Instant getCreatedAt() { return createdAt; }
}
