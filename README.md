# Lucky Dip / Lottery System

## Problem Statement

Build a modular monolith Spring Boot application where users register for lotteries using Aadhaar ID as a unique identifier. Raw Aadhaar must never be stored or logged. The system creates or updates users by Aadhaar hash, registers them for lotteries, calculates scores, selects winners, and updates payment status.

## Tech Stack

- Java 17
- Spring Boot 3.x
- Maven
- Spring Web, Spring Data JPA, Spring Validation, Spring Cache
- MySQL
- Lombok
- springdoc-openapi (Swagger UI)
- JUnit 5, Mockito
- SLF4J logging

## Architecture Overview

Modular monolith with layered design:

```
controller → service → repository → entity (MySQL)
```

Packages under `com.assignment.luckydip`:

- `config` – OpenAPI, application properties
- `controller` – REST APIs
- `dto` – request/response/common DTOs
- `entity` – JPA entities
- `enums` – domain enums
- `exception` – global exception handling
- `repository` – Spring Data JPA
- `service` – business logic
- `util` – Aadhaar hashing (SHA-256 + salt)

## Data Model Summary

| Entity | Purpose |
|--------|---------|
| `LuckyDip` | Lottery event (name, times, status) |
| `UserIdentity` | Unique user by `aadhaarHash` (never raw Aadhaar) |
| `LuckyDipEntry` | User participation in a lottery (unique per lottery+user) |
| `WinnerHistory` | Winner selection attempts (unique per lottery+user) |

## API List

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/lucky-dips` | Create lottery |
| POST | `/api/v1/lucky-dips/{id}/users` | Register user |
| POST | `/api/v1/lucky-dips/{id}/score` | Calculate scores |
| POST | `/api/v1/lucky-dips/{id}/winner` | Select winner |
| POST | `/api/v1/lucky-dips/{id}/payments/status` | Update payment status |

All successful responses use `ApiResponse<T>` with `success`, `message`, `data`, and `timestamp`.

## Business Rules

- Registration only when lottery is `OPEN` and current time is within `startTime`–`endTime`.
- Aadhaar is hashed with SHA-256 and configurable salt; raw value is never persisted or logged.
- One entry per user per lottery; duplicate registration returns existing entry.
- Score calculation only after `endTime`.
- Winner selection only after scoring (`SCORING_COMPLETED` or `WINNER_PENDING_PAYMENT`).
- Users who were **selected** in any of the last 5 previous lucky dips are excluded from current winner selection, regardless of payment result (confirmed, failed, expired, or pending).
- Registration uses the `registrationIneligibleUserIds` cache; winner selection uses `winnerSelectionExcludedUserIds` because it must also exclude users already selected in the current lucky dip.
- Users already in `WinnerHistory` for the same lottery cannot be reselected.
- Payment expiry moves pending winner to `EXPIRED` and allows next selection.
- Payment success marks lottery `COMPLETED`; payment failure resets to `SCORING_COMPLETED`.

## Score Algorithm

```
finalScore = baseScore + professionScore + salaryScore + ageScore + participationScore + entryTimeScore
```

- **Base:** 50
- **Profession:** UNEMPLOYED +40, STUDENT +25, PRIVATE_EMPLOYEE +10, GOVERNMENT_EMPLOYEE +5, BUSINESS +5, OTHER +0
- **Salary:** NO_INCOME +30, LOW +25, MEDIUM +10, HIGH -10
- **Age:** 18–25 +20, 26–35 +15, 36–50 +5, above 50 +0
- **Participation:** `min(count in last year × 2, 20)`
- **Entry time:** rank-based score from 10 to 20 (single entry gets 20)

## MySQL Setup

```sql
CREATE DATABASE lucky_dip_db;
```

Update `src/main/resources/application.yml` with your MySQL username and password.

> **Note:** This project uses `spring.jpa.hibernate.ddl-auto=update` for assignment simplicity. In production, use **Flyway** or **Liquibase** for schema migrations.

## How to Run Locally

```bash
mvn spring-boot:run
```

Application starts on port **8080**.

## Swagger URL

- Swagger UI: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs)

## How to Run Tests

```bash
mvn test
```

Unit tests cover the service layer with Mockito. Integration context test uses in-memory H2 with the `test` profile.

## Production Improvements

- Kafka/Event Hub for high-volume ingestion
- Redis distributed cache (replace simple cache for `registrationIneligibleUserIds` and `winnerSelectionExcludedUserIds`)
- Flyway/Liquibase for DB migrations
- Optimistic or pessimistic locking for high-concurrency winner selection
- Async notification service
- Audit logs
- External tokenization service for Aadhaar
- Observability using logs, metrics, and tracing
