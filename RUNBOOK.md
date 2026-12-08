# SuperIntelAWS Runbook

can you creeate all project build, create, configurations commands, deploy, 
testing commands and run commands for this project and save it in the project file?

Run all commands from:

```bash
cd ~/projects/SuperIntelAWS
```

The application uses port `8087`, PostgreSQL host port `5433`, and LocalStack
port `4566`.

## Prerequisites

```bash
java -version
mvn -version
docker --version
docker compose version
```

Use Java 17 or newer.

## Local configuration

Configuration is in `src/main/resources/application.yml`. Private values can
be overridden with environment variables:

```bash
export POSTGRES_HOST=localhost
export POSTGRES_PORT=5433
export POSTGRES_DB=superintelaws
export POSTGRES_USER=superintelaws
export POSTGRES_PASSWORD='local-password'
export AWS_ENDPOINT=http://localhost:4566
export AWS_REGION=us-east-1
export AWS_ACCESS_KEY_ID=test
export AWS_SECRET_ACCESS_KEY=test
export SERVER_PORT=8087
```

Do not commit passwords or `.env` files.

## Start infrastructure

```bash
docker compose up -d postgres localstack
docker compose ps
```

LocalStack creates the S3 bucket, SQS queue, and SNS topic using
`docker/localstack-init/ready.d/10-create-resources.sh`.

```bash
docker compose logs -f postgres
docker compose logs -f localstack
```

## Build and test

```bash
mvn clean package -DskipTests
mvn test
mvn clean verify
```

The integration test suite uses the local PostgreSQL and LocalStack services,
so start Compose before running it. It verifies PostgreSQL metadata, S3 upload,
SQS send/receive/delete, and SNS-to-SQS delivery.

The JAR is `target/SuperIntelAWS-0.0.1-SNAPSHOT.jar`.

## Run locally

```bash
mvn spring-boot:run
```

Or:

```bash
java -jar target/SuperIntelAWS-0.0.1-SNAPSHOT.jar
```

Health check:

```bash
curl -i http://localhost:8087/actuator/health
```

Application overview:

```bash
curl -i http://localhost:8087/
```

## API smoke tests

```bash
curl -i -F "file=@README.md" http://localhost:8087/api/documents
curl -i http://localhost:8087/api/documents
curl -i -o downloaded-file http://localhost:8087/api/documents/1/download
```

```bash
curl -i -X POST http://localhost:8087/api/messaging/sqs \
  -H 'Content-Type: text/plain' --data 'Hello from SQS'
curl -i http://localhost:8087/api/messaging/sqs
```

Delete a received message by sending its `receiptHandle` back to the service:

```bash
curl -i -X POST http://localhost:8087/api/messaging/sqs/delete \
  -H 'Content-Type: text/plain' --data '<receiptHandle>'
```

```bash
curl -i -X POST http://localhost:8087/api/messaging/sns \
  -H 'Content-Type: text/plain' --data 'Hello from SNS'
```

## Docker deployment

Build and run PostgreSQL, LocalStack, and the application container:

```bash
mvn clean package -DskipTests
docker compose --profile app up -d --build
docker compose --profile app ps
docker compose logs -f app
```

The containerized application is available at `http://localhost:8087`.

Build and run the image manually:

```bash
mvn clean package -DskipTests
docker build -t superintelaws:local .
docker run --rm --name superintelaws-app \
  --network superintelaws_default -p 8087:8087 \
  -e SERVER_PORT=8087 -e POSTGRES_HOST=postgres -e POSTGRES_PORT=5432 \
  -e POSTGRES_DB=superintelaws -e POSTGRES_USER=superintelaws \
  -e POSTGRES_PASSWORD=superintelaws \
  -e AWS_ENDPOINT=http://localstack:4566 -e AWS_REGION=us-east-1 \
  -e AWS_ACCESS_KEY_ID=test -e AWS_SECRET_ACCESS_KEY=test \
  superintelaws:local
```

## Stop and troubleshoot

```bash
docker compose --profile app down
docker compose --profile app up -d
ss -ltnp | grep 8087
docker compose exec postgres pg_isready -U superintelaws -d superintelaws
curl http://localhost:4566/_localstack/health
```

If port `8087` is already in use, identify the process from WSL:

```bash
ss -ltnp | grep 8087
lsof -nP -iTCP:8087 -sTCP:LISTEN
```

If the listener is a Windows process, run:

```bash
netstat.exe -ano | findstr :8087
tasklist.exe /FI "PID eq <PID>"
```

Stop only the confirmed process, or run SuperIntelAWS temporarily on another
port:

```bash
SERVER_PORT=8087 mvn spring-boot:run
curl -i http://localhost:8087/actuator/health
```

When using the Docker Compose `app` profile, stop an existing application
container first:

```bash
docker compose --profile app down
docker compose --profile app up -d --build
```

Do not use `docker compose down -v` unless you intentionally want to delete
local PostgreSQL, S3, SQS, and SNS data.
