# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-11-30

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

## In progress

- 

## Next step

1. **First Flyway migration** `src/main/resources/db/migration/V1__<description>.sql` with the catalog schema (`author`, `book`, `book_authors`, `copy`). Draft it myself, then review.
   - Decide the ID strategy (`identity` vs. sequence, which matters for Hibernate batch inserts), then write an ADR
   - Copy status: `varchar` + `CHECK` vs. a Postgres enum type
   - `copy.version` column for optimistic locking (BR-12)
2. **Actuator health check**: Spring Security currently protects everything (default login page, generated password). Add a minimal `SecurityFilterChain` in `config` that permits `/actuator/health`. Hint: `EndpointRequest.to(HealthEndpoint.class)`. No real security yet, that's milestone 3.
3. **Verify**
   - `bootRun` starts Postgres, Flyway applies V1, `curl localhost:8080/actuator/health` returns `{"status":"UP"}`
   - `./gradlew test` is green (`contextLoads` checks Testcontainers, Flyway and Hibernate validate together)
   - Optional: an integration test that calls the health endpoint over HTTP

## Open questions

- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?
- Later: delete `HELP.md`, start the `README.md`; add MapStruct and springdoc at milestone 2, JaCoCo whenever coverage reports are wanted
