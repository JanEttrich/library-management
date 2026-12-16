# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-16

## Current milestone

3. Members and security (FR-M1 to FR-M3). Not started.
Milestones 1 (project setup) and 2 (catalog CRUD, FR-C1 to FR-C4) are done.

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

**Milestone 2: Catalog CRUD** (FR-C1 to FR-C4)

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
    - `GET /api/v1/books` (FR-C3): `query` (title, ISBN or author name; case-insensitive substring) and `genre`
      (case-insensitive exact match), both optional, combined with AND. `@PageableDefault(size = 20, sort = "title")`,
      returns `PagedModel<BookResponse>`. Sort properties are whitelisted in `BookService` (`title`, `isbn`,
      `publisher`, `publishedYear`, `genre`); anything else → 400
    - `GET /api/v1/books/{id}`: book incl. authors (`@EntityGraph`) and available copy count (FR-C4)
    - `POST /api/v1/books` (201), `PUT /api/v1/books/{id}`: both `@Valid`; ISBN uniqueness → 409
    - `DELETE /api/v1/books/{id}` (204): BR-11 check (copy `ON_LOAN` → 409), then deletes copies, then the book.
      Done in the service, no `ON DELETE CASCADE`
    - `POST /api/v1/books/{bookId}/copies` (201): creates a copy (UUID barcode, `AVAILABLE`), returns `CopyResponse`
    - `GET /api/v1/books/{bookId}/copies`: all copies of a book (FR-C2)
    - `GET /api/v1/copies/{copyId}`: `CopyResponse` (id, book title, ISBN, barcode, status, version)
    - `PATCH /api/v1/copies/{copyId}` (204): body `{"status": "..."}`
- Search implementation: JPQL in `BookRepository.findBooksByQueryAndGenre` (`:x IS NULL OR ...` for optional
  filters, author match via `EXISTS` subquery). `BookService` normalizes input (blank → `null`, lowercase, `%...%`)
- No N+1 in search: 3–4 queries per page regardless of size (page, count if needed, authors via
  `findAllWithAuthorsByIdIn` filling the persistence context, grouped copy count via `countByBookIds`). A fetch join
  on the paged query is not an option (Hibernate pages in memory, HHH90003004)
- `Copy` optimistic locking: `@Version` (`jakarta.persistence`); `ObjectOptimisticLockingFailureException` → 409 with
  a fixed message
