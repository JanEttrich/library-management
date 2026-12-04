# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-04

## Current milestone

2. Catalog CRUD (FR-C1 to FR-C4). Milestone 1 (project setup) is done.

## Done

**Milestone 1: Project setup**

- Spring Boot 4.2, Java 25, Gradle; `application.properties` (not YAML)
- Docker Desktop (WSL 2 backend), needed on both PCs
- `compose.yaml`: `postgres:18`, DB `library`, user `user1`, port `5432:5432`; Testcontainers uses `postgres:18` too
- `ddl-auto=validate`, `open-in-view=false`; `dev` profile with SQL logging via the shared run config in `.run/`
- `V1__create_catalog_schema.sql`: `author`, `book`, `book_authors` (composite PK), `copy` (with `version` for BR-12),
  indexes on `copy.book_id` and `book_authors.author_id`
- `config/HealthCheckFilterChain`: permits `/actuator/health`, everything else requires authentication (plain 403).
  Placeholder until milestone 3.
- ADR [0001](adr/0001-identity-columns-for-primary-keys.md): identity columns for primary keys
- ADR [0002](adr/0002-varchar-with-check-constraint-for-enums.md): `VARCHAR` + `CHECK` for enum columns

**Milestone 2 so far (everything except search)**

- Packages: `book`, `author`, `copy` (split out of `book`), `common` (exception handler), `exception` (custom
  exceptions), `config`
- Entities: `Book` → `Author` unidirectional `@ManyToMany` (`Set`, `book_authors`, no cascade); `Copy` → `Book`
  unidirectional `@ManyToOne`, no `Book.copies` (FR-C4 counts via a query)
- `V2__add_author_birth.sql`: `author.birth_date` + `uq_author_name_birth_date`. Authors are identified by
  name + birth date and reused or created when a book is saved
- Dev sample data: repeatable migration `db/dev-data/R__sample_catalog.sql`, only loaded in the `dev` profile
  (`spring.flyway.locations`)
- DTOs are records: `BookRequest`/`BookResponse`, `AuthorRequest`/`AuthorResponse`, `CopyStatusRequest`
  (`BookDTO` deleted). Mapping by hand via static factories, no MapStruct yet
- Endpoints:
    - `GET /api/v1/books/{id}`: book incl. authors (`@EntityGraph`) and available copy count (FR-C4)
    - `POST /api/v1/books` (201), `PUT /api/v1/books/{id}`: both `@Valid`; ISBN uniqueness → 409
    - `DELETE /api/v1/books/{id}` (204): BR-11 check (copy `ON_LOAN` → 409), then deletes copies, then the book.
      Done in the service, no `ON DELETE CASCADE` (decides the old FK open question)
    - `POST /api/v1/books/{bookId}/copies`: creates a copy (UUID barcode, `AVAILABLE`)
    - `PATCH /api/v1/copies/{copyId}` (204): body `{"status": "..."}`
- Transactions on service methods (Spring's `@Transactional`, `readOnly` for reads)
- Errors: one `common/LibraryExceptionHandler` (`extends ResponseEntityExceptionHandler`), everything returns
  `ProblemDetail`. `ObjectNotFoundException` → 404, `ConflictException` → 409, validation → 400 with an `errors`
  property (`field → [messages]`)
- `config/ApplicationNotSecurity`: disables security completely in the `dev` profile (temporary, until milestone 3)

## In progress

- FR-C3 search (`GET /api/v1/books` is still a stub returning `List<Book>`)
- Tests (only the generated context test exists so far)

## Next step

1. **Search (FR-C3):** decide the API shape (`query`/`genre` currently required, `sort` is a `boolean`); use
   `Pageable`; return DTOs; avoid N+1 for authors; decide `Page` serialization
2. **Tests:**
    - Unit test for BR-11 (copy on loan → `ConflictException`, nothing deleted)
    - MockMvc test for the validation response (400, `$.errors.title`, ...)
    - Testcontainers integration test: create book → add copy → delete
3. **`Copy` entity fixes** (BR-12 groundwork):
    - `Copy.version` needs `@Version`, otherwise no optimistic locking
    - With `@Version`, `addCopy` must pass `null` instead of `0L` as version: Spring Data's `save()` uses the version
      to decide `persist` vs. `merge`
    - `Copy.book`: `fetch = FetchType.LAZY, optional = false`

## Open points from review

- **Copies can't be found by clients:** `POST /books/{id}/copies` returns 200 + the book. Better 201 + a copy
  response (id, barcode, status). There is no endpoint that lists a book's copies yet (FR-C2)
- **PATCH allows any status:** should librarians be able to set `ON_LOAN`/`RESERVED` by hand? Probably only
  `AVAILABLE`/`LOST`/`DAMAGED`; the rest belongs to the loan/reservation flows
- **Available copy count** loads all copies (`findCopiesByBookIdAndStatus(...).size()`); use a `countBy…` query
- **`updateBook`** builds a new `Book` and merges it; load the managed entity and change it instead
- **ISBN race:** two concurrent creates pass `existsBookByIsbn`, the unique constraint fails →
  `DataIntegrityViolationException` → 500. Map it to 409
- `createBook` has no `Location` header
- `CopyService.changeCopyStatus`: `save()` is redundant (dirty checking)
- Nested validation errors get keys like `authors[].name`; check whether that's clear enough for clients
- Exceptions live in `exception`, the handler in `common`: decide on one place
- ADR for the package split (`author`, `copy` out of `book`) and for re-adding Lombok
- **Soft delete vs. hard delete:** once `loan.copy_id → copy` exists, deleting copies breaks loan history. ADR at
  milestone 4
- **Catalog endpoints vs. security:** FR-C3 says guests can search; outside `dev` everything except health returns 403
- Add MapStruct and springdoc to `build.gradle` (ask first)

## Open questions

- **ISBN normalization**: column is `VARCHAR(13)`; validation requires 13 digits. Strip hyphens server-side or
  reject them?
- **Constraint names**: `book.isbn` unique constraint is still unnamed (V1); name it in a later migration for easier
  error mapping
- **Entity `equals`/`hashCode`**: needed once entities live in `Set`s across transactions. Avoid Lombok's
  `@Data`/`@EqualsAndHashCode`/`@ToString` on entities (lazy relations)
- **Encapsulation**: `Book.authors` exposed via getter (mutable); `CopyStatus` changes via setter or domain methods like
  `copy.checkOut()` (milestone 4)
- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?
- Optional: integration test for `/actuator/health` over HTTP
- Tip: `curl` in WSL can't reach the Windows app on `localhost`; use `curl.exe` in PowerShell or WSL mirrored networking
- Later: delete `HELP.md`, start the `README.md`; JaCoCo whenever coverage reports are wanted
