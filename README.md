# Trading Signal Tracking Application

A production-ready backend for tracking crypto trading signals using live Binance prices.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Database | PostgreSQL + Spring Data JPA |
| Migrations | Flyway |
| Live Prices | Binance Public API (WebClient) |
| Caching | Redis (10s TTL on prices) |
| Security | Spring Security + JWT |
| Docs | Swagger / OpenAPI |
| Testing | JUnit 5 + Mockito |
| Infra | Docker + Docker Compose |
| CI | GitHub Actions |

---

## Project Structure

```
src/
├── main/java/com/zuvomo/trading/
│   ├── controller/        # REST endpoints (AuthController, SignalController)
│   ├── service/           # Business logic (SignalService, SignalEvaluationService, AuthService)
│   ├── repository/        # Spring Data JPA (SignalRepository, UserRepository)
│   ├── entity/            # JPA entities (Signal, User)
│   ├── dto/
│   │   ├── request/       # CreateSignalRequest, LoginRequest, RegisterRequest
│   │   └── response/      # SignalResponse, AuthResponse, ApiResponse<T>
│   ├── enums/             # Direction (BUY/SELL), SignalStatus (OPEN/TARGET_HIT/STOPLOSS_HIT/EXPIRED)
│   ├── validation/        # @ValidSignalPrices, @ValidSignalTime + validators
│   ├── client/            # BinanceClient (WebClient, Redis cached)
│   ├── scheduler/         # SignalScheduler (@Scheduled every 5 min)
│   ├── security/          # JwtService, JwtAuthenticationFilter
│   ├── config/            # SecurityConfig, CacheConfig, SwaggerConfig
│   └── exception/         # GlobalExceptionHandler, custom exceptions
└── resources/
    ├── application.yml
    ├── application-test.yml
    └── db/migration/
        └── V1__create_signals_and_users_tables.sql
```

---

## Business Logic Flow

### Signal Creation
1. Request validated by Jakarta Bean Validation (`@NotNull`, `@DecimalMin`, etc.)
2. Cross-field validators fire:
   - `@ValidSignalPrices`: BUY (stopLoss < entry < target), SELL (target < entry < stopLoss)
   - `@ValidSignalTime`: expiry > entry, entry not more than 24h in past
3. Signal saved to DB with `status = OPEN`

### Status Evaluation (on `GET /api/signals/{id}`)
1. If status is already final (`TARGET_HIT`, `STOPLOSS_HIT`, `EXPIRED`) → skip
2. Fetch live price from Binance (Redis-cached 10s)
3. `SignalEvaluationService.evaluate()` applies rules:
   - **BUY**: price ≥ target → `TARGET_HIT`; price ≤ stopLoss → `STOPLOSS_HIT`
   - **SELL**: price ≤ target → `TARGET_HIT`; price ≥ stopLoss → `STOPLOSS_HIT`
   - current_time > expiry → `EXPIRED`
4. If status changed → persist to DB + store `realized_roi`

### Scheduler
`SignalScheduler` runs every 5 minutes via `@Scheduled`. Fetches all `OPEN` signals and evaluates them in bulk.

### ROI Calculation
- **BUY**: `(currentPrice − entryPrice) / entryPrice × 100`
- **SELL**: `(entryPrice − currentPrice) / entryPrice × 100`
- Precision: 2 decimal places

---

## Setup Instructions

### Option A — Docker Compose (Recommended)

```bash
git clone <your-repo-url>
cd trading-signal-app
docker-compose up --build
```

App starts at: `http://localhost:8080`

---

### Option B — Run Locally

#### Prerequisites
- Java 17+
- Maven 3.9+
- PostgreSQL 16 running locally
- Redis running locally

#### 1. Create Database
```sql
CREATE DATABASE trading_db;
```

#### 2. Configure `application.yml`
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/trading_db
    username: your_postgres_user
    password: your_postgres_password
```

#### 3. Run
```bash
mvn spring-boot:run
```

Flyway will auto-create the schema on first startup.

---

## API Documentation

Swagger UI: `http://localhost:8080/swagger-ui.html`

OpenAPI JSON: `http://localhost:8080/api-docs`

---

## API Endpoints

### Auth (no JWT required)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register new user |
| POST | `/api/auth/login` | Login, returns JWT |

### Signals (JWT required — `Authorization: Bearer <token>`)

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/signals` | Create signal |
| GET | `/api/signals` | Get all user signals |
| GET | `/api/signals/{id}` | Get signal + live evaluation |
| DELETE | `/api/signals/{id}` | Delete signal |
| GET | `/api/signals/{id}/status` | Get live status |

---

## Example Requests

### Register
```json
POST /api/auth/register
{
  "username": "alice",
  "password": "secret123",
  "email": "alice@example.com"
}
```

### Create BUY Signal
```json
POST /api/signals
Authorization: Bearer <token>
{
  "symbol": "BTCUSDT",
  "direction": "BUY",
  "entryPrice": 65000,
  "stopLoss": 62000,
  "targetPrice": 70000,
  "entryTime": "2026-06-25T10:00:00",
  "expiryTime": "2026-07-01T10:00:00"
}
```

---

## Running Tests

```bash
mvn test
```

Tests use H2 in-memory DB (no PostgreSQL needed for tests).

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_USERNAME` | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | `postgres` | PostgreSQL password |
| `REDIS_HOST` | `localhost` | Redis host |
| `REDIS_PORT` | `6379` | Redis port |
| `JWT_SECRET` | (built-in) | JWT signing secret — **change in production** |

---

## Architecture Notes

- `SignalEvaluationService` is a pure service with no external dependencies — 100% unit-testable
- `BinanceClient` uses WebClient with Redis caching (10s TTL) to avoid Binance rate limits during scheduler runs
- `SignalStatus.isFinal()` is the single source of truth for state finality — checked in service, evaluation, and scheduler
- Flyway manages all schema changes — no `ddl-auto: create` in production
- All endpoints return `ApiResponse<T>` wrapper for consistent JSON structure
