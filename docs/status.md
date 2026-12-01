# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-01

## Current milestone

1. Project setup

## Done

- Project generated (Spring Boot 4.2, Java 25, Gradle)
- Lombok removed
- Config file: `application.properties` (not YAML)
- Docker Desktop installed (WSL 2 backend), needed on both PCs
- `compose.yaml`: `postgres:18` pinned, DB `library`, user `user1`, fixed port `5432:5432`
- Testcontainers uses `postgres:18` too
- `application.properties`: `ddl-auto=validate`, `open-in-view=false`
- `dev` profile (`application-dev.properties`) with SQL logging, activated via the shared run config in `.run/`
- `V1__create_catalog_schema.sql` drafted and reviewed: `author`, `book`, `book_authors` (join table, composite PK), `copy` (with `version` for BR-12), indexes on `copy.book_id` and `book_authors.author_id`
- ADR [0001](adr/0001-identity-columns-for-primary-keys.md): identity columns for primary keys
- ADR [0002](adr/0002-varchar-with-check-constraint-for-enums.md): `VARCHAR` + `CHECK` for enum columns (values = Java enum constant names)

## In progress

- V1 is staged but **not committed** yet. If Flyway already applied an older draft locally, run `docker compose down -v` before the next start (checksum mismatch).

## Next step

1. **Commit V1** (optionally name constraints first, e.g. `uq_book_isbn`, `ck_copy_status`, to make error mapping in the `@RestControllerAdvice` easier later)
2. **Actuator health check**: Spring Security currently protects everything (default login page, generated password). Add a minimal `SecurityFilterChain` in `config` that permits `/actuator/health`. Hint: `EndpointRequest.to(HealthEndpoint.class)`. No real security yet, that's milestone 3.
3. **Verify**
   - `bootRun` starts Postgres, Flyway applies V1, `curl localhost:8080/actuator/health` returns `{"status":"UP"}`
   - `./gradlew test` is green (`contextLoads` checks Testcontainers, Flyway and Hibernate validate together)
   - Optional: an integration test that calls the health endpoint over HTTP

## Open questions

- **ON DELETE behaviour** for `book_authors` and `copy` FKs. It's currently the default `NO ACTION`, so deleting a book fails while links/copies exist. Decide together with BR-11 (DB vs. service enforcement).
- **ISBN normalization**: the column is `VARCHAR(13)`, so hyphens must be stripped and the ISBN validated before saving. Where does this live so every write path goes through it?
- Entity mapping reminders: `@JoinTable(name = "book_authors")` (Hibernate's default would be `book_author`), `@ManyToOne(optional = false)` on `Copy.book`, `Integer publishedYear`.
- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?
- Later: delete `HELP.md`, start the `README.md`; add MapStruct and springdoc at milestone 2, JaCoCo whenever coverage reports are wanted
