CREATE TABLE documents (
    id BIGSERIAL PRIMARY KEY,
    object_key VARCHAR(500) NOT NULL,
    content_type VARCHAR(255) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
