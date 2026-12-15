# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-08

## Current milestone

2. Catalog CRUD (FR-C1 to FR-C4). All features are done; only the web and integration tests are missing.
Milestone 1 (project setup) is done.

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

**Milestone 2**

- Packages: `book`, `author`, `copy` (split out of `book`), `common` (exception handler), `exception` (custom
  exceptions), `config`
- Entities: `Book` → `Author` unidirectional `@ManyToMany` (`Set`, `book_authors`, no cascade); `Copy` → `Book`
  unidirectional `@ManyToOne`, no `Book.copies` (FR-C4 counts via a query)
- Entity constructors: `Book`, `Copy` and `Author` have business constructors without `id`/`version`; the no-args
  constructor is `protected` (JPA only)
- `V2__add_author_birth.sql`: `author.birth_date` + `uq_author_name_birth_date`. Authors are identified by
  name + birth date and reused or created when a book is saved
- Dev sample data: repeatable migration `db/dev-data/R__sample_catalog.sql`, only loaded in the `dev` profile
  (`spring.flyway.locations`)
- DTOs are records: `BookRequest`/`BookResponse`, `AuthorRequest`/`AuthorResponse`, `CopyStatusRequest`,
  `CopyResponse`. Mapping by hand via static factories, no MapStruct yet
- Endpoints:
    - `GET /api/v1/books/{id}`: book incl. authors (`@EntityGraph`) and available copy count (FR-C4)
    - `POST /api/v1/books` (201), `PUT /api/v1/books/{id}`: both `@Valid`; ISBN uniqueness → 409
    - `DELETE /api/v1/books/{id}` (204): BR-11 check (copy `ON_LOAN` → 409), then deletes copies, then the book.
      Done in the service, no `ON DELETE CASCADE`
    - `POST /api/v1/books/{bookId}/copies`: creates a copy (UUID barcode, `AVAILABLE`)
    - `GET /api/v1/copies/{copyId}`: `CopyResponse` (id, book title, ISBN, barcode, status, version)
    - `PATCH /api/v1/copies/{copyId}` (204): body `{"status": "..."}`
    - `GET /api/v1/books` (FR-C3): `query` (title, ISBN or author name; case-insensitive substring) and `genre`
      (case-insensitive exact match), both optional, combined with AND. `@PageableDefault(size = 20, sort = "title")`,
      returns `PagedModel<BookResponse>`
- Search implementation: JPQL in `BookRepository.findBooksByQueryAndGenre` (`:x IS NULL OR ...` for optional
  filters, author match via `EXISTS` subquery). `BookService` normalizes input (blank → `null`, lowercase, `%...%`)
- No N+1 in search: 3–4 queries per page regardless of size (page, count if needed, authors via
  `findAllWithAuthorsByIdIn` filling the persistence context, grouped copy count via `countByBookIds`). A fetch join
  on the paged query is not an option (Hibernate pages in memory, HHH90003004)
- `Copy` optimistic locking: `@Version` (`jakarta.persistence`); `ObjectOptimisticLockingFailureException` → 409 with
  a fixed message
