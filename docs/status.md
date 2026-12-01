# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-01

## Current milestone

2. Catalog CRUD (FR-C1 to FR-C4). Milestone 1 (project setup) is done.

## Done

**Milestone 1: Project setup**

- Spring Boot 4.2, Java 25, Gradle; Lombok removed; `application.properties` (not YAML)
- Docker Desktop (WSL 2 backend), needed on both PCs
- `compose.yaml`: `postgres:18`, DB `library`, user `user1`, port `5432:5432`; Testcontainers uses `postgres:18` too
- `ddl-auto=validate`, `open-in-view=false`; `dev` profile with SQL logging via the shared run config in `.run/`
- `V1__create_catalog_schema.sql`: `author`, `book`, `book_authors` (composite PK), `copy` (with `version` for BR-12),
  indexes on `copy.book_id` and `book_authors.author_id`
- `config/HealthCheckFilterChain`: permits `/actuator/health` via `EndpointRequest.to(HealthEndpoint.class)`, everything
  else requires authentication (plain 403, no login page). Placeholder until milestone 3.
- Verified: `/actuator/health` returns `{"status":"UP"}`; `./gradlew test` is green
- ADR [0001](adr/0001-identity-columns-for-primary-keys.md): identity columns for primary keys
- ADR [0002](adr/0002-varchar-with-check-constraint-for-enums.md): `VARCHAR` + `CHECK` for enum columns (values = Java
  enum constant names)

## In progress

-

## Next step

1. Commit the security config.
2. Start milestone 2: `Author`, `Book` and `Copy` entities mapped to V1 (see the mapping reminders below), then
   repositories.
3. Add MapStruct and springdoc to `build.gradle` (ask first).
4. **Catalog endpoints vs. security:** FR-C3 says guests can search the catalog, but right now every endpoint except
   health returns 403. Decide how to handle that in the filter chain before testing the endpoints.

## Open questions

- **ON DELETE behaviour** for `book_authors` and `copy` FKs. It's currently the default `NO ACTION`, so deleting a book
  fails while links/copies exist. Decide together with BR-11 (DB vs. service enforcement).
- **ISBN normalization**: the column is `VARCHAR(13)`, so hyphens must be stripped and the ISBN validated before saving.
  Where does this live so every write path goes through it?
- **Constraint names** (e.g. `uq_book_isbn`, `ck_copy_status`) would make error mapping in the `@RestControllerAdvice`
  easier. V1 is committed, so this now needs a new migration.
- Entity mapping reminders: `@JoinTable(name = "book_authors")` (Hibernate's default would be `book_author`),
  `@ManyToOne(optional = false)` on `Copy.book`, `Integer publishedYear`.
- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?
- Optional: an integration test that calls `/actuator/health` over HTTP (health allowed, other paths denied).
- Tip: `curl` in WSL can't reach the Windows app on `localhost` (WSL 2 default networking). Use `curl.exe` in
  PowerShell, or set `networkingMode=mirrored` in `.wslconfig`.
- Later: delete `HELP.md`, start the `README.md`; JaCoCo whenever coverage reports are wanted
