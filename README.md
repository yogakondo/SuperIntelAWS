# SuperIntelAWS

Spring Boot service using PostgreSQL and LocalStack for S3, SQS, and SNS.

SuperIntelAWS uses PostgreSQL on host port `5433` so it can run alongside other
local applications that use the default PostgreSQL port `5432`.

## Start infrastructure

```bash
docker compose up -d
```

LocalStack exposes AWS-compatible APIs on `http://localhost:4566`.

## Run the application

```bash
mvn spring-boot:run
```

The application starts on `http://localhost:8087`.

## Try the APIs

Upload a file to S3 and record its metadata in PostgreSQL:

```bash
curl -F "file=@README.md" http://localhost:8087/api/documents
```

List uploaded documents:

```bash
curl http://localhost:8087/api/documents
```

Send an SQS message:

```bash
curl -X POST http://localhost:8087/api/messaging/sqs \
  -H 'Content-Type: text/plain' \
  --data 'hello from SQS'
```

Publish an SNS message:

```bash
curl -X POST http://localhost:8087/api/messaging/sns \
  -H 'Content-Type: text/plain' \
  --data 'hello from SNS'
```

LocalStack resources are created by `docker/localstack-init/ready.d/10-create-resources.sh`.
No real AWS credentials are required for local development.
