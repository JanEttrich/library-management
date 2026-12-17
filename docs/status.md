# Status

Overwrite this file before switching PCs. Keep it short.

**Last updated:** 2026-12-17

## Current milestone

3. Members and security (FR-M1 to FR-M3). In progress: registration, login and JWT are implemented; role rules,
   member endpoints and tests are missing.
Milestones 1 (project setup) and 2 (catalog CRUD, FR-C1 to FR-C4) are done.

## Done

**Milestone 1: Project setup**

- Spring Boot 4.2, Java 25, Gradle; `application.properties` (not YAML)
- Docker Desktop (WSL 2 backend), needed on both PCs
- `compose.yaml`: `postgres:18`, DB `library`, user `user1`, port `5432:5432`; Testcontainers uses `postgres:18` too
- `ddl-auto=validate`, `open-in-view=false`; `dev` profile with SQL logging via the shared run config in `.run/`
- `V1__create_catalog_schema.sql`: `author`, `book`, `book_authors` (composite PK), `copy` (with `version` for BR-12),
  indexes on `copy.book_id` and `book_authors.author_id`
- `config/HealthCheckFilterChain`: placeholder filter chain, replaced by `config/SecurityConfig` in milestone 3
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
- `config/ApplicationNotSecurity`: disabled security in the `dev` profile (deleted in milestone 3)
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

**Milestone 3: Members and security** (in progress)

- ADR [0003](adr/0003-stateless-jwt-authentication.md): self-issued HS256 JWTs, `sub` = user id, `roles` claim,
  CSRF off, stateless, 1h lifetime
- `V3__create_users.sql`: table `users` (`user` is reserved in PostgreSQL), `membership_number` (`varchar(20)`,
  unique), `email` unique, `role` CHECK (`MEMBER`, `LIBRARIAN`, `ADMIN`), `status` CHECK (`ACTIVE`, `SUSPENDED`),
  sequence `membership_number_seq`
- Membership number: `MEM-%06d` from `membership_number_seq` (native `nextval` query in `UserRepository`), set in
  the constructor, `@Column(updatable = false)`. Independent of the primary key; gaps are fine
- Emails are normalized (`trim()` + `toLowerCase(Locale.ROOT)`) in `UserService.registerUser` and
  `LibraryUserDetailsService`
- Packages:
    - `user`: `User`, `UserRole`, `UserStatus`, `UserRepository`, `UserService` (registration),
      `UserController` (`/api/v1/members`, empty stubs), `UserRegisterRequest`, `UserResponse`
    - `authentication`: `AuthController` (`/api/v1/auth`), `AuthService` (login), `TokenService`,
      `LibraryUserDetailsService`, `LoginRequest`, `TokenResponse`. It is the only place outside `user` that uses
      `UserRepository` and the `User` entity
- Endpoints:
    - `POST /api/v1/auth/register` (201): `UserRegisterRequest` (name, `@Email`, password `@Size(min = 8, max = 72)`),
      creates an `ACTIVE` `MEMBER`, returns `UserResponse`. Duplicate email → 409
    - `POST /api/v1/auth/login` (200): `LoginRequest` → `TokenResponse(token, expiresIn)`. Bad credentials or
      suspended → 401 with the same message
- `config/SecurityConfig`: filter chain (stateless, CSRF off, auth endpoints + health public, rest authenticated,
  resource server with JWT), `PasswordEncoder` (delegating, BCrypt), `SecretKey` (≥ 32 bytes or startup fails),
  `JwtEncoder`/`JwtDecoder` (HS256, issuer validator), `AuthenticationManager`, `JwtAuthenticationConverter`
  (`roles` claim, prefix `""`)
- `config/JwtProperties` (`library.security.jwt.*`, `@Validated`): `secret` per profile (dev and test keys
  committed, prod via `LIBRARY_SECURITY_JWT_SECRET`), `expiration=1h` and `issuer=library-management` in
  `application.properties`
- `@SpringBootTest` tests run with `@ActiveProfiles("test")` (`src/test/resources/application-test.properties`)
- Tests: `config/JwtRoundTripTest` (plain JUnit, no Spring context): round trip, other key, tampered payload,
  expired, wrong issuer, key too short, invalid Base64. All 7 pass