- Transactions on service methods (Spring's `@Transactional`, `readOnly` for reads)
- Errors: one `common/LibraryExceptionHandler` (`extends ResponseEntityExceptionHandler`), everything returns
  `ProblemDetail`. `ObjectNotFoundException` → 404, `ConflictException` → 409, `BadRequestException` → 400,
  optimistic lock → 409, validation → 400 with an `errors` property (`field → [messages]`)
- `config/ApplicationNotSecurity`: disables security completely in the `dev` profile (temporary, until milestone 3)
- Postman: `Library` collection committed (`postman/`, `.postman/resources.yaml`, Postman "Local View"), split into
  `Books` and `Copies`. Git is the source of truth; the cloud sync is a by-product. Never commit secrets in
  environments/globals
- Tests:
    - `BookServiceTest` (Mockito): BR-11 (copy on loan → `ConflictException`, nothing deleted), unknown book → 404,
      happy path (copies deleted before the book, `InOrder`)
    - `BookRepositoryTest` (`@DataJpaTest` + Testcontainers, 12 tests): all filter combinations, case-insensitivity,
      author/co-author/ISBN match, AND of query and genre, book without authors, no match, paging. `setUp()` ends with
      `flush()` + `clear()` so tests read real rows
    - `BookControllerTest` (`@WebMvcTest` + MockMvc, `BookService` and `CopyService` mocked): 404/409/400 as
      `ProblemDetail`, 201 with body, 204 with `verify`. Security filters off via
      `@AutoConfigureMockMvc(addFilters = false)`. Every service the controller injects must be a `@MockitoBean`
    - `BookApiIntegrationTest` (`@SpringBootTest` + Testcontainers + MockMvc, `@WithMockUser`, `csrf()`): book
      lifecycle (create → update → get → add copy → delete → 404) and BR-11 end to end. No test transaction: data is
      really committed; `@AfterEach` runs `TRUNCATE TABLE book, author RESTART IDENTITY CASCADE`
    - `TestcontainersConfiguration` is `public` (needed by tests in other packages)
    - `./gradlew test` on 2026-12-16: all 23 tests pass

**Decisions (no ADR needed)**

- `Copy.book` stays `EAGER` for now (see open points)
- Tests use JUnit assertions, not AssertJ. CLAUDE.md still lists AssertJ; update it or switch later
- Repository tests: test data is created per test in `@BeforeEach` (rolled back by the test transaction), not in
  `@BeforeAll`
- API integration tests: no `@Transactional` on the test (would hide commit-time behavior like lazy loading,
  `@Version` and constraint violations); clean up with `TRUNCATE ... CASCADE` instead. Add new tables to the truncate
  (or move it to a shared base class / `@Sql` script once a second integration test class exists)
- Sort whitelist lives in `BookService` (search rule), not on the entity

## In progress

Nothing.

## Next step

1. Start milestone 3 (FR-M1 to FR-M3): members, registration, login, JWT, roles. Then remove
   `ApplicationNotSecurity` and `addFilters = false`, use `.with(jwt())` in web tests, and decide on CSRF for the
   stateless API
2. Write an ADR for the security setup (JWT issuing, roles, CSRF)

## Open points from review

**Bugs (fix soon):**

- **`Book` constructor** stores the passed `Set` directly (`Set.of(...)` → `addAuthor` throws); copy into a `HashSet`
- **ISBN race:** two concurrent creates pass `existsBookByIsbn`, the unique constraint fails →
  `DataIntegrityViolationException` → 500. Map it to 409

**Missing tests:**

- Sort whitelist: `?sort=foo` → 400, `?sort=title,desc` → 200 (unit test in `BookServiceTest` with
  `verifyNoInteractions` on the repository, or integration test)
- `BookServiceTest`: `retrieveBooks` normalization (blank → `null`, lowercase, `%...%`), duplicate ISBN → 409
- `CopyRepositoryTest`: `countByBookIds` (only `AVAILABLE`, book without copies, empty ID list)

**Milestone 3:**

- **Catalog endpoints vs. security:** FR-C3 says guests can search; outside `dev` everything except health returns 403
- The spec's `USER` table can't be named `user` (reserved word). Use `users` or `app_user`?

**Milestone 4:**

- **`Copy.book` is `EAGER`:** fine for single copies, but causes N+1 in any list of copies/loans. Switch to
  `LAZY, optional = false`; then `retrieveCopy` needs `@EntityGraph(attributePaths = "book")`
- **PATCH allows any status:** should librarians be able to set `ON_LOAN`/`RESERVED` by hand? Probably only
  `AVAILABLE`/`LOST`/`DAMAGED`; the rest belongs to the loan/reservation flows
- BR-12 test (two transactions via `TransactionTemplate`, test transaction switched off with
  `@Transactional(propagation = NOT_SUPPORTED)`, manual cleanup)
- **Soft delete vs. hard delete:** once `loan.copy_id → copy` exists, deleting copies breaks loan history. ADR
- **Optimistic vs. pessimistic locking for BR-12:** leaning optimistic (spec asks for `@Version`, conflicts rare). ADR

**Any time (low priority):**

- **`updateBook`** builds a new `Book` and saves it with `setId`; load the managed entity and change it instead.
  Required before adding `@Version` to `Book`
- **Versioning for all mutable entities:** `@Version` on `Book` (needs migration V3) and later entities; optionally
  `ETag`/`If-Match` against lost updates between requests. Write an ADR
- **Available copy count** for a single book still loads all copies (`findCopiesByBookIdAndStatus(...).size()`,
  2× in `BookService`); use a `countBy…` query like search does
- **Search edge cases:** empty page: return early instead of running the author and count queries with an empty ID
  list; `toLowerCase()` without `Locale.ROOT`; `%` and `_` in user input act as wildcards (no `ESCAPE`); optional
  `hibernate.query.fail_on_pagination_over_collection_fetch=true` as a safety net
- `createBook` and `addCopy` have no `Location` header
- `CopyService.changeCopyStatus`: `save()` is redundant (dirty checking)
- Nested validation errors get keys like `authors[].name`; check whether that's clear enough for clients
- Exceptions live in `exception`, the handler in `common`: decide on one place
- ADR for the package split (`author`, `copy` out of `book`) and for re-adding Lombok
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
- Optional: integration test for `/actuator/health` over HTTP
- Tip: `curl` in WSL can't reach the Windows app on `localhost`; use `curl.exe` in PowerShell or WSL mirrored networking
- Later: delete `HELP.md`, start the `README.md`; JaCoCo whenever coverage reports are wanted
