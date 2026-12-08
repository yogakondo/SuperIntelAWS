package com.superintelaws.document;

import com.superintelaws.config.AwsResourceProperties;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final S3Client s3;
    private final DocumentRepository repository;
    private final AwsResourceProperties resources;

    public DocumentController(S3Client s3, DocumentRepository repository,
                              AwsResourceProperties resources) {
        this.s3 = s3; this.repository = repository; this.resources = resources;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Document upload(@RequestPart("file") MultipartFile file) throws Exception {
        String key = UUID.randomUUID() + "-" + file.getOriginalFilename();
        s3.putObject(PutObjectRequest.builder().bucket(resources.getBucket())
                        .key(key).contentType(file.getContentType()).build(),
                RequestBody.fromBytes(file.getBytes()));
        return repository.save(new Document(key,
                file.getContentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                        : file.getContentType()));
    }

    @GetMapping
    public List<Document> list() { return repository.findAll(); }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        Document document = repository.findById(id).orElseThrow();
        byte[] data = s3.getObjectAsBytes(GetObjectRequest.builder()
                .bucket(resources.getBucket()).key(document.getObjectKey()).build()).asByteArray();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(document.getContentType()))
                .body(data);
    }
}
