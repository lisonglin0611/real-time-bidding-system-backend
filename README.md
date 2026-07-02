# Bidding Platform — Backend

Spring Boot 3 REST API for the Real-Time Bidding Platform.

**Stack:** Java 17 · Spring Boot 3 · Spring Security (JWT) · MyBatis +
MySQL · Redis · AWS SDK v2 (DynamoDB & SQS, via LocalStack)

## Why these technologies

| Data                        | Store                | Reasoning                                                                 |
|------------------------------|-----------------------|-----------------------------------------------------------------------------|
| Users, auction metadata      | MySQL (via MyBatis)  | Relational data with joins (auction -> seller); needs strong consistency. |
| Individual bid records       | DynamoDB              | High-frequency, append-only writes; queried by `auctionId` partition key.|
| Current highest bid (hot read)| Redis                | Sub-millisecond reads for the frontend's polling loop.                   |
| Async bid processing         | SQS                   | Decouples bid acceptance from downstream work (notifications, analytics).|

## Prerequisites

- Java 17+
- Maven 3.8+
- Docker + Docker Compose (for MySQL, Redis, and LocalStack)

## Setup

### 1. Start infrastructure

From the **project root** (one level up from this folder):

```bash
docker compose up -d
```

This starts:
- **MySQL** on `3306`, auto-initialized with `src/main/resources/schema.sql` (tables + seed data).
- **Redis** on `6379`.
- **LocalStack** on `4566`, auto-provisioned with a `Bids` DynamoDB table and a `bid-events` SQS queue (see `../localstack-init/init-aws.sh`).

Check everything is healthy before continuing:

```bash
docker compose ps
```

### 2. Run the backend

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

### 3. Run tests (optional)

```bash
mvn test
```

## Configuration

All configuration lives in `src/main/resources/application.yml`:

- `spring.datasource.*` — MySQL connection.
- `spring.data.redis.*` — Redis connection.
- `jwt.secret` / `jwt.expiration-ms` — JWT signing key and token TTL.
  In production this secret should come from a secrets manager, not
  a checked-in config file.
- `aws.*` — AWS region, endpoint, and credentials. `aws.endpoint`
  points at LocalStack (`http://localhost:4566`) by default.

### Switching from LocalStack to real AWS

1. Remove `endpointOverride(...)` in `AwsConfig.java` (or make it
   conditional on a profile).
2. Replace the static `test`/`test` credentials with real IAM
   credentials — ideally an instance role / IRSA rather than static
   keys.
3. Create the real `Bids` table and `bid-events` queue in your AWS
   account (see `localstack-init/init-aws.sh` for the exact schema/config).

## API Reference

| Method | Endpoint                          | Auth | Description                          |
|--------|-------------------------------------|:----:|----------------------------------------|
| POST   | `/api/auth/register`               | No   | Create an account, returns a JWT.     |
| POST   | `/api/auth/login`                  | No   | Log in, returns a JWT.                |
| GET    | `/api/auctions`                    | No   | List all auctions.                    |
| GET    | `/api/auctions/{id}`               | No   | Get one auction's details.            |
| GET    | `/api/auctions/{id}/bids/current`  | No   | Get the current highest bid.          |
| GET    | `/api/auctions/{id}/bids/history`  | No   | Get the full bid history.             |
| POST   | `/api/auctions/{id}/bids`          | Yes  | Place a bid: `{ "amount": 75.00 }`.   |

Authenticated requests need an `Authorization: Bearer <token>` header,
using the token returned from `/register` or `/login`.

### Example: register, then place a bid

```bash
# Register
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","email":"alice@example.com","password":"password123"}'

# Place a bid (replace <TOKEN> with the token from the response above)
curl -X POST http://localhost:8080/api/auctions/1/bids \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <TOKEN>" \
  -d '{"amount": 75.00}'
```

## Project structure

```
src/main/java/com/ericli/bidding/
├── config/       # Security, Redis, AWS client, and AWS property bindings
├── security/     # JWT generation/validation, auth filter, principal
├── controller/   # REST endpoints
├── service/      # Business logic (auth, auction, bidding)
├── mapper/       # MyBatis interfaces (User, Auction)
├── model/        # Domain objects (User, Auction, Bid)
├── dto/          # Request/response payloads
├── repository/   # DynamoDB access (BidRepository)
├── messaging/    # SQS producer/consumer for async bid events
└── exception/    # Centralized error handling
```

## Known limitations (by design, for a demo project)

- **Concurrency:** bid validation is synchronized per-auction within
  a single JVM instance (`ReentrantLock`). A multi-instance
  deployment would need a distributed lock (e.g. Redisson) or an
  atomic Redis Lua script instead.
- **Real-time updates:** the frontend polls `/bids/current` every 2
  seconds rather than using WebSockets/SSE. Simple and proxy-friendly,
  but not push-based.