## In progress

Milestone 3: role rules, member endpoints (FR-M2, FR-M3), tests for registration and login.

## Next step

1. **Role rules for existing endpoints.** At the moment every endpoint except auth and health only requires a token:
    - `GET /books` and `GET /books/{id}` must be public (FR-C3, guests). Anonymous search gets 401 right now
    - Book writes, `POST /books/{id}/copies`, `GET /books/{id}/copies` and `/copies/**` are Librarian only. Right now
      any member can delete books
    - Proposal: the filter chain only decides public vs. authenticated (`requestMatchers(HttpMethod.GET,
      "/api/v1/books", "/api/v1/books/*").permitAll()`). Role checks go on controller methods with
      `@PreAuthorize("hasRole('LIBRARIAN')")` and `@EnableMethodSecurity` on `SecurityConfig`
2. **Role hierarchy.** Without one, an `ADMIN` can't create books and a `LIBRARIAN` can't call member endpoints.
   Proposal: a `RoleHierarchy` bean `ADMIN > LIBRARIAN > MEMBER` (picked up by `@EnableMethodSecurity`). Add it to
   ADR 0003's follow-up or a new ADR once decided
3. **First librarian / admin.** Registration always creates a `MEMBER`, so librarian endpoints can't be tried in
   `dev`. Proposal: a dev seed migration in `db/dev-data` with an admin and a librarian (BCrypt hash, `{bcrypt}`
   prefix). Integration tests insert their users in the test setup. Later: admins promote users
   (`PATCH /members/{id}/role`, see the API sketch)
4. **Fix the tests for security** (needs Docker running):
    - `BookControllerTest`: remove `@AutoConfigureMockMvc(addFilters = false)`, use `.with(jwt().authorities(...))`
      and add 401/403 cases
    - `BookApiIntegrationTest`: replace `@WithMockUser` with a real token from `/auth/login` (or `jwt()`), add a
      `users` truncate
5. **Tests for milestone 3:**
    - `UserServiceTest` (Mockito): membership number format, password is hashed, email normalized, duplicate email →
      409, new user is `ACTIVE`/`MEMBER`
    - Auth integration test (Testcontainers): register → login → protected endpoint 200; `sub` equals the user id;
      wrong password, unknown email and suspended member → 401 with the same message; no token or token signed with
      another key → 401; mixed-case email at login works
    - An integration test that persists every `UserRole` and `UserStatus` value (ADR 0002)
6. FR-M2 and FR-M3 endpoints (see the API sketch in `requirements.md`)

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

- **Bug: `UserRole.GUEST` vs. V3.** The enum still has `GUEST`, but the CHECK constraint no longer allows it. Hibernate
  doesn't validate CHECK constraints, so this only fails at insert time. Remove `GUEST` from the enum (guests are
  unauthenticated, never stored)
- **Registration race:** two concurrent registrations with the same email both pass `existsByEmail`; the unique
  constraint fails → `DataIntegrityViolationException` → 500. Same fix as the ISBN race (map to 409)
- **`InternalAuthenticationServiceException`** (e.g. database down during login) isn't handled by the advice and
  ends up as a 401 without a body. Map it to 500
- **`UserController` stubs** return `void`; `/members` needs paging (NFR API design)
- **FR-M2 status changes:** prefer domain methods (`suspend()`, `reactivate()`) over `setStatus(...)`
- **Duplicate-email message** contains the email; fine (it's the caller's own input), but keep it out of logs
- `User` has `@Column(unique = true)` on `email` only; it has no effect with `ddl-auto=validate`. Remove it or add it
  to `membershipNumber` too
- Optional: a unique index on `lower(email)` as a database-level safety net for the normalization
- Optional: dedicated message for suspended members who enter the correct password (move the disabled check to
  `DaoAuthenticationProvider.setPostAuthenticationChecks`)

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
- **Versioning for all mutable entities:** `@Version` on `Book` (needs a new migration) and later entities; optionally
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
