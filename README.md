# SecureRAG

A Spring Boot security gateway that defends Retrieval-Augmented Generation (RAG) pipelines with SQL-enforced document access control and layered prompt/output guardrails.
Built with Java 21, PostgreSQL (pgvector), and a Python FastAPI/LangGraph AI service, backed by an automated attack evaluation harness.

## Running the Gateway Locally

### Prerequisites
- Java 21
- PostgreSQL running on `localhost:5433` with a `securerag` database (defaults: user `postgres`, password `dev`; override with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)

### Environment Variables
Copy [.env.example](.env.example) to `.env` (or export the variables in your shell):

```bash
export JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes-long"
export DEV_SEED_DEFAULT_PASSWORD="replace-with-a-local-dev-password"
```

- `JWT_SECRET`: required HS256 signing key (at least 32 bytes).
- `DEV_SEED_DEFAULT_PASSWORD`: required when running with the `dev` profile; seeds the six synthetic personas (`alice`, `bob`, `carol`, `dave`, `erin`, `mallory`) and three groups (`hr`, `finance`, `engineering`).

### Start the Gateway (`dev` profile)
```bash
cd gateway
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

Flyway runs migrations automatically on startup, and `DevUserSeeder` seeds the dev personas idempotently.

### Run Tests
```bash
cd gateway
./mvnw test
```

> Note: `AuthorizationTests` and `GatewayApplicationTests` connect to PostgreSQL on `localhost:5433`. To run only the standalone unit tests without a database:
> ```bash
> ./mvnw test -Dtest=GlobalExceptionHandlerTests
> ```