- Transactions on service methods (Spring's `@Transactional`, `readOnly` for reads)
- Errors: one `common/LibraryExceptionHandler` (`extends ResponseEntityExceptionHandler`), everything returns
  `ProblemDetail`. `ObjectNotFoundException` → 404, `ConflictException` → 409, optimistic lock → 409, validation → 400
  with an `errors` property (`field → [messages]`)
- `config/ApplicationNotSecurity`: disables security completely in the `dev` profile (temporary, until milestone 3)
- Postman: `Library` collection committed (`postman/`, `.postman/resources.yaml`, Postman "Local View"). Git is the
  source of truth; the cloud sync is a by-product. Never commit secrets in environments/globals
- Tests:
    - `BookServiceTest` (Mockito): BR-11 (copy on loan → `ConflictException`, nothing deleted), unknown book → 404,
      happy path (copies deleted before the book, `InOrder`)
    - `BookRepositoryTest` (`@DataJpaTest` + Testcontainers, 12 tests): all filter combinations, case-insensitivity,
      author/co-author/ISBN match, AND of query and genre, book without authors, no match, paging. `setUp()` ends with
      `flush()` + `clear()` so tests read real rows
    - `TestcontainersConfiguration` is `public` (needed by tests in other packages)

**Decisions (no ADR needed)**

- `Copy.book` stays `EAGER` for now (see open points)
- Tests use JUnit assertions, not AssertJ. CLAUDE.md still lists AssertJ; update it or switch later
- Test data is created per test in `@BeforeEach` (rolled back by the test transaction), not in `@BeforeAll`

## In progress

- Tests for milestone 2: web layer and integration tests are missing

## Next step

1. ~~**Web tests**~~ done: `BookControllerTest` (`@WebMvcTest` + MockMvc, service mocked) covers 404/409/400 as
   `ProblemDetail`, 201 with body, 204 with `verify`. Security filters are switched off via
   `@AutoConfigureMockMvc(addFilters = false)`. **Milestone 3:** remove that, then use `.with(jwt())` and
   `.with(csrf())` for POST/PUT/DELETE (until CSRF is disabled for the stateless API)
2. **Integration test** (`@SpringBootTest` + Testcontainers): create book → add copy → delete
3. **More unit/repository tests:**
    - `BookServiceTest`: `retrieveBooks` normalization (blank → `null`, lowercase, `%...%`), duplicate ISBN → 409
    - `CopyRepositoryTest`: `countByBookIds` (only `AVAILABLE`, book without copies, empty ID list)
4. Optional now, required in milestone 4: BR-12 test (two transactions via `TransactionTemplate`, test transaction
   switched off with `@Transactional(propagation = NOT_SUPPORTED)`, manual cleanup)

## Open points from review

- **Search edge cases:**
    - Empty page: return early instead of running the author and count queries with an empty ID list
    - `toLowerCase()` without `Locale.ROOT`
    - Unknown `sort` properties (e.g. `?sort=foo`) probably give 500; map to 400 or whitelist
    - `%` and `_` in user input act as wildcards (no `ESCAPE`); low priority
    - Optional: `hibernate.query.fail_on_pagination_over_collection_fetch=true` as a safety net
- **`Book` constructor** stores the passed `Set` directly (`Set.of(...)` → `addAuthor` throws); copy into a `HashSet`
- **`Copy.book` is `EAGER`:** fine for single copies, but causes N+1 in any list of copies/loans. Switch to
  `LAZY, optional = false` before milestone 4; then `retrieveCopy` needs `@EntityGraph(attributePaths = "book")`
- **`updateBook`** builds a new `Book` and saves it with `setId`; load the managed entity and change it instead.
  Required before adding `@Version` to `Book`
- **Versioning for all mutable entities:** `@Version` on `Book` (needs migration V3) and later entities; optionally
  `ETag`/`If-Match` against lost updates between requests. Write an ADR
- **Copies can't be found by clients:** `POST /books/{id}/copies` returns 200 + the book. Better 201 + `CopyResponse`
  (then `findById`/`getReferenceById` instead of `findBookWithAuthorsById`). No endpoint lists a book's copies yet
  (FR-C2)
- **PATCH allows any status:** should librarians be able to set `ON_LOAN`/`RESERVED` by hand? Probably only
  `AVAILABLE`/`LOST`/`DAMAGED`; the rest belongs to the loan/reservation flows
- **Available copy count** for a single book still loads all copies (`findCopiesByBookIdAndStatus(...).size()`,
  3× in `BookService`); use a `countBy…` query like search does
- **ISBN race:** two concurrent creates pass `existsBookByIsbn`, the unique constraint fails →
  `DataIntegrityViolationException` → 500. Map it to 409
- `createBook` has no `Location` header
- `CopyService.changeCopyStatus`: `save()` is redundant (dirty checking)
- Nested validation errors get keys like `authors[].name`; check whether that's clear enough for clients
- Exceptions live in `exception`, the handler in `common`: decide on one place
- ADR for the package split (`author`, `copy` out of `book`) and for re-adding Lombok
- **Soft delete vs. hard delete:** once `loan.copy_id → copy` exists, deleting copies breaks loan history. ADR at
  milestone 4
- **Optimistic vs. pessimistic locking for BR-12:** leaning optimistic (spec asks for `@Version`, conflicts rare).
  ADR at milestone 4
- **Catalog endpoints vs. security:** FR-C3 says guests can search; outside `dev` everything except health returns 403
- Add MapStruct and springdoc to `build.gradle` (ask first)

## Open questions

- **ISBN normalization**: column is `VARCHAR(13)`; validation requires 13 digits. Strip hyphens server-side or
  reject them?
- **Constraint names**: `book.isbn` unique constraint is still unnamed (V1); name it in a later migration for easier
  error mapping
- **Entity `equals`/`hashCode`**: needed once entities live in `Set`s across transactions. Avoid Lombok's
  `@Data`/`@EqualsAndHashCode`/`@ToString` on entities (lazy relations); never compare with `getClass()` (proxies)
- **Encapsulation**: `Book.authors` exposed via getter (mutable); `CopyStatus` changes via setter or domain methods like
  `copy.checkOut()` (milestone 4)
- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?
- Optional: integration test for `/actuator/health` over HTTP
- Tip: `curl` in WSL can't reach the Windows app on `localhost`; use `curl.exe` in PowerShell or WSL mirrored networking
- Later: delete `HELP.md`, start the `README.md`; JaCoCo whenever coverage reports are wanted
