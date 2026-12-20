# ADR 008: Spring Data JPA for CRUD, Native SQL for Retrieval and ACL Queries

- **Status:** Accepted
- **Date:** 2026-12-20

## Decision

Use **Spring Data JPA for CRUD** and **explicit native SQL for retrieval and ACL queries**.

## Context

The gateway started with `JdbcTemplate` for identity lookups (`app_user`, `app_group`, `user_group`). Moving standard CRUD/identity access to Spring Data JPA reduces boilerplate row-mapping code while keeping Flyway in full control of the PostgreSQL schema. At the same time, vector search (`pgvector`) and document ACL enforcement are security-critical and must remain explicit and transparent.

## Guardrails and Rules

1. **Schema ownership:** Flyway owns all DDL migrations. Hibernate runs with `spring.jpa.hibernate.ddl-auto=validate` so it only checks that `@Entity` mappings match the database.
2. **Connection hygiene:** `spring.jpa.open-in-view=false` prevents holding a database connection open for the entire HTTP request.
3. **Entity safety:** Controllers always return DTOs, never JPA entities (so fields like `passwordHash` are never serialized and lazy proxies cannot trigger errors).
4. **Auth group loading:** `DatabaseJwtAuthenticationConverter` loads group names via a direct JPQL `@Query` join (`UserRepository.findGroupNamesByUserId`) instead of reading a lazy `user.getGroups()` collection outside a transaction (which would throw `LazyInitializationException`).
5. **Dev seeding:** `DevUserSeeder` intentionally stays on `JdbcTemplate` because it is dev-only and relies on PostgreSQL's `ON CONFLICT` upsert syntax.
6. **SQL injection:** Parameterized queries (named bind parameters like `:userId` in JPQL/native SQL or `?` placeholders in `JdbcTemplate`) prevent SQL injection in both styles.
7. **Future `pgvector` and ACL retrieval queries:**
   - Do **not** map the `embedding` column on a JPA `chunk` entity. Insert and search embeddings with native SQL instead.
   - Write `CAST(:q AS vector)` rather than `:q::vector` in native queries so the double colon does not confuse Spring's parameter parser.
   - Keep the ACL retrieval query explicit as a native SQL query with the group check (`EXISTS (...)`) clearly visible—never replace it with derived method names or `findAll()`.
   - Add cross-group isolation tests (for example, proving `bob` in `finance` can never retrieve `hr` chunks).
8. **Query visibility:** Enable `spring.jpa.show-sql=true` only in the `dev` profile to inspect Hibernate SQL and catch repeated queries (N+1).
